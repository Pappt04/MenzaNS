package st.misa.menzomat.card.domain.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MealScheduleTest {
    private val schedule = MealSchedule.DEFAULT

    // 14 December 2026 is a Monday.
    private fun monday(hour: Int, minute: Int = 0) = LocalDateTime(2026, 12, 14, hour, minute)

    private fun nextMealAt(now: LocalDateTime) = nextMeal(schedule, now)

    @Test
    fun `breakfast is next before breakfast ends`() {
        assertEquals(Meal.Breakfast, nextMealAt(monday(6))?.meal)
        assertEquals(Meal.Breakfast, nextMealAt(monday(8, 59))?.meal)
    }

    @Test
    fun `lunch is next from the moment breakfast ends`() {
        assertEquals(Meal.Lunch, nextMealAt(monday(9))?.meal)
        assertEquals(Meal.Lunch, nextMealAt(monday(14, 59))?.meal)
    }

    @Test
    fun `dinner is next from the moment lunch ends on a weekday`() {
        assertEquals(Meal.Dinner, nextMealAt(monday(15))?.meal)
        assertEquals(Meal.Dinner, nextMealAt(monday(19, 59))?.meal)
    }

    @Test
    fun `after dinner the next meal is breakfast the next day`() {
        val upcoming = nextMealAt(monday(20))
        assertEquals(Meal.Breakfast, upcoming?.meal)
        assertEquals(LocalDateTime(2026, 12, 15, 9, 0), upcoming?.endsAt)
    }

    @Test
    fun `after saturday lunch the next meal is sunday breakfast`() {
        val upcoming = nextMealAt(LocalDateTime(2026, 12, 19, 15, 0))
        assertEquals(Meal.Breakfast, upcoming?.meal)
        assertEquals(LocalDateTime(2026, 12, 20, 9, 0), upcoming?.endsAt)
    }

    @Test
    fun `after friday dinner the next meal is saturday breakfast`() {
        val upcoming = nextMealAt(LocalDateTime(2026, 12, 18, 20, 30))
        assertEquals(Meal.Breakfast, upcoming?.meal)
        assertEquals(LocalDateTime(2026, 12, 19, 9, 0), upcoming?.endsAt)
    }

    @Test
    fun `sunday evening rolls over into the next week`() {
        val upcoming = nextMealAt(LocalDateTime(2026, 12, 20, 20, 30))
        assertEquals(Meal.Breakfast, upcoming?.meal)
        assertEquals(LocalDateTime(2026, 12, 21, 9, 0), upcoming?.endsAt)
    }

    @Test
    fun `the last evening of the year rolls over into the next year`() {
        val upcoming = nextMealAt(LocalDateTime(2026, 12, 31, 21, 0))
        assertEquals(LocalDateTime(2027, 1, 1, 9, 0), upcoming?.endsAt)
    }

    @Test
    fun `the window that is serving now ends at its end time`() {
        assertEquals(LocalDateTime(2026, 12, 14, 15, 0), nextMealAt(monday(12))?.endsAt)
        assertEquals(LocalDateTime(2026, 12, 14, 20, 0), nextMealAt(monday(16))?.endsAt)
    }

    @Test
    fun `a schedule served on no day has no next meal`() {
        val never = ServingWindow(LocalTime(7, 0), LocalTime(9, 0), days = emptySet())
        assertNull(nextMeal(MealSchedule(never, never, never), monday(8)))
    }

    @Test
    fun `the default dinner is served on weekdays only`() {
        assertEquals(DayOfWeek.entries.take(5).toSet(), schedule.dinner.days)
        assertEquals(DayOfWeek.entries.toSet(), schedule.breakfast.days)
        assertEquals(DayOfWeek.entries.toSet(), schedule.lunch.days)
    }

    @Test
    fun `a meal balance gives the count of each meal`() {
        val balance = MealBalance(breakfast = 1, lunch = 2, dinner = 3)
        assertEquals(listOf(1, 2, 3), Meal.entries.map { balance[it] })
    }
}
