package com.pappt04.menzans.geolocation

import com.pappt04.menzans.models.CardPreferences
import com.pappt04.menzans.models.EatingStatisticsData
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.repository.CardRepository
import com.pappt04.menzans.repository.GeofenceRepository
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.StatisticsRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import java.time.LocalDateTime
import java.time.ZoneId

class VisitTrackerTest {
    private var visit: Visit? = null
    private var counts = MealPreferences(lunch = 5)
    private var card = CardPreferences()
    private val log = mutableListOf<EatingStatisticsData>()
    private val settings = SettingsPreferences()

    // Mockito-Kotlin's helpers need a newer JVM target than the app has.
    private inline fun <reified T : Any> fake(crossinline answer: (method: String, args: Array<Any?>) -> Any?): T =
        Mockito.mock(T::class.java) { call -> answer(call.method.name, call.arguments) }

    @Suppress("UNCHECKED_CAST")
    private val meals = fake<MealRepository> { _, args ->
        (args[0] as (MealPreferences) -> MealPreferences)(counts).let { counts = it }
    }
    private val geofences = fake<GeofenceRepository> { method, args ->
        if (method == "saveVisit") visit = args[0] as Visit
        visit.takeIf { method == "getVisit" }
    }
    private val statistics = fake<StatisticsRepository> { method, args ->
        when (method) {
            "appendMealEvent" -> log.add(args[0] as EatingStatisticsData).let {}
            "removeMealEvent" -> log.remove(args[0] as EatingStatisticsData).let {}
            else -> log.any { it.date == args[0] && it.tokentype == args[1] && it.timeentered >= args[2] as String }
        }
    }
    private val cards = fake<CardRepository> { _, _ -> flowOf(card) }
    private val tracker = VisitTracker(geofences, meals, statistics, cards)

    private fun at(time: String) =
        LocalDateTime.parse("2026-12-23T$time").atZone(ZoneId.of("Europe/Belgrade")).toInstant().toEpochMilli()

    @Test
    fun `a visit takes one token, however often the events repeat`() = runTest {
        assertTrue(tracker.enter(at("12:00")))
        assertFalse("still the same visit", tracker.enter(at("12:20")))
        assertEquals(1, tracker.exit(at("12:30"), settings)?.tokensTaken)
        assertNull(tracker.exit(at("12:30"), settings))
        tracker.enter(at("12:32"))
        assertEquals(VisitAction.NONE, tracker.exit(at("12:50"), settings)?.action)
        assertEquals(4, counts.lunch)
        assertEquals(1, log.size)
    }

    @Test
    fun `undo gives the token back and the visit cannot take it again`() = runTest {
        tracker.enter(at("12:00"))
        tracker.undo(tracker.exit(at("12:30"), settings)!!)
        tracker.enter(at("12:32"))
        tracker.exit(at("12:50"), settings)
        assertEquals(5, counts.lunch)
        assertTrue(log.isEmpty())
    }

    @Test
    fun `undo leaves the count of a card read since then alone`() = runTest {
        tracker.enter(at("12:00"))
        val visit = tracker.exit(at("12:30"), settings)!!
        card = CardPreferences(lastread = at("12:35"))
        tracker.undo(visit)
        assertEquals(4, counts.lunch)
    }

    @Test
    fun `an answer counts once and takes no more tokens than there are`() = runTest {
        counts = MealPreferences(lunch = 1)
        tracker.enter(at("12:00"))
        val visit = tracker.exit(at("12:10"), settings)!!
        assertEquals(VisitAction.ASK, visit.action)
        assertEquals(1, counts.lunch)
        tracker.answer(visit, meals = 2)
        tracker.answer(visit, meals = 1)
        assertEquals(0, counts.lunch)
        assertEquals(2, log.size)
    }

    @Test
    fun `no means no for the rest of the visit`() = runTest {
        tracker.enter(at("12:00"))
        tracker.answer(tracker.exit(at("12:10"), settings)!!, meals = 0)
        tracker.enter(at("12:12"))
        assertEquals(VisitAction.NONE, tracker.exit(at("12:40"), settings)?.action)
        assertEquals(5, counts.lunch)
    }

    @Test
    fun `a card read after paying already has the new count`() = runTest {
        tracker.enter(at("12:00"))
        card = CardPreferences(lastread = at("12:15"), lasttransaction = "2026 Dec 23", lastmeals = "0,1,0")
        assertEquals(0, tracker.exit(at("12:30"), settings)?.tokensTaken)
        assertEquals(5, counts.lunch)
        assertEquals("still logged", 1, log.size)
    }
}
