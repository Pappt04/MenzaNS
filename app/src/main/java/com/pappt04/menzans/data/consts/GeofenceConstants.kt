package com.pappt04.menzans.data.consts

import android.location.Location
import com.google.android.gms.location.Geofence
import com.pappt04.menzans.models.LandmarkDataObject

object GeofenceConstants {
    const val REQUEST_CODE = 1100

    /** Negative, because WorkManager (used by the widgets) numbers its jobs from 0 up. */
    const val REFRESH_JOB_ID = -1101

    /** Meters. Indoors a phone is often 20 to 50 m off, so a smaller area misses visits. */
    const val DEFAULT_RADIUS = 50f

    val LANDMARKS =
        arrayOf(
            LandmarkDataObject(
                "Menza",
                Location("").apply {
                    latitude = 45.245989
                    longitude = 19.849117
                },
                Geofence.NEVER_EXPIRE,
            ),
        )
}
