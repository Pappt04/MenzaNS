package st.misa.menzomat.card.data.nfc

import android.os.RemoteException

/**
 * Makes a [call] to `NfcAdapter`, or gives [fallback] when Android's NFC service has died and is not back yet.
 *
 * Older Androids only log that. Newer ones throw it at the app, from every call that reaches the service, so each
 * of those goes through here. The service says when it is on again with an adapter state broadcast.
 */
internal inline fun <T> ifNfcServiceDied(fallback: T, call: () -> T): T = try {
    call()
} catch (e: UnsupportedOperationException) {
    // NfcAdapter's answer when the service dies again while it is being looked up.
    fallback
} catch (e: RuntimeException) {
    if (!e.isNfcServiceDeath) throw e
    fallback
}

/** Android wraps the death of a service in a plain [RuntimeException]. */
internal val RuntimeException.isNfcServiceDeath: Boolean get() = cause is RemoteException
