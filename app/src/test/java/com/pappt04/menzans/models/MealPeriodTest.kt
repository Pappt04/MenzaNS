package com.pappt04.menzans.models

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class MealPeriodTest {
    @Test
    fun `after dinner the next meal is tomorrow's`() {
        assertEquals(LocalDate.of(2026, 12, 31), dayOfNextMeal(LocalDateTime.of(2026, 12, 31, 20, 29)))
        assertEquals(LocalDate.of(2027, 1, 1), dayOfNextMeal(LocalDateTime.of(2026, 12, 31, 20, 30)))
        assertEquals(LocalDate.of(2027, 1, 1), dayOfNextMeal(LocalDateTime.of(2027, 1, 1, 0, 5)))
    }
}
