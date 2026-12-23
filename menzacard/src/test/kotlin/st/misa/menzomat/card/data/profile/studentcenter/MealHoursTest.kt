package st.misa.menzomat.card.data.profile.studentcenter

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import st.misa.menzomat.card.domain.model.Meal
import st.misa.menzomat.card.domain.model.MealSchedule
import st.misa.menzomat.card.domain.model.nextMeal
import kotlin.test.Test
import kotlin.test.assertEquals

class MealHoursTest {
    private val noviSad = StudentCenterProfile(StudentCenters.NoviSad)
    private val belgrade = StudentCenterProfile(StudentCenters.Belgrade)
    private val weekdays = DayOfWeek.entries.take(5).toSet()

    // 14 December 2026 is a Monday, 19 December a Saturday.
    private fun monday(hour: Int, minute: Int = 0) = LocalDateTime(2026, 12, 14, hour, minute)

    @Test
    fun `each profile serves the hours of its student center`() {
        assertEquals(StudentCenters.NoviSad.mealSchedule, noviSad.mealSchedule)
        assertEquals(StudentCenters.Belgrade.mealSchedule, belgrade.mealSchedule)
    }

    @Test
    fun `novi sad hours are the default`() {
        assertEquals(MealSchedule.DEFAULT, StudentCenters.NoviSad.mealSchedule)
    }

    @Test
    fun `belgrade serves breakfast until half past nine and dinner until half past eight on weekdays`() {
        val schedule = StudentCenters.Belgrade.mealSchedule
        assertEquals(LocalTime(7, 0), schedule.breakfast.start)
        assertEquals(LocalTime(9, 30), schedule.breakfast.end)
        assertEquals(LocalTime(11, 0), schedule.lunch.start)
        assertEquals(LocalTime(15, 0), schedule.lunch.end)
        assertEquals(LocalTime(17, 0), schedule.dinner.start)
        assertEquals(LocalTime(20, 30), schedule.dinner.end)
        assertEquals(weekdays, schedule.dinner.days)
    }

    @Test
    fun `belgrade switches meals at its own times`() {
        val schedule = StudentCenters.Belgrade.mealSchedule
        assertEquals(Meal.Breakfast, nextMeal(schedule, monday(9, 15))?.meal)
        assertEquals(Meal.Lunch, nextMeal(schedule, monday(9, 30))?.meal)
        assertEquals(Meal.Dinner, nextMeal(schedule, monday(20, 15))?.meal)
        assertEquals(Meal.Breakfast, nextMeal(schedule, monday(20, 30))?.meal)
        assertEquals(Meal.Breakfast, nextMeal(schedule, LocalDateTime(2026, 12, 19, 15, 0))?.meal)
    }

    @Test
    fun `novi sad switches meals at its own times`() {
        val schedule = StudentCenters.NoviSad.mealSchedule
        assertEquals(Meal.Lunch, nextMeal(schedule, monday(9, 15))?.meal)
        assertEquals(Meal.Breakfast, nextMeal(schedule, monday(20, 15))?.meal)
    }
}
