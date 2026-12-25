package com.pappt04.menzans.data.local.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.views.widgets.MenuWidget
import com.pappt04.menzans.views.widgets.TokensWidget
import kotlinx.coroutines.flow.map

const val MEAL_DATASTORE = "meal_data"

val Context.mealpreferenceDataStore: DataStore<Preferences> by preferencesDataStore(name = MEAL_DATASTORE)

class MealDataStoreManager(
    val context: Context,
) {
    companion object {
        val BREAKFAST = intPreferencesKey("BREAKFAST")
        val LUNCH = intPreferencesKey("LUNCH")
        val DINNER = intPreferencesKey("DINNER")
        val BALANCE = intPreferencesKey("BALANCE")
    }

    suspend fun saveToDataStore(mealprefs: MealPreferences) {
        Log.d("MEAL_DATASTORE_MANAGER", "Successfully saved to Datastore")
        update { mealprefs }
    }

    /** Reads and writes in one transaction, so quick taps cannot overwrite each other. */
    suspend fun update(transform: (MealPreferences) -> MealPreferences) {
        edit {
            val updated = transform(it.toMealPreferences())
            it[BREAKFAST] = updated.breakfast
            it[LUNCH] = updated.lunch
            it[DINNER] = updated.dinner
            it[BALANCE] = updated.balance
        }
    }

    /** The home screen widgets show the tokens, so every change also refreshes them. */
    private suspend fun edit(transform: suspend (MutablePreferences) -> Unit) {
        context.mealpreferenceDataStore.edit(transform)
        TokensWidget.updateAll(context)
        MenuWidget.updateAll(context)
    }

    private fun Preferences.toMealPreferences() =
        MealPreferences(
            breakfast = this[BREAKFAST] ?: 0,
            lunch = this[LUNCH] ?: 0,
            dinner = this[DINNER] ?: 0,
            balance = this[BALANCE] ?: 0,
        )

    fun getFromDataStore() =
        context.mealpreferenceDataStore.data.map {
            Log.d("MEAL_DATASTORE_MANAGER", "Successfully loaded from Datastore")
            it.toMealPreferences()
        }

    /**
     * Atomically decrements the meal count for the given index (0=breakfast, 1=lunch, 2=dinner).
     * Returns the new count, or 0 if there were no tokens to deduct.
     * The entire read-modify-write runs inside a single DataStore edit transaction,
     * preventing concurrent geofence events from deducting the same token twice.
     */
    suspend fun decrementMealCount(mealIndex: Int): Int {
        var newCount = 0
        edit { prefs ->
            val current = when (mealIndex) {
                0 -> prefs[BREAKFAST] ?: 0
                1 -> prefs[LUNCH] ?: 0
                2 -> prefs[DINNER] ?: 0
                else -> 0
            }
            if (current > 0) {
                newCount = current - 1
                when (mealIndex) {
                    0 -> prefs[BREAKFAST] = newCount
                    1 -> prefs[LUNCH] = newCount
                    2 -> prefs[DINNER] = newCount
                }
            }
        }
        return newCount
    }

    suspend fun clearDataStore() =
        edit {
            Log.d("MEAL_DATASTORE_MANAGER", "Successfully cleared Datastore")
            it.clear()
        }
}
