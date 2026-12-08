package com.rescuemesh.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class OfflineLocation(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val provider: String = "NONE",
    val timestamp: Long = 0L,
    val hasFix: Boolean = false
) {
    fun formatCoordinates(): String {
        if (!hasFix || latitude == null || longitude == null) return "Acquiring GPS fix..."
        val latStr = String.format("%.5f° %s", kotlin.math.abs(latitude), if (latitude >= 0) "N" else "S")
        val lonStr = String.format("%.5f° %s", kotlin.math.abs(longitude), if (longitude >= 0) "E" else "W")
        val elevStr = altitudeMeters?.let { " · Elev ${it.toInt()}m" } ?: ""
        return "$latStr, $lonStr$elevStr"
    }
}

/**
 * Hardware GPS & Passive Location Monitor (100% offline, requires zero internet)
 */
class OfflineLocationProvider(private val context: Context) {
    companion object {
        private const val TAG = "OfflineLocation"
        private const val EARTH_RADIUS_METERS = 6371000.0

        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return EARTH_RADIUS_METERS * c
        }

        fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val dLon = Math.toRadians(lon2 - lon1)
            val y = sin(dLon) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
            val brng = Math.toDegrees(atan2(y, x))
            return (brng + 360.0) % 360.0
        }

        fun compassCardinal(bearingDeg: Double): String {
            val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = (((bearingDeg + 22.5) % 360.0) / 45.0).toInt()
            return dirs[index.coerceIn(0, 7)]
        }
    }

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val _locationState = MutableStateFlow(OfflineLocation())
    val locationState: StateFlow<OfflineLocation> = _locationState.asStateFlow()

    private var isListening = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            updateFromLocation(location)
        }

        @Deprecated("Deprecated in Android API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        val lm = locationManager ?: return
        if (!hasLocationPermission()) return

        refreshLastKnown()

        if (isListening) return
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 2f, listener, Looper.getMainLooper())
                isListening = true
            }
            if (lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, 8000L, 5f, listener, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start offline GPS updates", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshLastKnown() {
        val lm = locationManager ?: return
        if (!hasLocationPermission()) return

        val candidates = listOfNotNull(
            runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
            runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
            runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
        )
        val best = candidates.maxByOrNull { it.time }
        if (best != null) {
            updateFromLocation(best)
        }
    }

    fun stop() {
        runCatching {
            locationManager?.removeUpdates(listener)
        }
        isListening = false
    }

    private fun updateFromLocation(loc: Location) {
        _locationState.value = OfflineLocation(
            latitude = loc.latitude,
            longitude = loc.longitude,
            altitudeMeters = if (loc.hasAltitude()) loc.altitude else null,
            accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null,
            provider = loc.provider ?: "GPS",
            timestamp = loc.time,
            hasFix = true
        )
    }
}
