package com.pappt04.menzans.views.statistics

import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.models.EatingStatisticsData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class MonthStatsTest {
    private fun meal(date: String, from: String = "12:00", to: String = "12:30", index: Int = 1) =
        EatingStatisticsData(LocalDate.parse(date), from, to, MealSampleBudget[index].name)

    @Test
    fun `usual values need a few meals and ignore outliers and bad times`() {
        val meals = listOf(
            meal("2026-12-01", "12:10", "12:35"),
            meal("2026-12-02", "12:20", "12:20"),
            meal("2026-12-03", "14:50", "17:00"),
            meal("2026-12-04", "", ""),
            meal("2026-12-04", "07:30", "07:50", index = 0),
        )
        assertEquals(LocalTime.of(12, 20), usualTime(meals, 1))
        assertNull("one breakfast is no habit", usualTime(meals, 0))
        assertEquals("the token without a length is left out", 25, usualVisitMinutes(meals))
        assertNull(usualVisitMinutes(meals.take(3)))
    }

    @Test
    fun `a running month is compared up to today`() {
        val december = listOf(meal("2026-12-01"), meal("2026-12-02"))
        val november = listOf(meal("2026-11-01"), meal("2026-11-20"), meal("2026-11-30"))
        assertEquals(1, changeFrom(november, december, YearMonth.of(2026, 12), LocalDate.of(2026, 12, 10)))
        assertEquals(-1, changeFrom(november, december, YearMonth.of(2026, 12), LocalDate.of(2027, 1, 10)))
        assertNull(changeFrom(emptyList(), december, YearMonth.of(2026, 12)))
    }

    @Test
    fun `the favorite weekday must be the only one`() {
        // 1 December 2026 is a Tuesday.
        val meals = listOf(meal("2026-12-01"), meal("2026-12-08"), meal("2026-12-02"))
        assertEquals(DayOfWeek.TUESDAY, favoriteWeekday(meals))
        assertNull(favoriteWeekday(meals.drop(1)))
        assertNull(favoriteWeekday(emptyList()))
    }

    @Test
    fun `savings are the price difference`() = assertEquals(82 + 2 * 206 + 172, savedOnBudget(listOf(1, 2, 1)))
}
