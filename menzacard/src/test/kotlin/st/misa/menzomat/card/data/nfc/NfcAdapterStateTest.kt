package st.misa.menzomat.card.data.nfc

import android.nfc.NfcAdapter
import st.misa.menzomat.card.domain.model.NfcStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NfcAdapterStateTest {

    @Test
    fun `NFC turned on is ready`() {
        assertEquals(NfcStatus.Ready, nfcStatusFor(NfcAdapter.STATE_ON))
    }

    @Test
    fun `NFC turned off is disabled`() {
        assertEquals(NfcStatus.Disabled, nfcStatusFor(NfcAdapter.STATE_OFF))
    }

    @Test
    fun `NFC turning off is already disabled because cards can no longer be read`() {
        assertEquals(NfcStatus.Disabled, nfcStatusFor(NfcAdapter.STATE_TURNING_OFF))
    }

    @Test
    fun `NFC turning on changes nothing until it is on`() {
        assertNull(nfcStatusFor(NfcAdapter.STATE_TURNING_ON))
    }

    @Test
    fun `an unknown state changes nothing`() {
        assertNull(nfcStatusFor(-1))
    }
}
