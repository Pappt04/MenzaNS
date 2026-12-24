package com.pappt04.menzans.data.consts

object NotificationConstants {
    val CHANNEL_IDs = listOf("Record Meals", "Reminders")

    /** Both meal notifications use it, so a longer visit replaces the question about its first part. */
    const val MEAL_NOTIFICATION_ID = 30

    const val ACTION_DISMISS = "DISMISS"
    const val ACTION_CONFIRM = "CONFIRM"
    const val ACTION_TWICE = "TWICE"
    const val ACTION_UNDO = "UNDO"
}
