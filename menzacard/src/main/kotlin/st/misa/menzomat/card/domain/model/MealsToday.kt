package st.misa.menzomat.card.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

/** The card's meals as they stand on a given day, which may be after the month the card last recorded. */
sealed interface MealsToday {
    val meals: MealBalance

    /** The month the meals count for; null when it could not be read from the card. */
    val month: YearMonth?

    /** The card's month is this month or still ahead of the clock, or the card has no month (see [StudentCard.isBalanceMonthUnset]). */
    data class Current(override val month: YearMonth?, override val meals: MealBalance) : MealsToday

    /** Last month's meals, still valid this [month], with any bought ahead for it. */
    data class CarriedOver(override val month: YearMonth, override val meals: MealBalance) : MealsToday

    /** The meals bought last month for this [month]; last month's own have expired. */
    data class BoughtAhead(override val month: YearMonth, override val meals: MealBalance) : MealsToday

    /** [month]'s meals, which no longer count. */
    data class Expired(override val month: YearMonth, override val meals: MealBalance) : MealsToday
}

/**
 * The card's meals on [today]. Any use of the card, eating or buying, rewrites its month to the current one. Where
 * meals [carriesOver], those left at the end of a month still count through the next one, together with any bought
 * ahead for it, and expire once a whole month passes without the card being used. Elsewhere they expire with their
 * month, and those bought ahead are the next month's. Null when the card holds no meals.
 */
fun mealsToday(card: StudentCard, carriesOver: Boolean, today: LocalDate): MealsToday? {
    val meals = card.meals ?: return null
    val thisMonth = today.yearMonth
    val month = card.balanceMonth ?: return MealsToday.Current(thisMonth.takeIf { card.isBalanceMonthUnset }, meals)
    val boughtAhead = card.nextMonthMeals ?: MealBalance.NONE
    return when {
        thisMonth <= month -> MealsToday.Current(month, meals)
        thisMonth != month.plusMonth() -> MealsToday.Expired(month, meals)
        carriesOver -> MealsToday.CarriedOver(thisMonth, meals + boughtAhead)
        !boughtAhead.isEmpty -> MealsToday.BoughtAhead(thisMonth, boughtAhead)
        else -> MealsToday.Expired(month, meals)
    }
}
