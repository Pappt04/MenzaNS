package com.pappt04.menzans.geolocation

import com.pappt04.menzans.models.CardPreferences
import com.pappt04.menzans.models.MealPeriod
import com.pappt04.menzans.models.mealDuring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class VisitTest {
    private val zone = ZoneId.of("Europe/Belgrade")

    private fun at(time: String, day: Int = 23) =
        LocalDateTime.parse("2026-12-${day}T$time").atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `a repeated enter keeps the visit`() {
        val inside = Visit(at("12:00"))
        assertEquals("the app was opened inside", inside, inside.enteredAt(at("12:20")))
        assertEquals("the location jumped", inside, inside.copy(exited = at("12:10")).enteredAt(at("12:13")))
        assertEquals(Visit(at("12:00")), null.enteredAt(at("12:00")))
        assertEquals("came back later", Visit(at("12:40")), inside.copy(exited = at("12:10")).enteredAt(at("12:40")))
        assertEquals("missed the exit", Visit(at("18:00")), inside.enteredAt(at("18:00")))
        assertEquals("a settled visit stays settled", true, inside.copy(exited = at("12:10"), settled = true).enteredAt(at("12:13")).settled)
    }

    @Test
    fun `only a visit that looks like a meal uses a token`() {
        fun action(exit: String, auto: Boolean = true, visit: Visit = Visit(at("12:00"))) = visit.actionAt(at(exit), auto, 15)
        assertEquals("walked by", VisitAction.NONE, action("12:04"))
        assertEquals(VisitAction.ASK, action("12:14"))
        assertEquals("the setting names the shortest meal", VisitAction.USE, action("12:15"))
        assertEquals("probably missed the exit", VisitAction.ASK, action("15:01"))
        assertEquals(VisitAction.ASK, action("12:40", auto = false))
        assertEquals(VisitAction.NONE, action("12:40", visit = Visit(at("12:00"), settled = true)))
    }

    @Test
    fun `the meal is the one the visit overlaps`() {
        assertEquals("queued before opening", MealPeriod.LUNCH, mealDuring(at("10:50"), at("11:30")))
        assertEquals("ate past closing", MealPeriod.BREAKFAST, mealDuring(at("09:15"), at("10:05")))
        assertEquals(MealPeriod.DINNER, mealDuring(at("14:55"), at("17:40")))
        assertNull(mealDuring(at("15:30"), at("16:30")))
        assertNull("another day", mealDuring(at("12:00", 22), at("12:30")))
    }

    @Test
    fun `a card read in the queue does not show the meal yet`() {
        fun card(read: String, transaction: String, meals: String, day: Int = 23) =
            CardPreferences(lastread = at(read, day), lasttransaction = transaction, lastmeals = meals)
                .includesMeal(1, at("12:05"), zone)
        assertTrue(card("12:20", "2026 Dec 23", "0,1,0"))
        assertTrue("a purchase hides the meal, so trust the card", card("12:20", "2026 Dec 23", "0,0,0"))
        assertTrue("no transaction on the card", card("12:20", "", ""))
        assertFalse("read before paying", card("12:06", "2026 Dec 22", "0,1,0"))
        assertFalse("only breakfast so far", card("12:06", "2026 Dec 23", "1,0,0"))
        assertFalse("read before the visit", card("08:12", "2026 Dec 23", "1,0,0"))
        assertFalse("yesterday", card("12:20", "2026 Dec 22", "0,1,0", day = 22))
    }
}
