package com.pappt04.menzans.repository

import com.pappt04.menzans.data.local.datastore.SettingsDataStoreManager
import com.pappt04.menzans.models.SavedUser
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.service.MenzaApiService
import com.pappt04.menzans.service.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class UserRepository(
    private val settingsDataStoreManager: SettingsDataStoreManager,
    private val apiService: MenzaApiService,
) {
    private val _userId = MutableStateFlow("")
    private var previousId = ""

    private val loading = Mutex()

    /**
     * A user from before the tokens has an ID but cannot prove it is theirs, so they get a new one.
     * Meals and settings live on the phone and stay.
     */
    suspend fun loadOrRegisterUser() = loading.withLock {
        var user = settingsDataStoreManager.getUser().first()

        if (user.id.isEmpty() || user.token.isEmpty()) {
            val new = try {
                withContext(Dispatchers.IO) { apiService.registerUser() }.takeIf { it.isSuccessful }?.body()
            } catch (_: Exception) {
                null
            }
            // A server without tokens is no reason to give up the ID we have.
            if (new != null && new.userID.isNotEmpty() && (user.id.isEmpty() || !new.token.isNullOrEmpty())) {
                user = SavedUser(new.userID, new.token.orEmpty(), previousId = user.id)
                settingsDataStoreManager.saveUser(user)
            }
        }

        _userId.value = user.id
        previousId = user.previousId
        RetrofitClient.userToken = user.token
    }

    /** The ID to quote to the developer: it finds all data of this user on the server. */
    fun getContactId(): String = listOf(_userId.value, previousId).filter { it.isNotEmpty() }.joinToString(" / ")

    suspend fun deleteUser() {
        val id = _userId.value
        if (id.isEmpty()) return

        try {
            withContext(Dispatchers.IO) {
                apiService.deleteUser(id)
            }
        } catch (_: Exception) {
        }
    }

    fun getUserId(): String = _userId.value

    fun getSettings(): Flow<SettingsPreferences> = settingsDataStoreManager.getFromDataStore()

    suspend fun saveSettings(settings: SettingsPreferences) {
        settingsDataStoreManager.saveToDataStore(settings)
    }
}
