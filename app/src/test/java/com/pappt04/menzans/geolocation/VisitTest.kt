package com.pappt04.menzans.geolocation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class VisitTest {
    private val zone = ZoneId.of("Europe/Belgrade")
    private val today = LocalDate.of(2026, 12, 23)

    private fun readAt(time: String) = LocalDateTime.parse(time).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `only a card read since entering counts`() {
        assertTrue(isDuringVisit(readAt("2026-12-23T12:20"), "12:05", today, zone))
        assertFalse(isDuringVisit(readAt("2026-12-23T08:12"), "12:05", today, zone))
        assertFalse("yesterday", isDuringVisit(readAt("2026-12-22T12:20"), "12:05", today, zone))
        assertFalse("never read", isDuringVisit(0, "12:05", today, zone))
        assertFalse("bad time", isDuringVisit(readAt("2026-12-23T12:20"), "", today, zone))
    }
}
