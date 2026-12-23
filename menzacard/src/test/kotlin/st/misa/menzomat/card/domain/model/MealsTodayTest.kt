package st.misa.menzomat.card.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MealsTodayTest {
    private val november = YearMonth(2026, 11)
    private val december = YearMonth(2026, 12)
    private val meals = MealBalance(breakfast = 3, lunch = 10, dinner = 7)
    private val boughtAhead = MealBalance(breakfast = 1, lunch = 2, dinner = 3)

    private fun card(month: YearMonth? = november, nextMonth: MealBalance = MealBalance.NONE) =
        StudentCard(balanceMonth = month, meals = meals, nextMonthMeals = nextMonth)

    @Test
    fun `a card without meals has nothing to show`() {
        assertNull(mealsToday(StudentCard(balanceMonth = november), carriesOver = true, LocalDate(2026, 11, 20)))
    }

    @Test
    fun `meals of the current month are shown as stored`() {
        assertEquals(MealsToday.Current(november, meals), mealsToday(card(), carriesOver = true, LocalDate(2026, 11, 30)))
    }

    @Test
    fun `a card whose month is not set yet takes the current month`() {
        val new = card(month = null).copy(isBalanceMonthUnset = true)
        for (carriesOver in listOf(true, false)) {
            assertEquals(MealsToday.Current(december, meals), mealsToday(new, carriesOver, LocalDate(2026, 12, 15)))
        }
    }

    @Test
    fun `a card whose month could not be read is taken as current`() {
        assertEquals(MealsToday.Current(null, meals), mealsToday(card(month = null), carriesOver = true, LocalDate(2027, 3, 1)))
    }

    @Test
    fun `a month still ahead of the clock is taken as current`() {
        assertEquals(MealsToday.Current(november, meals), mealsToday(card(), carriesOver = true, LocalDate(2026, 10, 31)))
    }

    @Test
    fun `meals left carry over into the next month`() {
        assertEquals(
            MealsToday.CarriedOver(month = december, meals = meals),
            mealsToday(card(), carriesOver = true, LocalDate(2026, 12, 1)),
        )
    }

    @Test
    fun `meals bought for the next month add to the carried ones`() {
        assertEquals(
            MealsToday.CarriedOver(month = december, meals = MealBalance(4, 12, 10)),
            mealsToday(card(nextMonth = boughtAhead), carriesOver = true, LocalDate(2026, 12, 31)),
        )
    }

    @Test
    fun `meals carry over from December into January`() {
        assertEquals(
            MealsToday.CarriedOver(month = YearMonth(2027, 1), meals = meals),
            mealsToday(card(month = december), carriesOver = true, LocalDate(2027, 1, 15)),
        )
    }

    @Test
    fun `meals untouched for two months are expired`() {
        assertEquals(
            MealsToday.Expired(month = november, meals = meals),
            mealsToday(card(nextMonth = boughtAhead), carriesOver = true, LocalDate(2027, 1, 1)),
        )
    }

    @Test
    fun `without carry over meals expire as soon as their month is over`() {
        assertEquals(
            MealsToday.Expired(month = november, meals = meals),
            mealsToday(card(), carriesOver = false, LocalDate(2026, 12, 1)),
        )
    }

    @Test
    fun `without carry over meals bought ahead belong to the next month`() {
        assertEquals(
            MealsToday.BoughtAhead(month = december, meals = boughtAhead),
            mealsToday(card(nextMonth = boughtAhead), carriesOver = false, LocalDate(2026, 12, 3)),
        )
    }

    @Test
    fun `without carry over meals bought ahead expire with the next month`() {
        assertEquals(
            MealsToday.Expired(month = november, meals = meals),
            mealsToday(card(nextMonth = boughtAhead), carriesOver = false, LocalDate(2027, 1, 1)),
        )
    }
}
