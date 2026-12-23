package st.misa.menzomat.card.data.nfc

import android.os.DeadObjectException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderModeRequestsTest {

    /** Follows the NFC service, which ignores an app it does not count as in the foreground yet. */
    private class FakeNfcService(private val scope: TestScope, private val foregroundAfterMs: Long) {
        var requests = 0
        var isReading = false

        fun enableReaderMode() {
            requests++
            if (scope.testScheduler.currentTime >= foregroundAfterMs) isReading = true
        }
    }

    @Test
    fun `the first request is made at once`() = runTest {
        val service = FakeNfcService(this, foregroundAfterMs = 0)
        val job = launch { requestReaderMode(isCardSeen = { false }, request = service::enableReaderMode) }
        runCurrent()
        assertEquals(1, service.requests)
        assertTrue(service.isReading)
        job.cancel()
    }

    @Test
    fun `a request ignored because the app just came to the foreground is made again`() = runTest {
        val service = FakeNfcService(this, foregroundAfterMs = 200)
        requestReaderMode(isCardSeen = { false }, request = service::enableReaderMode)
        assertTrue(service.isReading)
    }

    @Test
    fun `an app that is slow to count as in the foreground still reads`() = runTest {
        val service = FakeNfcService(this, foregroundAfterMs = 1_900)
        requestReaderMode(isCardSeen = { false }, request = service::enableReaderMode)
        assertTrue(service.isReading)
    }

    @Test
    fun `no more requests are made once a card is seen`() = runTest {
        val service = FakeNfcService(this, foregroundAfterMs = 0)
        requestReaderMode(isCardSeen = { service.isReading }, request = service::enableReaderMode)
        assertEquals(1, service.requests)
    }

    @Test
    fun `leaving the app stops the requests`() = runTest {
        val service = FakeNfcService(this, foregroundAfterMs = 5_000)
        val job = launch { requestReaderMode(isCardSeen = { false }, request = service::enableReaderMode) }
        advanceTimeBy(100)
        job.cancel()
        advanceUntilIdle()
        assertEquals(1, service.requests)
    }

    @Test
    fun `a service that died is asked again once it is back`() = runTest {
        val service = FakeNfcService(this, foregroundAfterMs = 0)
        requestReaderMode(isCardSeen = { false }) {
            // What NfcAdapter throws when it finds the service dead and cannot reach a new one.
            if (testScheduler.currentTime < 400) throw RuntimeException(DeadObjectException())
            service.enableReaderMode()
        }
        assertTrue(service.isReading)
    }

    @Test
    fun `a call to a dead service gives the fallback`() {
        assertEquals("gone", ifNfcServiceDied("gone") { throw RuntimeException(DeadObjectException()) })
        assertEquals("gone", ifNfcServiceDied("gone") { throw UnsupportedOperationException() })
        assertEquals("on", ifNfcServiceDied("gone") { "on" })
    }

    @Test
    fun `other errors are not taken for a dead service`() {
        assertFailsWith<IllegalStateException> { ifNfcServiceDied(Unit) { error("a bug") } }
    }
}
