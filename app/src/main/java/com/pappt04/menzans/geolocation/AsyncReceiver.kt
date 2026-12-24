package com.pappt04.menzans.geolocation

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Without this Android may kill the process as soon as onReceive returns, before the work is done. */
internal fun BroadcastReceiver.launchAsync(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}
