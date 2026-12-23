package com.pappt04.menzans.models

data class MealPreferences(
    var breakfast: Int = 0,
    var lunch: Int = 0,
    var dinner: Int = 0,
    var balance: Int = 0,
) {
    /** 0 is breakfast, 1 lunch, 2 dinner. */
    fun count(meal: Int) = listOf(breakfast, lunch, dinner)[meal]

    fun withCount(meal: Int, count: Int) =
        when (meal) {
            0 -> copy(breakfast = count)
            1 -> copy(lunch = count)
            else -> copy(dinner = count)
        }
}
