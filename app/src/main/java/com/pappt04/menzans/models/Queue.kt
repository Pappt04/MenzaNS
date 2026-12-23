package com.pappt04.menzans.models

import androidx.annotation.StringRes
import com.pappt04.menzans.R

private const val BAR_MINUTES = 15
private const val MEDIUM_WAIT = 15
private const val LONG_WAIT = 25

/** Average forecast, 0 to 100, for the quarter of an hour that begins [startMinute] minutes after midnight. */
data class QueueBar(val startMinute: Int, val busy: Double)

enum class QueueLevel(@param:StringRes val titleRes: Int, val busy: Boolean) {
    SHORT(R.string.queue_short, false),
    MEDIUM(R.string.queue_medium, false),
    USUALLY_BUSY(R.string.queue_usually_busy, true),
    LONG(R.string.queue_long, true),
}

/** @param graph "HH:mm" to forecast, as the server sends it. */
internal fun queueBars(graph: Map<String, Double>, period: MealPeriod): List<QueueBar> =
    graph.entries
        .mapNotNull { (time, busy) -> minuteOfDay(time)?.let { it to busy } }
        .filter { (minute, _) -> minute in period.minuteStart() until period.minuteEnd() }
        .groupBy({ (minute, _) -> minute / BAR_MINUTES * BAR_MINUTES }, { (_, busy) -> busy })
        .map { (start, values) -> QueueBar(start, values.average()) }
        .sortedBy { it.startMinute }

fun List<QueueBar>.indexAt(minute: Int): Int = indexOfFirst { minute in it.startMinute until it.startMinute + BAR_MINUTES }

/** When the queue drops below a third of its peak for the rest of the meal. Null if it already has, or never does. */
fun quietFrom(bars: List<QueueBar>, now: Int): Int? {
    val limit = (bars.maxOfOrNull { it.busy } ?: return null) / 3
    val lastBusy = bars.lastOrNull { it.busy > limit } ?: return null
    return bars.firstOrNull { it.startMinute > lastBusy.startMinute && it.startMinute > now }
        ?.takeIf { lastBusy.startMinute + BAR_MINUTES > now }
        ?.startMinute
}

/** The reported wait decides. The forecast only matters while few people report, against the user's own [busyAbove]. */
fun queueLevel(waitMinutes: Int, forecast: Double?, busyAbove: Int): QueueLevel =
    when {
        waitMinutes >= LONG_WAIT -> QueueLevel.LONG
        forecast != null && forecast >= busyAbove ->
            if (waitMinutes >= MEDIUM_WAIT) QueueLevel.LONG else QueueLevel.USUALLY_BUSY
        waitMinutes >= MEDIUM_WAIT -> QueueLevel.MEDIUM
        else -> QueueLevel.SHORT
    }

fun minuteOfDay(time: String): Int? {
    val (hour, minute) = time.split(":").map { it.toIntOrNull() ?: return null }.takeIf { it.size >= 2 } ?: return null
    return hour * 60 + minute
}

fun formatMinute(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)
