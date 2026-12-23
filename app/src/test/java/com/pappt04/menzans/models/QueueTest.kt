package com.pappt04.menzans.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueTest {
    private fun bars(vararg busy: Int) = busy.mapIndexed { i, b -> QueueBar(11 * 60 + i * 15, b.toDouble()) }

    @Test
    fun `the forecast is averaged per quarter and cut to the meal`() {
        val graph = mapOf("11:20" to 40.0, "10:55" to 99.0, "11:00" to 10.0, "11:05" to 20.0, "15:00" to 99.0, "bad" to 1.0)
        assertEquals(listOf(QueueBar(660, 15.0), QueueBar(675, 40.0)), queueBars(graph, MealPeriod.LUNCH))
    }

    @Test
    fun `quiet starts after the last busy quarter`() {
        val lunch = bars(20, 90, 20, 60, 30, 10)
        assertEquals(12 * 60, quietFrom(lunch, now = 11 * 60 + 5))
        assertNull("already quiet", quietFrom(lunch, now = 12 * 60 + 5))
        assertNull("busy to the end", quietFrom(bars(10, 90), now = 11 * 60))
        assertNull(quietFrom(emptyList(), now = 11 * 60))
    }

    @Test
    fun `a reported wait beats the forecast`() {
        assertEquals(QueueLevel.LONG, queueLevel(30, forecast = 5.0, busyAbove = 70))
        assertEquals(QueueLevel.MEDIUM, queueLevel(15, forecast = null, busyAbove = 70))
        assertEquals(QueueLevel.LONG, queueLevel(15, forecast = 70.0, busyAbove = 70))
        assertEquals(QueueLevel.USUALLY_BUSY, queueLevel(0, forecast = 90.0, busyAbove = 70))
        assertEquals(QueueLevel.SHORT, queueLevel(12, forecast = 69.0, busyAbove = 70))
    }
}
