package com.pappt04.menzans.geolocation

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import com.pappt04.menzans.data.consts.CalendarData
import com.pappt04.menzans.data.consts.CalendarData.dateFormat
import com.pappt04.menzans.data.consts.CalendarData.timeFormat
import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.data.consts.MealSample.MealSampleSelfFinancing
import com.pappt04.menzans.models.EatingStatisticsData
import com.pappt04.menzans.models.MealData
import com.pappt04.menzans.models.Uitext
import com.pappt04.menzans.notifications.sendAteMealNotification
import com.pappt04.menzans.notifications.sendAutomaticDeductNotification
import com.pappt04.menzans.repository.CardRepository
import com.pappt04.menzans.repository.GeofenceRepository
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.SettingsRepository
import com.pappt04.menzans.repository.StatisticsRepository
import com.pappt04.menzans.repository.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import kotlin.math.abs

class GeofenceBroadcastReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val tag = "GeofenceBroadcastReceiver"

    private val geofenceRepository: GeofenceRepository by inject()
    private val mealRepository: MealRepository by inject()
    private val statisticsRepository: StatisticsRepository by inject()
    private val userRepository: UserRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val cardRepository: CardRepository by inject()

    override fun onReceive(
        context: Context?,
        intent: Intent?,
    ) {
        Log.i(tag, "Activated")
        val notificationManager =
            context?.let {
                ContextCompat.getSystemService(
                    it,
                    NotificationManager::class.java,
                )
            } as NotificationManager

        val geofencingEvent = intent?.let { GeofencingEvent.fromIntent(it) } ?: return

        if (geofencingEvent.hasError()) {
            val errorMassage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.errorCode)
            Log.e(tag, errorMassage)
            return
        }

        val alertString =
            "Geofence Alert :" +
                " Trigger ${geofencingEvent.triggeringGeofences}" +
                " Transition ${geofencingEvent.geofenceTransition}"
        Log.d(tag, alertString)

        val userId = userRepository.getUserId()

        when (geofencingEvent.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                Log.i(tag, "GEOFENCE ENTERED")
                CoroutineScope(Dispatchers.IO).launch {
                    val settings = settingsRepository.getSettings().first()
                    if (!settings.geofenceEnabled) return@launch

                    val currentTime = timeFormat.format(Date())
                    geofenceRepository.saveEnterTime(currentTime)
                    geofenceRepository.sendEnterEvent(
                        dateFormat.format(Date()),
                        currentTime,
                    )
                }
            }

            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                Log.i(tag, "GEOFENCE EXITED")
                CoroutineScope(Dispatchers.IO).launch {
                    val settings = settingsRepository.getSettings().first()
                    if (!settings.geofenceEnabled) return@launch
                    val timeExited = timeFormat.format(Date())
                    val timeEntered = geofenceRepository.getEnterTime()

                    if (timeEntered.isEmpty()) {
                        Log.w(tag, "No enter time recorded, skipping exit processing")
                        return@launch
                    }

                    val enteredsplit = timeEntered.split(":").toTypedArray()
                    val exitedsplit = timeExited.split(":").toTypedArray()

                    val alldiff: Int = calculateTimeDifference(enteredsplit, exitedsplit)

                    val correctmeal = calculateCorrectMeal(timeEntered, timeExited)

                    var notify = false

                    if (alldiff > settings.eatingSpeedThreshold && settings.autoDeduct && correctmeal != null) {
                        val newmealcount = automaticallyDeductToken(timeEntered, timeExited, correctmeal)

                        when(correctmeal.name.asString(context)) {
                            MealSampleBudget[0].name.asString(context) -> notify = settings.breakfastTokenWarning > newmealcount
                            MealSampleBudget[1].name.asString(context) -> notify = settings.lunchTokenWarning > newmealcount
                            MealSampleBudget[2].name.asString(context) -> notify = settings.dinnerTokenWarning > newmealcount
                        }

                        if(notify)
                            notificationManager.sendAutomaticDeductNotification(context, alldiff, correctmeal)

                        if (userId.isNotEmpty()) {
                            CoroutineScope(Dispatchers.IO).launch {
                                geofenceRepository.sendExitEvent(
                                    timeExited,
                                    findEngMeal(correctmeal.name),
                                )
                            }
                        }
                    } else if (correctmeal != null) {
                        notificationManager.sendAteMealNotification(
                            context,
                            timeEntered,
                            timeExited,
                            correctmeal,
                        )
                    }
                }
            }

            Geofence.GEOFENCE_TRANSITION_DWELL -> {
                val currentTime = timeFormat.format(Date())
                CoroutineScope(Dispatchers.IO).launch {
                    geofenceRepository.sendEnterEvent(
                        dateFormat.format(Date()),
                        currentTime,
                    )
                }
            }
        }
    }

    private suspend fun automaticallyDeductToken(
        timeEntered: String,
        timeExited: String,
        mealdata: MealData?,
    ): Int {
        if (mealdata == null) return 0

        val mealIndex = findMealIndex(mealdata)
        val counts = mealRepository.getMealCounts().first()

        // "Use a token" already logged this meal and took its token.
        if (statisticsRepository.isLoggedToday(mealdata.name, since = timeEntered)) return counts.count(mealIndex)

        statisticsRepository.appendMealEvent(
            EatingStatisticsData(LocalDate.now(), timeEntered, timeExited, mealdata.name),
        )

        // A card read during the visit already gave us the count that is on the card.
        val lastRead = cardRepository.getCardInfo().first().lastread
        if (isDuringVisit(lastRead, timeEntered)) return counts.count(mealIndex)

        // Atomic read-modify-write: prevents double-deduction if the geofence fires
        // multiple times in rapid succession.
        return mealRepository.decrementMealCount(mealIndex)
    }
}

