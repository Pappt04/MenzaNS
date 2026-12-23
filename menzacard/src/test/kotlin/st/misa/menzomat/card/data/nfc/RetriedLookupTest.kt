package st.misa.menzomat.card.data.nfc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RetriedLookupTest {

    @Test
    fun `something missing at first is found when it comes up later`() {
        var available: String? = null
        val lookup = RetriedLookup { available }

        assertNull(lookup.get())
        available = "adapter"
        assertEquals("adapter", lookup.get())
    }

    @Test
    fun `something found is kept without looking again`() {
        var lookups = 0
        val lookup = RetriedLookup { lookups++; "adapter" }

        lookup.get()
        lookup.get()

        assertEquals(1, lookups)
    }

    @Test
    fun `something missing is looked for on every call`() {
        var lookups = 0
        val lookup = RetriedLookup<String> { lookups++; null }

        lookup.get()
        lookup.get()

        assertEquals(2, lookups)
    }
}
