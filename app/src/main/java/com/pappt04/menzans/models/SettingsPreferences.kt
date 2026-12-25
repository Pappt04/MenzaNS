package com.pappt04.menzans.models

import com.pappt04.menzans.data.consts.GeofenceConstants

data class SettingsPreferences(
    var userID: String = "",
    var language: String = "",
    var darktheme: Boolean = false,
    var materialyoutheme: Boolean = false,
    var budget: Boolean = false,
    var breakfastTokenWarning: Int = 2,
    var lunchTokenWarning: Int = 2,
    var dinnerTokenWarning: Int = 2,
    var firstWelcome: Boolean = true,
    var geofenceEnabled: Boolean = true,
    var eatingSpeedThreshold: Int = 15,
    var autoDeduct: Boolean = true,
    var breakfastNotifyThreshold: Int = 70,
    var lunchNotifyThreshold: Int = 70,
    var dinnerNotifyThreshold: Int = 70,
    var geofenceRadius: Float = GeofenceConstants.DEFAULT_RADIUS,
) {
    /** Warn at this many tokens left. 0 is breakfast, 1 lunch, 2 dinner. */
    fun tokenWarning(meal: Int) = listOf(breakfastTokenWarning, lunchTokenWarning, dinnerTokenWarning)[meal]
}
