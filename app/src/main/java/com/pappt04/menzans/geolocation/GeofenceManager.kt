package com.pappt04.menzans.geolocation

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.Geofence.GEOFENCE_TRANSITION_ENTER
import com.google.android.gms.location.Geofence.GEOFENCE_TRANSITION_EXIT
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.pappt04.menzans.data.consts.GeofenceConstants
import com.pappt04.menzans.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class GeofenceManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    private val tag = "GeofenceManager"
    private val client = LocationServices.getGeofencingClient(context)
    private val jobs = context.getSystemService(JobScheduler::class.java)

    private val geofencingPendingIntent by lazy {
        PendingIntent.getBroadcast(
            context,
            GeofenceConstants.REQUEST_CODE,
            Intent(context, GeofenceBroadcastReceiver::class.java),
            // Play services fills in the event, so from Android 12 on it has to be mutable explicitly.
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0,
        )
    }

    /** Makes the registered geofences match the settings. Safe to repeat: it replaces them. */
    @SuppressLint("MissingPermission")
    suspend fun sync() {
        val settings = settingsRepository.getSettings().first()
        try {
            if (!settings.geofenceEnabled) {
                jobs.cancel(GeofenceConstants.REFRESH_JOB_ID)
                client.removeGeofences(geofencingPendingIntent).await()
            } else if (hasPermissions()) {
                scheduleRefresh()
                client.addGeofences(createRequest(settings.geofenceRadius), geofencingPendingIntent).await()
            }
        } catch (e: ApiException) {
            // Location is off or Play services is missing. The next sync tries again.
            Log.w(tag, "Could not update geofences", e)
        }
    }

    private fun hasPermissions() =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_BACKGROUND_LOCATION).all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    /** Android drops geofences when location is turned off and does not tell when it is back. */
    private fun scheduleRefresh() {
        // Scheduling again would restart the period, or stop the job that is calling this.
        if (jobs.getPendingJob(GeofenceConstants.REFRESH_JOB_ID) != null) return
        jobs.schedule(
            JobInfo
                .Builder(GeofenceConstants.REFRESH_JOB_ID, ComponentName(context, GeofenceRefreshJob::class.java))
                .setPeriodic(TimeUnit.HOURS.toMillis(6))
                .setPersisted(true)
                .build(),
        )
    }

    private fun createRequest(radius: Float): GeofencingRequest =
        GeofencingRequest
            .Builder()
            // Registering forgets whether we were inside. EXIT reports a visit that ended unnoticed.
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER or GeofencingRequest.INITIAL_TRIGGER_EXIT)
            .addGeofences(
                GeofenceConstants.LANDMARKS.map {
                    Geofence
                        .Builder()
                        .setRequestId(it.key)
                        .setCircularRegion(it.location.latitude, it.location.longitude, radius)
                        .setExpirationDuration(it.expirationTimeInMillis)
                        .setTransitionTypes(GEOFENCE_TRANSITION_ENTER or GEOFENCE_TRANSITION_EXIT)
                        .build()
                },
            ).build()
}
