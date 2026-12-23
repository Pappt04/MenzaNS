package st.misa.menzomat.card.data.profile.studentcenter

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MealCarryOverTest {
    @Test
    fun `novi sad carries meals over into the next month`() {
        assertTrue(StudentCenterProfile(StudentCenters.NoviSad).carriesMealsOver)
    }

    @Test
    fun `belgrade meals expire with their month`() {
        assertFalse(StudentCenterProfile(StudentCenters.Belgrade).carriesMealsOver)
    }
}
