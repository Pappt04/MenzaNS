package st.misa.menzomat.card.data.nfc

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import st.misa.menzomat.card.domain.model.NfcStatus
import st.misa.menzomat.card.domain.nfc.NfcReader
import st.misa.menzomat.card.domain.nfc.NfcTag
import st.misa.menzomat.core.domain.desfire.Transceiver

/**
 * Android's reader mode only works while an activity is in the foreground, so the activity calls
 * [enable] from `onResume` and [disable] from `onPause`.
 *
 * NFC can be switched on or off without the activity pausing (the quick settings tile), so while it
 * is in the foreground the reader also follows the adapter's state broadcasts.
 */
class AndroidNfcReader(context: Context) : NfcReader {
    /**
     * Android has no adapter while its NFC service is not running, as just after boot or while it restarts. This
     * reader is made when the process starts, often for a widget, so a missing adapter is looked for again at every
     * [enable] and adapter state broadcast: kept from the start, it read as a phone without NFC until the process
     * ended.
     */
    private val adapterLookup = RetriedLookup { NfcAdapter.getDefaultAdapter(context) }

    /** As found last; once found it never changes. */
    @Volatile
    private var adapter: NfcAdapter? = adapterLookup.get()

    private val _status = MutableStateFlow(currentStatus())
    override val status: StateFlow<NfcStatus> = _status.asStateFlow()

    private val _tags = MutableSharedFlow<NfcTag>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val tags: Flow<NfcTag> = _tags.asSharedFlow()

    /** Shared by every tag: one conversation with a card at a time. */
    private val ioLock = Mutex()

    /** The activity in the foreground, between [enable] and [disable]. */
    private var foregroundActivity: Activity? = null

    /** The activity [adapterStateReceiver] is registered with, if any. */
    private var receiverActivity: Activity? = null

    /** The card seen last, ignored once the app is left ([ignoreCardStillThere]); set on a binder thread. */
    @Volatile
    private var lastCard: Tag? = null

    /** The main thread, where the activity calls [enable] and [disable]. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Asks for reader mode, more than once ([requestReaderMode]); cancelled when the activity pauses. */
    private var readerModeRequests: Job? = null

    /** Whether a card came since reader mode was last started; set on a binder thread. */
    @Volatile
    private var isCardSeen = false

