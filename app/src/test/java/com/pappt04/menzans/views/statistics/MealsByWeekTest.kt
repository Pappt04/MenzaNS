package com.pappt04.menzans.views.statistics

import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.models.EatingStatisticsData
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MealsByWeekTest {
    private fun meal(date: String, index: Int) =
        EatingStatisticsData(LocalDate.parse(date), "12:00", "12:30", MealSampleBudget[index].name)

    @Test
    fun `weeks start on Monday and stay inside the month`() {
        // 1 December 2026 is a Tuesday.
        val weeks = mealsByWeek(
            YearMonth.of(2026, 12),
            listOf(meal("2026-12-06", 0), meal("2026-12-07", 1), meal("2026-12-13", 1), meal("2026-12-31", 2), meal("2025-12-07", 1)),
        )
        assertEquals(listOf(1 to 6, 7 to 13, 14 to 20, 21 to 27, 28 to 31), weeks.map { it.first to it.last })
        assertEquals(listOf(1, 0, 0), weeks[0].meals)
        assertEquals(listOf(0, 2, 0), weeks[1].meals)
        assertEquals(listOf(0, 0, 1), weeks[4].meals)
    }
}
