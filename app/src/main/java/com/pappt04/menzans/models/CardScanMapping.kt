package com.pappt04.menzans.models

import com.pappt04.menzacard.CardScan
import com.pappt04.menzans.R
import kotlinx.datetime.toJavaLocalDate
import st.misa.menzomat.card.domain.model.ExtraValue
import st.misa.menzomat.card.domain.model.MealBalance

private fun MealBalance.stored() = "$breakfast,$lunch,$dinner"

/** The counts on the card replace ours; whatever could not be read stays as it was. */
fun MealPreferences.updatedFrom(scan: CardScan.Read) =
    MealPreferences(
        breakfast = scan.usableMeals?.breakfast ?: breakfast,
        lunch = scan.usableMeals?.lunch ?: lunch,
        dinner = scan.usableMeals?.dinner ?: dinner,
        balance = scan.card.cashBalanceRsd ?: balance,
    )

/** The date of birth and the ISIC number are not read from the card, so the typed ones stay. */
fun CardPreferences.updatedFrom(scan: CardScan.Read, facultyName: String?) =
    copy(
        surname = scan.card.holder?.lastName ?: surname,
        name = scan.card.holder?.firstName ?: name,
        index = scan.card.institution?.studentId ?: index,
        cardnumber = scan.card.cardNumber ?: cardnumber,
        faculty = facultyName ?: faculty,
        issued = scan.card.validity?.issuedOn?.toJavaLocalDate()?.format(cardDate) ?: issued,
        validuntil = scan.card.validity?.validUntil?.toJavaLocalDate()?.format(cardDate) ?: validuntil,
        xp = (scan.card.extras.find { it.key == "transaction-counter" }?.value as? ExtraValue.Text)?.text ?: xp,
        // The date and the meals belong together, so a date that could not be read does not leave the old one behind.
        lasttransaction = scan.card.lastTransaction?.let { it.date?.toJavaLocalDate()?.format(cardDate).orEmpty() } ?: lasttransaction,
        lastmeals = scan.card.lastTransaction?.mealsEaten?.stored() ?: lastmeals,
        lefttobuy = scan.card.mealsLeftToBuy?.stored() ?: lefttobuy,
        nextmonth = scan.card.nextMonthMeals?.stored() ?: nextmonth,
        expiredmeals = scan.usableMeals?.let { if (it.isEmpty) scan.card.meals?.total else 0 } ?: 0,
    )

/** Null for a faculty we have no name for. */
fun facultyNameRes(key: String?): Int? =
    when (key) {
        "ns-ftn" -> R.string.faculty_of_technical_sciences
        "ns-ff" -> R.string.faculty_of_philosophy
        "ns-mf" -> R.string.faculty_of_medicine
        "ns-pmf" -> R.string.faculty_of_sciences
        "ns-pf" -> R.string.faculty_of_law
        "ns-polj" -> R.string.faculty_of_agriculture
        "ns-tf" -> R.string.faculty_of_technology
        "ns-auns" -> R.string.academy_of_arts
        "ns-ef" -> R.string.faculty_of_economics_in_subotica
        "ns-fsfv" -> R.string.faculty_of_sport_and_physical_education
        else -> null
    }
