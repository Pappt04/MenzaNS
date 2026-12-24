package com.pappt04.menzans.geolocation

import com.pappt04.menzans.models.EatingStatisticsData
import com.pappt04.menzans.models.MealPeriod
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.models.Uitext
import com.pappt04.menzans.models.mealDuring
import com.pappt04.menzans.repository.CardRepository
import com.pappt04.menzans.repository.GeofenceRepository
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.StatisticsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** @param tokensTaken can be 0 for a used meal: there were none, or the card was read after paying */
internal data class FinishedVisit(
    val entered: Long,
    val exited: Long,
    val meal: MealPeriod,
    val action: VisitAction = VisitAction.NONE,
    val tokensTaken: Int = 0,
)

/** Turns enter and exit events into logged meals and used tokens, at most once per visit. */
internal class VisitTracker(
    private val geofenceRepository: GeofenceRepository,
    private val mealRepository: MealRepository,
    private val statisticsRepository: StatisticsRepository,
    private val cardRepository: CardRepository,
) {
    private val lock = Mutex()

    /** Returns whether this is a new visit. */
    suspend fun enter(now: Long): Boolean = lock.withLock {
        val visit = geofenceRepository.getVisit().enteredAt(now)
        geofenceRepository.saveVisit(visit)
        visit.entered == now
    }

    /** Null when nobody was inside or it was not meal time. */
    suspend fun exit(now: Long, settings: SettingsPreferences): FinishedVisit? = lock.withLock {
        val visit = geofenceRepository.getVisit()?.takeIf { it.exited == null } ?: return null
        val finished = mealDuring(visit.entered, now)?.let { FinishedVisit(visit.entered, now, it) }
        val action = when {
            // "Use a token" already took care of this meal.
            finished == null || isLogged(finished) -> VisitAction.NONE
            else -> visit.actionAt(now, settings.autoDeduct, settings.eatingSpeedThreshold)
        }
        // Saved before the token is taken: if the process dies in between, a repeated event cannot take a second one.
        geofenceRepository.saveVisit(visit.copy(exited = now, settled = visit.settled || action == VisitAction.USE))
        finished?.copy(action = action, tokensTaken = if (action == VisitAction.USE) useMeal(finished, 1) else 0)
    }

    /** The answer to "did you eat?", in meals. */
    suspend fun answer(visit: FinishedVisit, meals: Int): Unit = lock.withLock {
        settle(visit)
        if (meals > 0 && !isLogged(visit)) useMeal(visit, meals)
    }

    /** Takes back what [exit] did. */
    suspend fun undo(visit: FinishedVisit): Unit = lock.withLock {
        settle(visit)
        statisticsRepository.removeMealEvent(visit.toMeal())
        // A card read since then has already replaced our count with the real one.
        if (cardRepository.getCardInfo().first().lastread >= visit.exited) return
        mealRepository.updateMealCounts { it.withCount(visit.meal.ordinal, it.count(visit.meal.ordinal) + visit.tokensTaken) }
    }

    private fun settle(visit: FinishedVisit) {
        val current = geofenceRepository.getVisit() ?: return
        if (current.entered == visit.entered) geofenceRepository.saveVisit(current.copy(settled = true))
    }

    private suspend fun isLogged(visit: FinishedVisit) = visit.toMeal().run {
        statisticsRepository.isLogged(date, tokentype, since = timeentered)
    }

    /** Logs the meals and returns how many tokens were taken for them. */
    private suspend fun useMeal(visit: FinishedVisit, times: Int): Int {
        repeat(times) { statisticsRepository.appendMealEvent(visit.toMeal()) }
        val meal = visit.meal.ordinal
        if (cardRepository.getCardInfo().first().includesMeal(meal, visit.entered)) return 0

        var taken = 0
        mealRepository.updateMealCounts {
            taken = times.coerceAtMost(it.count(meal))
            it.withCount(meal, it.count(meal) - taken)
        }
        return taken
    }

    private fun FinishedVisit.toMeal() =
        EatingStatisticsData(localTime(entered).toLocalDate(), clock(entered), clock(exited), Uitext.StringResource(meal.labelRes))
}
