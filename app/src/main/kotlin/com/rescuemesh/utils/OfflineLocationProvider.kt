package com.rescuemesh.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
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
    val speedMps: Float = 0f,
    val bearingDeg: Float? = null,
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
 * Hardware GPS, Fused Offline Location & Live Compass Heading Monitor.
 * Powers real-time movement tracking for Offline SOS Beacons and Tactical Radar (Google Maps / Find My style).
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

        /**
         * Shortest signed angle difference in [-180, 180] from phoneHeading to targetBearing
         */
        fun relativeBearingDegrees(phoneHeading: Float, targetBearing: Double): Double {
            var diff = (targetBearing - phoneHeading) % 360.0
            if (diff > 180.0) diff -= 360.0
            if (diff < -180.0) diff += 360.0
            return diff
        }
    }

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val _locationState = MutableStateFlow(OfflineLocation())
    val locationState: StateFlow<OfflineLocation> = _locationState.asStateFlow()

    private val _headingDegrees = MutableStateFlow(0f)
    val headingDegrees: StateFlow<Float> = _headingDegrees.asStateFlow()

    private var lastRawLocation: Location? = null
    private var isLocationListening = false
    private var isCompassListening = false

    // Compass sensor buffers
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasMagnetic = false
    private var smoothedAzimuthRad = 0.0
    private var hasAzimuthInit = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            acceptIfBetter(location)
        }

        @Deprecated("Deprecated in Android API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    private val compassListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    val rotMatrix = FloatArray(9)
                    val orientation = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    updateSmoothedHeading(orientation[0].toDouble())
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                    computeAccelMagHeading()
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasMagnetic = true
                    computeAccelMagHeading()
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private fun computeAccelMagHeading() {
        if (!hasGravity || !hasMagnetic) return
        val r = FloatArray(9)
        val i = FloatArray(9)
        if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(r, orientation)
            updateSmoothedHeading(orientation[0].toDouble())
        }
    }

    private fun updateSmoothedHeading(azimuthRad: Double) {
        if (!hasAzimuthInit) {
            smoothedAzimuthRad = azimuthRad
            hasAzimuthInit = true
        } else {
            // Circular low-pass filter handles -PI/+PI wraparound smoothly
            val sinVal = 0.82 * sin(smoothedAzimuthRad) + 0.18 * sin(azimuthRad)
            val cosVal = 0.82 * cos(smoothedAzimuthRad) + 0.18 * cos(azimuthRad)
            smoothedAzimuthRad = atan2(sinVal, cosVal)
        }
        val deg = ((Math.toDegrees(smoothedAzimuthRad) + 360.0) % 360.0).toFloat()
        _headingDegrees.value = deg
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

        if (isLocationListening) return
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0.5f, listener, Looper.getMainLooper())
                isLocationListening = true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.FUSED_PROVIDER, 1000L, 0.5f, listener, Looper.getMainLooper())
                isLocationListening = true
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2500L, 1f, listener, Looper.getMainLooper())
                isLocationListening = true
            }
            if (lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, 4000L, 2f, listener, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start live location updates", e)
        }
    }

    fun startCompass() {
        if (isCompassListening) return
        val sm = sensorManager ?: return
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotSensor != null) {
            sm.registerListener(compassListener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            isCompassListening = true
            return
        }
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (accel != null && mag != null) {
            sm.registerListener(compassListener, accel, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(compassListener, mag, SensorManager.SENSOR_DELAY_UI)
            isCompassListening = true
        }
    }

    fun stopCompass() {
        if (!isCompassListening) return
        runCatching { sensorManager?.unregisterListener(compassListener) }
        isCompassListening = false
    }

    @SuppressLint("MissingPermission")
    fun refreshLastKnown() {
        val lm = locationManager ?: return
        if (!hasLocationPermission()) return

        val candidates = mutableListOf<Location>()
        runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { candidates.add(it) } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { lm.getLastKnownLocation(LocationManager.FUSED_PROVIDER)?.let { candidates.add(it) } }
        }
        runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.let { candidates.add(it) } }
        runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)?.let { candidates.add(it) } }

        val best = candidates.maxByOrNull { it.time }
        if (best != null) {
            acceptIfBetter(best)
        }
    }

    fun stop() {
        runCatching { locationManager?.removeUpdates(listener) }
        stopCompass()
        isLocationListening = false
    }

    private fun acceptIfBetter(loc: Location) {
        val prev = lastRawLocation
        if (prev != null) {
            val timeDelta = loc.time - prev.time
            val isSignificantlyNewer = timeDelta > 15_000L
            val isSignificantlyOlder = timeDelta < -15_000L
            if (isSignificantlyOlder) return

            val accDelta = (loc.accuracy - prev.accuracy).toInt()
            val isMoreAccurate = accDelta < 0
            val isSameProvider = loc.provider == prev.provider
            val isSignificantlyLessAccurate = accDelta > 50

            if (!isSignificantlyNewer && !isMoreAccurate && !(timeDelta > 0 && !isSignificantlyLessAccurate) && !isSameProvider) {
                return
            }
        }
        lastRawLocation = loc
        _locationState.value = OfflineLocation(
            latitude = loc.latitude,
            longitude = loc.longitude,
            altitudeMeters = if (loc.hasAltitude()) loc.altitude else null,
            accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null,
            speedMps = if (loc.hasSpeed()) loc.speed else 0f,
            bearingDeg = if (loc.hasBearing()) loc.bearing else null,
            provider = loc.provider ?: "GPS",
            timestamp = loc.time,
            hasFix = true
        )
    }
}
