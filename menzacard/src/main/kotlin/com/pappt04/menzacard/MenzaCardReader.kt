package com.pappt04.menzacard

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import st.misa.menzomat.card.data.nfc.AndroidNfcReader
import st.misa.menzomat.card.data.profile.studentcenter.StudentCenterProfile
import st.misa.menzomat.card.data.profile.studentcenter.StudentCenters
import st.misa.menzomat.card.domain.model.CardReadError
import st.misa.menzomat.card.domain.model.MealBalance
import st.misa.menzomat.card.domain.model.MealsToday
import st.misa.menzomat.card.domain.model.NfcStatus
import st.misa.menzomat.card.domain.model.ProfileSelection
import st.misa.menzomat.card.domain.model.StudentCard
import st.misa.menzomat.card.domain.model.mealsToday
import st.misa.menzomat.card.domain.nfc.NfcTag
import st.misa.menzomat.card.domain.nfc.TagLostException
import st.misa.menzomat.card.domain.nfc.UnsupportedTagException
import st.misa.menzomat.card.domain.profile.ProfileRegistry
import st.misa.menzomat.card.domain.profile.ProfileResolver
import st.misa.menzomat.card.domain.profile.Resolution
import st.misa.menzomat.core.data.desfire.CardDumper
import st.misa.menzomat.core.data.desfire.IsoDesfireClient
import st.misa.menzomat.core.domain.desfire.CardDump
import st.misa.menzomat.core.domain.desfire.DesfireError
import java.io.IOException
import kotlin.time.Clock

sealed interface CardScan {
    data object Reading : CardScan

    /** [usableMeals] is what still counts today: none once the card's month has expired, null if they could not be read. */
    data class Read(val card: StudentCard, val usableMeals: MealBalance?) : CardScan
    data class Failed(val error: CardReadError) : CardScan
}

/** Reads student canteen cards while an activity is in the foreground. Keep one per process. */
class MenzaCardReader(context: Context) {
    private val nfc = AndroidNfcReader(context.applicationContext)

    val status: StateFlow<NfcStatus> = nfc.status

    val scans: Flow<CardScan> = cardScans(nfc.tags)

    /** Call from `onResume`. */
    fun enable(activity: Activity) = nfc.enable(activity)

    /** Call from `onPause`. */
    fun disable(activity: Activity) = nfc.disable(activity, opensOnTap = false)
}

private val resolver = ProfileResolver(ProfileRegistry(StudentCenters.all.map(::StudentCenterProfile)))

// A new card cancels a read still in progress for the previous one.
@OptIn(ExperimentalCoroutinesApi::class)
internal fun cardScans(
    tags: Flow<NfcTag>,
    io: CoroutineDispatcher = Dispatchers.IO,
    today: () -> LocalDate = { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date },
): Flow<CardScan> = tags.transformLatest { tag ->
    emit(CardScan.Reading)
    val scan = try {
        decode(withContext(io) { tag.useTransceiver { CardDumper(IsoDesfireClient(it)).dump(tag.uid) } }, today())
    } catch (e: UnsupportedTagException) {
        CardScan.Failed(CardReadError.NotDesfire)
    } catch (e: TagLostException) {
        CardScan.Failed(CardReadError.TagLost)
    } catch (e: DesfireError.Malformed) {
        CardScan.Failed(CardReadError.NotDesfire)
    } catch (e: DesfireError) {
        CardScan.Failed(CardReadError.Communication(e.message))
    } catch (e: IOException) {
        CardScan.Failed(CardReadError.Communication(e.message))
    }
    emit(scan)
}

private fun decode(dump: CardDump, today: LocalDate): CardScan {
    if (dump.apps.isEmpty()) return CardScan.Failed(CardReadError.NoApplications)
    val profile = when (val resolution = resolver.resolve(dump, ProfileSelection.Auto)) {
        is Resolution.Resolved -> resolution.profile
        is Resolution.Unrecognized -> return CardScan.Failed(CardReadError.NotStudentCard)
    }
    val card = profile.decode(dump)
    val usable = when (val meals = mealsToday(card, profile.carriesMealsOver, today)) {
        is MealsToday.Expired -> MealBalance.NONE
        else -> meals?.meals
    }
    return CardScan.Read(card, usable)
}
