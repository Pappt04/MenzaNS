package com.pappt04.menzans.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pappt04.menzans.data.consts.NotificationConstants
import com.pappt04.menzans.geolocation.FinishedVisit
import com.pappt04.menzans.geolocation.VisitTracker
import com.pappt04.menzans.geolocation.launchAsync
import com.pappt04.menzans.models.MealPeriod
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** The buttons under the meal notifications. */
class NotificationBroadcastReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val visitTracker: VisitTracker by inject()

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val visit = FinishedVisit(
            entered = intent.getLongExtra("ENTERED", 0),
            exited = intent.getLongExtra("EXITED", 0),
            meal = MealPeriod.entries.getOrNull(intent.getIntExtra("MEAL", -1)) ?: return,
            tokensTaken = intent.getIntExtra("TOKENS", 0),
        )
        // Android only closes a notification by itself when its body is tapped.
        context.getSystemService(NotificationManager::class.java).cancel(NotificationConstants.MEAL_NOTIFICATION_ID)

        launchAsync {
            when (intent.action) {
                NotificationConstants.ACTION_DISMISS -> visitTracker.answer(visit, meals = 0)
                NotificationConstants.ACTION_CONFIRM -> visitTracker.answer(visit, meals = 1)
                NotificationConstants.ACTION_TWICE -> visitTracker.answer(visit, meals = 2)
                NotificationConstants.ACTION_UNDO -> visitTracker.undo(visit)
            }
        }
    }
}
