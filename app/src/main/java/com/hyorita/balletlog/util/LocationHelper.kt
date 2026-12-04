package com.hyorita.balletlog.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Simple coordinate pair — avoids pulling `android.location.Location` or
 *  `LatLng` into call sites that don't otherwise need a Maps/Location import. */
data class Coordinate(val latitude: Double, val longitude: Double)

object LocationHelper {
    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    /** One-shot current location, or null without a granted permission or a
     *  fix available. Never throws — a failed lookup just means the map falls
     *  back to its default region. */
    suspend fun getCurrentLocation(context: Context): Coordinate? {
        if (!hasPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            try {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        cont.resume(location?.let { Coordinate(it.latitude, it.longitude) })
                    }
                    .addOnFailureListener { cont.resume(null) }
            } catch (_: SecurityException) {
                cont.resume(null)
            }
        }
    }

    /** Straight-line distance in meters between two coordinates. */
    fun distanceMeters(a: Coordinate, b: Coordinate): Double {
        val result = FloatArray(1)
        android.location.Location.distanceBetween(
            a.latitude, a.longitude, b.latitude, b.longitude, result
        )
        return result[0].toDouble()
    }
}
