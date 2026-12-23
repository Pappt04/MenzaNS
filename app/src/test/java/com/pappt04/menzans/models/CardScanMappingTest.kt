package com.pappt04.menzans.models

import com.pappt04.menzacard.CardScan
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import st.misa.menzomat.card.domain.model.ExtraField
import st.misa.menzomat.card.domain.model.ExtraValue
import st.misa.menzomat.card.domain.model.Holder
import st.misa.menzomat.card.domain.model.MealBalance
import st.misa.menzomat.card.domain.model.StudentCard
import st.misa.menzomat.card.domain.model.Transaction
import st.misa.menzomat.card.domain.model.Validity

class CardScanMappingTest {
    @Test
    fun `card values replace ours`() {
        val scan = CardScan.Read(
            StudentCard(
                holder = Holder("Ana", "Anić"),
                cashBalanceRsd = 48,
                validity = Validity(issuedOn = LocalDate(2026, 10, 5), validUntil = null),
            ),
            MealBalance(30, 31, 29),
        )
        assertEquals(MealPreferences(30, 31, 29, 48), MealPreferences(1, 2, 3, 4).updatedFrom(scan))

        val card = CardPreferences(dateofbirth = "2004 Jan 01", validuntil = "2027 Oct 31").updatedFrom(scan, "FTN")
        assertEquals(
            CardPreferences(
                surname = "Anić", name = "Ana", faculty = "FTN", dateofbirth = "2004 Jan 01",
                issued = "2026 Oct 05", validuntil = "2027 Oct 31",
            ),
            card,
        )
    }

    @Test
    fun `transaction, xp and expired meals are taken over`() {
        val card = StudentCard(
            meals = MealBalance(3, 10, 5),
            mealsLeftToBuy = MealBalance(27, 20, 25),
            lastTransaction = Transaction(LocalDate(2026, 10, 9), MealBalance(0, 1, 0)),
            extras = listOf(ExtraField("transaction-counter", "Menza XP", ExtraValue.Text("412"))),
        )
        val read = CardPreferences().updatedFrom(CardScan.Read(card, MealBalance.NONE), null)
        assertEquals(CardPreferences(xp = "412", lasttransaction = "2026 Oct 09", lastmeals = "0,1,0", lefttobuy = "27,20,25", expiredmeals = 18), read)
        assertEquals(0, read.updatedFrom(CardScan.Read(card, card.meals), null).expiredmeals)
        // A purchase whose date could not be read must not keep the date of the earlier one.
        val purchase = StudentCard(lastTransaction = Transaction(null, MealBalance.NONE))
        assertEquals("", read.updatedFrom(CardScan.Read(purchase, null), null).lasttransaction)
    }

    @Test
    fun `days until the card expires`() {
        val today = java.time.LocalDate.of(2026, 12, 23)
        assertEquals(0, CardPreferences(validuntil = "2026 Dec 23").daysValid(today))
        assertEquals(-53, CardPreferences(validuntil = "2026 Oct 31").daysValid(today))
        assertNull(CardPreferences(validuntil = "").daysValid(today))
    }

    @Test
    fun `empty meal counts are not shown`() {
        assertEquals(listOf(0, 1, 0), mealCounts("0,1,0"))
        assertNull(mealCounts("0,0,0"))
        assertNull(mealCounts(""))
    }

    @Test
    fun `unreadable fields keep what the user had`() {
        val scan = CardScan.Read(StudentCard(), usableMeals = null)
        assertEquals(MealPreferences(1, 2, 3, 4), MealPreferences(1, 2, 3, 4).updatedFrom(scan))
        assertEquals(CardPreferences(name = "Ana", faculty = "FTN"), CardPreferences(name = "Ana", faculty = "FTN").updatedFrom(scan, null))
    }
}
