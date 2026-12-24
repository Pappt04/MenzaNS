package com.pappt04.menzans.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.pappt04.menzans.R
import com.pappt04.menzans.data.consts.MealSample
import com.pappt04.menzans.data.consts.NotificationConstants
import com.pappt04.menzans.geolocation.FinishedVisit
import com.pappt04.menzans.geolocation.clock
import com.pappt04.menzans.views.MainActivity

fun createChannel(context: Context) {
    for (channel in NotificationConstants.CHANNEL_IDs) {
        val notificationChannel =
            NotificationChannel(
                channel,
                channel,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setShowBadge(false)
            }
        notificationChannel.enableVibration(true)
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(notificationChannel)
    }
}

private fun visitAction(context: Context, visit: FinishedVisit, action: String): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, NotificationBroadcastReceiver::class.java)
            .setAction(action)
            .putExtra("ENTERED", visit.entered)
            .putExtra("EXITED", visit.exited)
            .putExtra("MEAL", visit.meal.ordinal)
            .putExtra("TOKENS", visit.tokensTaken),
        // Without UPDATE_CURRENT the buttons would still carry the previous visit.
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT,
    )

internal fun NotificationManager.sendAteMealNotification(
    context: Context,
    visit: FinishedVisit,
) {
    val tapIntent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
    val tapPendingIntent: PendingIntent =
        PendingIntent.getActivity(context, 0, tapIntent, PendingIntent.FLAG_IMMUTABLE)

    val notification =
        NotificationCompat
            .Builder(context, NotificationConstants.CHANNEL_IDs[0])
            .setContentTitle(context.getString(R.string.record_your_consumed_meals_notification))
            .setContentText(
                context.getString(
                    R.string.we_think_you_were_at_menza_from_to_notification,
                    clock(visit.entered),
                    clock(visit.exited),
                ),
            ).setSmallIcon(R.drawable.applogo_vector)
            .setContentIntent(tapPendingIntent)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.no), visitAction(context, visit, NotificationConstants.ACTION_DISMISS))
            .addAction(0, context.getString(R.string.yes), visitAction(context, visit, NotificationConstants.ACTION_CONFIRM))
            .addAction(0, context.getString(R.string.twice), visitAction(context, visit, NotificationConstants.ACTION_TWICE))
    notify(NotificationConstants.MEAL_NOTIFICATION_ID, notification.build())
}

internal fun NotificationManager.sendAutomaticDeductNotification(
    context: Context,
    visit: FinishedVisit,
) {
    val notification =
        NotificationCompat
            .Builder(context, NotificationConstants.CHANNEL_IDs[0])
            .setContentTitle(context.getString(R.string.we_automatically_deducted_one_meal_token_for_you_notification))
            .setContentText(
                context.getString(
                    R.string.we_think_you_were_at_menza_for_there_is_a_big_chance_you_ate_notification,
                    ((visit.exited - visit.entered) / 60_000).toString(),
                    context.getString(visit.meal.labelRes),
                ),
            ).setSmallIcon(R.drawable.applogo_vector)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.undo), visitAction(context, visit, NotificationConstants.ACTION_UNDO))

    notify(NotificationConstants.MEAL_NOTIFICATION_ID, notification.build())
}

fun NotificationManager.sendTopUpReminder(
    context: Context,
    index: Int,
    remaining: Int,
) {
    var s1 = ""
    try {
        s1 = MealSample.MealSampleBudget[index%3].name.asString(context)
    } catch (_: Exception) {
    }

    val notification =
        NotificationCompat
            .Builder(context, NotificationConstants.CHANNEL_IDs[1])
            .setContentTitle(context.getString(R.string.you_should_top_up_your_card))
            .setContentText(
                context.getString(
                    R.string.reminder_that_you_only_have_tokens_on_your_card,
                    remaining.toString(),
                    s1,
                ),
            ).setSmallIcon(R.drawable.applogo_vector)
            .setAutoCancel(true)

    notify(101, notification.build())
}

fun NotificationManager.sendDummyText(
    context: Context,
    text: String,
) {
    val notification =
        NotificationCompat
            .Builder(context, NotificationConstants.CHANNEL_IDs[1])
            .setContentTitle("Menza TEST Message")
            .setContentText(text)
            .setSmallIcon(R.drawable.applogo_vector)

    notify(33, notification.build())
}
