package com.pappt04.menzans.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pappt04.menzans.data.consts.CalendarData.timeFormat
import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.data.consts.MealSample.MealSampleSelfFinancing
import com.pappt04.menzans.models.EatingStatisticsData
import com.pappt04.menzans.models.MealData
import com.pappt04.menzans.models.MealPeriod
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.models.UiState
import com.pappt04.menzans.models.WaitTime
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.SettingsRepository
import com.pappt04.menzans.repository.StatisticsRepository
import com.pappt04.menzans.repository.WaitTimeRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.Date
import java.util.Calendar

/**
 * [minutes] is null while the first request runs and when it failed. [trend] is -1, 0 or 1.
 * [forecastFrom] is the day the queue forecast was made, null if unknown.
 */
data class WaitState(
    val minutes: Int? = null,
    val trend: Int = 0,
    val isLoading: Boolean = true,
    val forecastFrom: LocalDate? = null,
)

internal fun WaitTime?.toWaitState(): WaitState {
    val minutes = this?.waittime?.toIntOrNull()
    return WaitState(
        minutes = minutes,
        trend = if (minutes == null) 0 else trajectory?.toIntOrNull() ?: 0,
        isLoading = false,
        forecastFrom = this?.forecast?.updatedOn?.let { runCatching { OffsetDateTime.parse(it).toLocalDate() }.getOrNull() },
    )
}

class DashboardViewModel(
    private val mealRepository: MealRepository,
    private val waitTimeRepository: WaitTimeRepository,
    private val settingsRepository: SettingsRepository,
    private val statisticsRepository: StatisticsRepository,
) : ViewModel() {

    val settings: StateFlow<SettingsPreferences> = settingsRepository.getSettings()
        .stateIn(viewModelScope, SharingStarted.Lazily, SettingsPreferences())

    val meals: StateFlow<List<MealData>> = settingsRepository.getSettings()
        .map { if (it.budget) MealSampleBudget else MealSampleSelfFinancing }
        .stateIn(viewModelScope, SharingStarted.Lazily, MealSampleSelfFinancing)

    val mealCounts: StateFlow<MealPreferences> = mealRepository.getMealCounts()
        .stateIn(viewModelScope, SharingStarted.Lazily, MealPreferences())

    private val _graphState = MutableStateFlow<UiState>(UiState.Empty)
    val graphState: StateFlow<UiState> = _graphState.asStateFlow()

    private val _forecastDay = MutableStateFlow(-1)
    val forecastDay: StateFlow<Int> = _forecastDay.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _wait = MutableStateFlow(WaitState())
    val wait: StateFlow<WaitState> = _wait.asStateFlow()

    private val _tokenWarningEvent = MutableSharedFlow<Pair<Int, Int>>(extraBufferCapacity = 3)
    val tokenWarningEvent: SharedFlow<Pair<Int, Int>> = _tokenWarningEvent.asSharedFlow()

    /** Buys (+1) or returns (-1) one token. Does nothing without the funds or the token for it. */
    fun changeTokens(meal: Int, by: Int) {
        viewModelScope.launch {
            val price = meals.value[meal].price
            mealRepository.updateMealCounts {
                val updated = it.withCount(meal, it.count(meal) + by).copy(balance = it.balance - by * price)
                if (updated.count(meal) < 0 || updated.balance < 0) it else updated
            }
        }
    }

    fun addToBalance(amount: Int) {
        viewModelScope.launch {
            mealRepository.updateMealCounts { it.copy(balance = (it.balance + amount).coerceAtLeast(0)) }
        }
    }

    /** Takes one token and logs the meal in the statistics. */
    fun useToken(meal: Int) {
        viewModelScope.launch {
            if (mealRepository.getMealCounts().first().count(meal) == 0) return@launch
            val left = mealRepository.decrementMealCount(meal)
            val now = timeFormat.format(Date())
            val limits = settingsRepository.getSettings().first()
                .run { listOf(breakfastTokenWarning, lunchTokenWarning, dinnerTokenWarning) }
            if (left <= limits[meal]) _tokenWarningEvent.emit(meal to left)
            statisticsRepository.addMealEvent(EatingStatisticsData(LocalDate.now(), now, now, meals.value[meal].name))
        }
    }

    fun fetchWait() {
        viewModelScope.launch { loadWait() }
    }

    private suspend fun loadWait() {
        _wait.value = waitTimeRepository.getWaitTime().getOrNull().toWaitState()
    }

    private fun detectCurrentOrNextMeal(): Pair<Int, String> {
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val period = MealPeriod.entries.firstOrNull { nowMinutes < it.minuteEnd() }
            ?: MealPeriod.BREAKFAST // wrap-around: after dinner → tomorrow's breakfast

        val todayIndex = LocalDate.now().dayOfWeek.value - 1 // Monday=0, Sunday=6
        val pastAllMeals = period == MealPeriod.BREAKFAST &&
            nowMinutes >= MealPeriod.DINNER.minuteEnd()
        val day = if (pastAllMeals) (todayIndex + 1) % 7 else todayIndex

        val meal = when (period) {
            MealPeriod.BREAKFAST -> "breakfast"
            MealPeriod.LUNCH -> "lunch"
            MealPeriod.DINNER -> "dinner"
        }
        return Pair(day, meal)
    }

    fun fetchGraphData() {
        viewModelScope.launch {
            _graphState.value = UiState.Loading
            _graphState.value = fetchMealGraph()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            loadWait()
            _graphState.value = fetchMealGraph()
            _isRefreshing.value = false
        }
    }

    /**
     * Fetches graph data for the current/next meal. If the result is all zeros
     * (menza closed, e.g. Sunday), tries the next day up to 7 days ahead.
     */
    private suspend fun fetchMealGraph(): UiState {
        val (startDay, meal) = detectCurrentOrNextMeal()

        for (offset in 0 until 7) {
            val day = (startDay + offset) % 7
            val result = waitTimeRepository.getLineGraphForMeal(day, meal)
            if (result.isFailure) {
                return UiState.Error(result.exceptionOrNull()?.message ?: "Unknown error")
            }
            val data = result.getOrNull() ?: emptyMap()
            if (data.values.any { it > 0.0 }) {
                _forecastDay.value = day
                return UiState.Success(data)
            }
        }
        // All 7 days are zeros — show the data as-is
        val result = waitTimeRepository.getLineGraphForMeal(startDay, meal)
        return if (result.isSuccess) {
            UiState.Success(result.getOrNull() ?: emptyMap())
        } else {
            UiState.Error(result.exceptionOrNull()?.message ?: "Unknown error")
        }
    }
}