/** @param timeEntered "HH:mm", today */
fun isDuringVisit(
    epochMillis: Long,
    timeEntered: String,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): Boolean {
    val entered = runCatching { today.atTime(LocalTime.parse(timeEntered)).atZone(zone) }.getOrNull() ?: return false
    return epochMillis >= entered.toInstant().toEpochMilli()
}

/**
 * Returns the meals english name
 */
fun findEngMeal(type: Uitext): String {
    for ((i, m) in MealSampleBudget.withIndex()) {
        if (m.name == type) {
            return CalendarData.mealNames[i]
        }
    }
    return ""
}

fun calculateCorrectMeal(
    timeEntered: String,
    timeExited: String,
): MealData? {
    val enteredsplit = timeEntered.split(":").toTypedArray()
    val exitedsplit = timeExited.split(":").toTypedArray()

    val enteredHour = enteredsplit.getOrNull(0)?.toIntOrNull() ?: return null
    val exitedHour = exitedsplit.getOrNull(0)?.toIntOrNull() ?: return null

    for (mealdata in MealSampleBudget) {
        if (mealdata.start_hour <= enteredHour && mealdata.end_hour >= exitedHour) {
            return mealdata
        }
    }
    return null
}

fun calculateTimeDifference(
    enteredsplit: Array<String>,
    exitedsplit: Array<String>,
): Int {
    val enteredMinutes = (enteredsplit.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
        (enteredsplit.getOrNull(1)?.toIntOrNull() ?: 0)
    val exitedMinutes = (exitedsplit.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
        (exitedsplit.getOrNull(1)?.toIntOrNull() ?: 0)

    return abs(exitedMinutes - enteredMinutes)
}

fun findMealIndex(mealdata: MealData): Int {
    var found = false
    var mealIndex = 0
    for (m in MealSampleBudget) {
        if (mealdata == m) {
            found = true
            break
        }
        mealIndex++
    }

    if (!found) {
        mealIndex = 0
        for (m in MealSampleSelfFinancing) {
            if (mealdata == m) {
                break
            }
            mealIndex++
        }
    }
    return mealIndex
}
