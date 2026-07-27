package com.example.fitnesstracker.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.*

/**
 * Wraps Google's FusedLocationProviderClient. Used by LogWorkoutActivity to
 * record a GPS breadcrumb trail and compute live distance for Running/Cycling,
 * satisfying Task 4(b)'s geolocation-component requirement.
 */
class LocationHelper(context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private var callback: LocationCallback? = null

    val route = mutableListOf<Pair<Double, Double>>()
    var totalDistanceMeters = 0.0
        private set

    @SuppressLint("MissingPermission") // caller must check ACCESS_FINE_LOCATION before calling
    fun startTracking(onUpdate: (distanceKm: Double, latestPoint: Pair<Double, Double>) -> Unit) {
        route.clear()
        totalDistanceMeters = 0.0

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
            .setMinUpdateIntervalMillis(2000L)
            .build()

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val point = location.latitude to location.longitude

                if (route.isNotEmpty()) {
                    val previous = route.last()
                    totalDistanceMeters += distanceBetween(previous, point)
                }
                route.add(point)
                onUpdate(totalDistanceMeters / 1000.0, point)
            }
        }
        fusedClient.requestLocationUpdates(request, callback as LocationCallback, null)
    }

    fun stopTracking() {
        callback?.let { fusedClient.removeLocationUpdates(it) }
        callback = null
    }

    private fun distanceBetween(a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
        val result = FloatArray(1)
        Location.distanceBetween(a.first, a.second, b.first, b.second, result)
        return result[0].toDouble()
    }
}
