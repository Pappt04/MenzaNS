package com.pappt04.menzans.repository

import android.content.Context
import androidx.core.content.edit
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

    fun saveEnterTime(time: String) {
        prefs.edit { putString("enter_time", time) }
    }

    fun getEnterTime(): String = prefs.getString("enter_time", "") ?: ""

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
