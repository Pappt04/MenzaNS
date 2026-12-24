package com.pappt04.menzans.repository

import android.content.Context
import androidx.core.content.edit
import com.pappt04.menzans.geolocation.Visit
import com.pappt04.menzans.models.EnterEventString
import com.pappt04.menzans.models.ExitEventString
import com.pappt04.menzans.service.MenzaApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GeofenceRepository(
    private val apiService: MenzaApiService,
    private val userRepository: UserRepository,
    context: Context,
) {
    private val prefs = context.getSharedPreferences("geofence_prefs", Context.MODE_PRIVATE)

    /** Written at once, because the process often ends right after a geofence event. */
    fun saveVisit(visit: Visit) {
        prefs.edit(commit = true) {
            putLong("entered", visit.entered)
            putLong("exited", visit.exited ?: 0)
            putBoolean("settled", visit.settled)
        }
    }

    /** The current visit, or the last one. */
    fun getVisit(): Visit? {
        if (!prefs.contains("entered")) return null
        return Visit(
            entered = prefs.getLong("entered", 0),
            exited = prefs.getLong("exited", 0).takeIf { it != 0L },
            settled = prefs.getBoolean("settled", false),
        )
    }

    // A geofence event can start the app's process, and then nothing has loaded the user yet.
    private suspend fun loadedUserId(): String {
        if (userRepository.getUserId().isEmpty()) userRepository.loadOrRegisterUser()
        return userRepository.getUserId()
    }

    suspend fun sendEnterEvent(
        date: String,
        time: String,
    ) {
        val userId = loadedUserId()
        if (userId.isEmpty() || date.isEmpty() || time.isEmpty()) return

        val eventData = EnterEventString(userId, date, time)
        try {
            withContext(Dispatchers.IO) {
                apiService.enterMenza(eventData)
            }
        } catch (_: Exception) {
        }
    }

    suspend fun sendExitEvent(
        time: String,
        token: String,
    ) {
        val userId = loadedUserId()
        if (userId.isEmpty() || time.isEmpty() || token.isEmpty()) return

        val eventData = ExitEventString(userId, time, token)
        try {
            withContext(Dispatchers.IO) {
                apiService.exitMenza(eventData)
            }
        } catch (_: Exception) {
        }
    }
}
