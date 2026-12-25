package com.pappt04.menzans.models

/**
 * @param score share of good votes in percent, null while there are too few votes
 * @param mine this user's vote: 1, -1 or 0
 */
data class Dish(
    val dish: String,
    val votes: Int,
    val score: Int?,
    val mine: Int,
)

/** @param today the dishes of every line of today's menu, by meal: "breakfast", "lunch" and "dinner" */
data class Dishes(
    val today: Map<String, List<List<Dish>>>,
    val ranking: List<Dish>,
)

data class DishVote(
    val dish: String,
    val vote: Int,
)

/** One entry per line of [items]. Empty when the dishes belong to a different version of the menu. */
internal fun Dishes?.forLines(period: MealPeriod, items: List<String>): List<List<Dish>> =
    this?.today?.get(period.name.lowercase())?.takeIf { it.size == items.size }.orEmpty()