    private val adapterStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val reported = nfcStatusFor(intent.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE, -1)) ?: return
            // The NFC service sends this when it comes up too, so an adapter missing at [enable] may be there now.
            adapter = adapterLookup.get()
            val status = if (adapter == null) NfcStatus.Unavailable else reported
            _status.value = status
            // Reader mode asked for while NFC was off may not survive it coming on, so ask again.
            if (status == NfcStatus.Ready) foregroundActivity?.let(::startReaderMode)
        }
    }

    fun enable(activity: Activity) {
        foregroundActivity = activity
        adapter = adapterLookup.get()
        if (receiverActivity !== activity) {
            receiverActivity?.unregisterReceiver(adapterStateReceiver)
            // The NFC service sends this broadcast, not the system, so a not-exported receiver would
            // miss it. It is a protected broadcast: no other app can send it. Registered with no adapter
            // too: a service still starting sends it once it is on, and the app hears NFC come up.
            ContextCompat.registerReceiver(
                activity,
                adapterStateReceiver,
                IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED),
                ContextCompat.RECEIVER_EXPORTED,
            )
            receiverActivity = activity
        }
        // Read after registering: NFC switched off in between would otherwise be missed, and the app would keep
        // asking for a card. A broadcast sent since registering may still arrive after this read with an older
        // state, but broadcasts arrive in order on this thread, so the last one, the current state, wins.
        _status.value = currentStatus()
        startReaderMode(activity)
    }

    /** @param opensOnTap whether a card Android finds from now on may open the app again. */
    fun disable(activity: Activity, opensOnTap: Boolean) {
        if (foregroundActivity === activity) {
            foregroundActivity = null
            readerModeRequests?.cancel()
            if (receiverActivity === activity) {
                activity.unregisterReceiver(adapterStateReceiver)
                receiverActivity = null
            }
            if (opensOnTap) ignoreCardStillThere()
        }
        ifNfcServiceDied(Unit) { adapter?.disableReaderMode(activity) }
    }

    /** A card Android found while the app was not listening, to be read like any other. */
    internal fun foundBySystem(tag: Tag): NfcTag {
        lastCard = tag
        return IsoDepTag(tag, ioLock)
    }

    /**
     * Android looks for cards again once reader mode ends. Finding the one still lying on the phone, it would open
     * the app the user has just left (`CardTapActivity`), so that card is ignored until it is lifted. Ignoring it
     * also disconnects it, so a read in progress is finished first, and waited for off the main thread: that one
     * may be blocked by `CardTapActivity`, whose own read needs the lock.
     */
    private fun ignoreCardStillThere() {
        val tag = lastCard ?: return
        lastCard = null
        if (ioLock.tryLock()) {
            try {
                ignore(tag)
            } finally {
                ioLock.unlock()
            }
        } else {
            scope.launch(Dispatchers.Default) { ioLock.withLock { ignore(tag) } }
        }
    }

    private fun ignore(tag: Tag) {
        runCatching { adapter?.ignore(tag, IGNORE_UNTIL_GONE_MS, null, null) }
    }

    private fun startReaderMode(activity: Activity) {
        readerModeRequests?.cancel()
        isCardSeen = false
        readerModeRequests = scope.launch {
            requestReaderMode(isCardSeen = { isCardSeen }) { enableReaderMode(activity) }
        }
    }

    private fun enableReaderMode(activity: Activity) {
        val options = Bundle().apply { putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, PRESENCE_CHECK_MS) }
        adapter?.enableReaderMode(
            activity,
            { tag ->
                isCardSeen = true
                lastCard = tag
                _tags.tryEmit(IsoDepTag(tag, ioLock))
            },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            options,
        )
    }

    private fun currentStatus(): NfcStatus {
        val adapter = adapter
        return when {
            adapter == null -> NfcStatus.Unavailable
            !ifNfcServiceDied(false) { adapter.isEnabled } -> NfcStatus.Disabled
            else -> NfcStatus.Ready
        }
    }

    private companion object {
        const val PRESENCE_CHECK_MS = 250

        /** How long the card must be gone before it counts as lifted; Android looks for cards every 100 to 500 ms. */
        const val IGNORE_UNTIL_GONE_MS = 1_000
    }
}

/** Looks for something with [find] until it is found, then keeps it. */
internal class RetriedLookup<T : Any>(private val find: () -> T?) {
    /** Found on whatever thread made the reader, often a widget's, and read on the main thread. */
    @Volatile
    private var found: T? = null

    fun get(): T? = found ?: find()?.also { found = it }
}

/** What an adapter state broadcast means for reading cards; null for a state that changes nothing yet. */
internal fun nfcStatusFor(adapterState: Int): NfcStatus? = when (adapterState) {
    NfcAdapter.STATE_ON -> NfcStatus.Ready
    NfcAdapter.STATE_OFF, NfcAdapter.STATE_TURNING_OFF -> NfcStatus.Disabled
    else -> null
}

private class IsoDepTag(private val tag: Tag, private val lock: Mutex) : NfcTag {
    override val uid: String = tag.id.toHexString(HexFormat.UpperCase)

    override suspend fun <T> useTransceiver(block: suspend (Transceiver) -> T): T =
        withIsoDep(lock, open = { IsoDep.get(tag)?.let(::PlatformIsoDep) }, block)
}

private class PlatformIsoDep(private val isoDep: IsoDep) : IsoDepLink {
    override fun connect() = isoDep.connect()
    override fun setTimeout(millis: Int) {
        isoDep.timeout = millis
    }
    override fun transceive(apdu: ByteArray): ByteArray = isoDep.transceive(apdu)
    override fun close() = isoDep.close()
}
