package com.pappt04.menzans.models

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** How the card dates are stored, the same as the date pickers write. */
val cardDate: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy MMM dd", Locale.ENGLISH)

data class CardPreferences(
    var surname: String = "",
    var name: String = "",
    var index: String = "",
    var cardnumber: String = "",
    var isicnumber: String = "",
    var faculty: String = "",
    var dateofbirth: String = "",
    var issued: String = "",
    var validuntil: String = "",
    /** When the card was last held to the phone, in epoch milliseconds. 0 if never. */
    var lastread: Long = 0,
    var xp: String = "",
    var lasttransaction: String = "",
    /** Meals eaten in the last transaction, as "breakfast,lunch,dinner"; all zero for a purchase. The two below are the same. */
    var lastmeals: String = "",
    var lefttobuy: String = "",
    var nextmonth: String = "",
    /** Unused meals on the card that no longer count. */
    var expiredmeals: Int = 0,
)

/** Days left until the last valid day, negative once it has passed. Null without a readable date. */
fun CardPreferences.daysValid(today: LocalDate = LocalDate.now()): Int? =
    runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(validuntil, cardDate)).toInt() }.getOrNull()

/** "1,0,2" as counts; null when there is nothing worth showing. */
fun mealCounts(stored: String): List<Int>? =
    stored.split(",").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 3 && it.any { count -> count > 0 } }
