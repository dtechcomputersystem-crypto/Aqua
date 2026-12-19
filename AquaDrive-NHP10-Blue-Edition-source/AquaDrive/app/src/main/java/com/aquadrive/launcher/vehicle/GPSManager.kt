package com.aquadrive.launcher.vehicle

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GpsState(
    val hasPermission: Boolean = false,
    val providerEnabled: Boolean = true,
    val fix: Boolean = false,
    val satellitesUsed: Int = 0,
    /** null when there is no valid fix: the UI shows "--", never a made-up number */
    val speedKmh: Float? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyM: Float? = null
)

class GPSManager(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun updates(): Flow<GpsState> = callbackFlow {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!hasPermission()) {
            trySend(GpsState(hasPermission = false))
            awaitClose { }
            return@callbackFlow
        }

        var state = GpsState(hasPermission = true, providerEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
        var lastFix = 0L
        trySend(state)

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                lastFix = SystemClock.elapsedRealtime()
                val kmh = if (location.hasSpeed()) location.speed * 3.6f else null
                state = state.copy(
                    fix = true,
                    speedKmh = kmh?.let { if (it < 1.5f) 0f else it },
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyM = if (location.hasAccuracy()) location.accuracy else null
                )
                trySend(state)
            }

            override fun onProviderEnabled(provider: String) {
                state = state.copy(providerEnabled = true); trySend(state)
            }

            override fun onProviderDisabled(provider: String) {
                state = state.copy(providerEnabled = false, fix = false, speedKmh = null); trySend(state)
            }

            @Deprecated("Deprecated in Java")
            @Suppress("OVERRIDE_DEPRECATION")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }

        val gnss = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                var used = 0
                for (i in 0 until status.satelliteCount) if (status.usedInFix(i)) used++
                state = state.copy(satellitesUsed = used)
                trySend(state)
            }
        }

        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
            lm.registerGnssStatusCallback(gnss, Handler(Looper.getMainLooper()))
        } catch (_: SecurityException) {
            trySend(GpsState(hasPermission = false))
        } catch (_: IllegalArgumentException) {
            trySend(state.copy(providerEnabled = false))
        }

        // The fix is considered lost when no location arrives for 6 seconds.
        val watchdog = launch {
            while (isActive) {
                delay(2000)
                if (state.fix && SystemClock.elapsedRealtime() - lastFix > 6000) {
                    state = state.copy(fix = false, speedKmh = null)
                    trySend(state)
                }
            }
        }

        awaitClose {
            watchdog.cancel()
            lm.removeUpdates(listener)
            lm.unregisterGnssStatusCallback(gnss)
        }
    }
}
