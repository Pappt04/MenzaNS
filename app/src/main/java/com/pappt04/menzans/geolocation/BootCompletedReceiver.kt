package com.pappt04.menzans.geolocation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Re-registers geofences after device reboot and app updates.
 * Android clears all geofences on reboot, so without this receiver
 * automatic meal detection silently stops working until the app is opened.
 */
class BootCompletedReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val geofenceManager: GeofenceManager by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        launchAsync { geofenceManager.sync() }
    }
}
