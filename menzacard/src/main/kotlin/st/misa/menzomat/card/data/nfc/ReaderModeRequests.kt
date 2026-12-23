package st.misa.menzomat.card.data.nfc

import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Waits between the requests, so the last one comes about two seconds after the first. */
private val RETRY_DELAYS = listOf(250, 250, 500, 1_000).map { it.milliseconds }

/**
 * Asks for reader mode at once, then a few more times until a card is seen.
 *
 * The NFC service ignores an app it does not count as in the foreground. An activity's `onResume` can run
 * before the service has caught up, mostly when the app was left a moment ago, and the app is not told: it
 * would look ready and read no card until it is left and opened again. Asking again while reader mode is
 * already on changes nothing, and a card in the middle of a read is left alone by [isCardSeen].
 *
 * A request that finds the NFC service dead is lost the same way, and the next one may find it back.
 */
internal suspend fun requestReaderMode(isCardSeen: () -> Boolean, request: () -> Unit) {
    ifNfcServiceDied(Unit, request)
    for (wait in RETRY_DELAYS) {
        delay(wait)
        if (isCardSeen()) return
        ifNfcServiceDied(Unit, request)
    }
}
