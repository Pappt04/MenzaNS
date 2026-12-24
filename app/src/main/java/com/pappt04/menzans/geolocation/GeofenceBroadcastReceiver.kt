package com.pappt04.menzans.geolocation

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import com.pappt04.menzans.data.consts.CalendarData
import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.models.Uitext
import com.pappt04.menzans.notifications.sendAteMealNotification
import com.pappt04.menzans.notifications.sendAutomaticDeductNotification
import com.pappt04.menzans.notifications.sendTopUpReminder
import com.pappt04.menzans.repository.GeofenceRepository
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** A receiver gets about 10 seconds. The server only wants live events, so one that cannot be sent now is dropped. */
private const val SERVER_TIMEOUT = 8_000L

class GeofenceBroadcastReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val tag = "GeofenceBroadcastReceiver"

    private val geofenceRepository: GeofenceRepository by inject()
    private val mealRepository: MealRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val visitTracker: VisitTracker by inject()

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            // Usually location was turned off. GeofenceRefreshJob registers again later.
            Log.e(tag, GeofenceStatusCodes.getStatusCodeString(event.errorCode))
            return
        }

        val now = System.currentTimeMillis()
        launchAsync {
            val settings = settingsRepository.getSettings().first()
            if (!settings.geofenceEnabled) return@launchAsync

            when (event.geofenceTransition) {
                Geofence.GEOFENCE_TRANSITION_ENTER ->
                    if (visitTracker.enter(now)) {
                        withTimeoutOrNull(SERVER_TIMEOUT) {
                            geofenceRepository.sendEnterEvent(localTime(now).toLocalDate().toString(), clock(now))
                        }
                    }

                Geofence.GEOFENCE_TRANSITION_EXIT -> {
                    val visit = visitTracker.exit(now, settings) ?: return@launchAsync
                    notify(context, visit, settings)
                    withTimeoutOrNull(SERVER_TIMEOUT) {
                        geofenceRepository.sendExitEvent(clock(now), CalendarData.mealNames[visit.meal.ordinal])
                    }
                }
            }
        }
    }

    private suspend fun notify(context: Context, visit: FinishedVisit, settings: SettingsPreferences) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        when (visit.action) {
            VisitAction.NONE -> {}
            VisitAction.ASK -> notifications.sendAteMealNotification(context, visit)
            VisitAction.USE -> {
                if (visit.tokensTaken > 0) notifications.sendAutomaticDeductNotification(context, visit)
                val meal = visit.meal.ordinal
                val left = mealRepository.getMealCounts().first().count(meal)
                if (left <= settings.tokenWarning(meal)) notifications.sendTopUpReminder(context, meal, left)
            }
        }
    }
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
