package com.pappt04.menzans.views.statistics

import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.data.consts.MealSample.MealSampleSelfFinancing
import com.pappt04.menzans.models.EatingStatisticsData
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/** With fewer meals "usually" would only repeat the last one. */
private const val ENOUGH_MEALS = 3

private fun minuteOfDay(time: String): Int? = runCatching { LocalTime.parse(time).run { hour * 60 + minute } }.getOrNull()

/** The median, so one odd day does not move it. */
private fun List<Int>.usual(): Int? = if (size < ENOUGH_MEALS) null else sorted()[size / 2]

/** When this kind of meal usually starts, 0 being breakfast. */
internal fun usualTime(meals: List<EatingStatisticsData>, meal: Int): LocalTime? =
    meals.filter { it.tokentype == MealSampleBudget[meal].name }
        .mapNotNull { minuteOfDay(it.timeentered) }
        .usual()
        ?.let { LocalTime.of(it / 60, it % 60) }

/** Length of the usual visit. A meal logged with "Use a token" has no length and is left out. */
internal fun usualVisitMinutes(meals: List<EatingStatisticsData>): Int? =
    meals.mapNotNull { meal ->
        val entered = minuteOfDay(meal.timeentered) ?: return@mapNotNull null
        val exited = minuteOfDay(meal.timeexited) ?: return@mapNotNull null
        (exited - entered).takeIf { it > 0 }
    }.usual()

/** Null when two weekdays tie. */
internal fun favoriteWeekday(meals: List<EatingStatisticsData>): DayOfWeek? {
    val counts = meals.groupingBy { it.date.dayOfWeek }.eachCount()
    val most = counts.values.maxOrNull() ?: return null
    return counts.filterValues { it == most }.keys.singleOrNull()
}

/** More or fewer meals than a month earlier. A running month is compared up to the same day. Null without earlier meals. */
internal fun changeFrom(
    previous: List<EatingStatisticsData>,
    meals: List<EatingStatisticsData>,
    month: YearMonth,
    today: LocalDate = LocalDate.now(),
): Int? {
    if (previous.isEmpty()) return null
    val lastDay = if (month == YearMonth.from(today)) today.dayOfMonth else 31
    return meals.size - previous.count { it.date.dayOfMonth <= lastDay }
}

/** What budget prices saved compared with self-financing ones, in RSD. */
internal fun savedOnBudget(totals: List<Int>): Int =
    totals.withIndex().sumOf { (meal, count) -> count * (MealSampleSelfFinancing[meal].price - MealSampleBudget[meal].price) }
