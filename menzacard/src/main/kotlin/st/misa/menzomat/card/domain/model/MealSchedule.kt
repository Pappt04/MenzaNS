package st.misa.menzomat.card.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

enum class Meal { Breakfast, Lunch, Dinner }

operator fun MealBalance.get(meal: Meal): Int = when (meal) {
    Meal.Breakfast -> breakfast
    Meal.Lunch -> lunch
    Meal.Dinner -> dinner
}

/** When the canteen hands out one meal: from [start] to [end] on each of [days]. Never crosses midnight. */
data class ServingWindow(
    val start: LocalTime,
    val end: LocalTime,
    val days: Set<DayOfWeek> = EVERY_DAY,
)

/** A student center's serving hours. */
data class MealSchedule(
    val breakfast: ServingWindow,
    val lunch: ServingWindow,
    val dinner: ServingWindow,
) {
    fun window(meal: Meal): ServingWindow = when (meal) {
        Meal.Breakfast -> breakfast
        Meal.Lunch -> lunch
        Meal.Dinner -> dinner
    }

    companion object {
        /** For a profile that knows no hours: the Novi Sad ones. */
        val DEFAULT = MealSchedule(
            breakfast = ServingWindow(LocalTime(7, 0), LocalTime(9, 0)),
            lunch = ServingWindow(LocalTime(11, 0), LocalTime(15, 0)),
            dinner = ServingWindow(LocalTime(17, 0), LocalTime(20, 0), WEEKDAYS),
        )
    }
}

val EVERY_DAY: Set<DayOfWeek> = DayOfWeek.entries.toSet()
val WEEKDAYS: Set<DayOfWeek> = EVERY_DAY - DayOfWeek.SATURDAY - DayOfWeek.SUNDAY

/** The meal [nextMeal] picked and when its serving window ends, which is when the next one takes over. */
data class UpcomingMeal(val meal: Meal, val endsAt: LocalDateTime)

/**
 * The meal whose serving window has not ended yet, today or on a later day: the first window from [now] on, in time
 * order, that ends after [now]. Null only when the schedule serves nothing on any day.
 */
fun nextMeal(schedule: MealSchedule, now: LocalDateTime): UpcomingMeal? {
    for (daysAhead in 0..DAYS_IN_WEEK) {
        val date = now.date.plus(DatePeriod(days = daysAhead))
        val upcoming = Meal.entries
            .filter { date.dayOfWeek in schedule.window(it).days }
            .map { UpcomingMeal(it, date.atTime(schedule.window(it).end)) }
            .sortedBy { it.endsAt }
            .firstOrNull { it.endsAt > now }
        if (upcoming != null) return upcoming
    }
    return null
}

private const val DAYS_IN_WEEK = 7
