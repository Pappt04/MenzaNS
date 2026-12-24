package com.pappt04.menzans.geolocation

import com.pappt04.menzans.models.CardPreferences
import com.pappt04.menzans.models.cardDate
import com.pappt04.menzans.models.mealCounts
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Shorter stays are people walking by. */
private const val SHORTEST_VISIT = 5

/** After this long we probably missed the exit, so the length says nothing about eating. */
private const val LONGEST_VISIT = 180

/** Back within this time is the same visit: an imprecise location often "leaves" for a moment. */
private const val REJOIN = 5

/**
 * A stay at the canteen, in epoch milliseconds.
 *
 * @param exited null while inside
 * @param settled the meal of this visit was used, declined or undone, so nothing more may happen to it
 */
data class Visit(val entered: Long, val exited: Long? = null, val settled: Boolean = false)

enum class VisitAction { NONE, ASK, USE }

private fun minutes(from: Long, to: Long) = (to - from) / 60_000

/** The visit after an enter event. The system repeats those, for example each time the app opens. */
fun Visit?.enteredAt(now: Long): Visit {
    if (this == null) return Visit(now)
    val same = if (exited == null) minutes(entered, now) in 0..LONGEST_VISIT else minutes(exited, now) in 0..REJOIN
    return if (same) copy(exited = null) else Visit(now)
}

fun Visit.actionAt(exit: Long, autoDeduct: Boolean, shortestMeal: Int): VisitAction {
    val length = minutes(entered, exit)
    return when {
        settled || length < SHORTEST_VISIT -> VisitAction.NONE
        autoDeduct && length in shortestMeal..LONGEST_VISIT -> VisitAction.USE
        else -> VisitAction.ASK
    }
}

fun localTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()

/** "HH:mm", as the statistics and the server want it. */
fun clock(epochMillis: Long): String = localTime(epochMillis).toLocalTime().truncatedTo(ChronoUnit.MINUTES).toString()

/** Whether the counts read from the card already miss this meal, 0 being breakfast. */
fun CardPreferences.includesMeal(meal: Int, entered: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
    if (lastread < entered) return false
    val transaction = runCatching { LocalDate.parse(lasttransaction, cardDate) }.getOrNull() ?: return true
    // Read in the queue, before paying: the last transaction is an older one or another meal.
    return transaction == localTime(entered, zone).toLocalDate() && mealCounts(lastmeals)?.get(meal) != 0
}
