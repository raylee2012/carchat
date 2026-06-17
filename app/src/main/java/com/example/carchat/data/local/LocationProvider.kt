package com.example.carchat.data.local

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun getLastLocation(): DoubleArray {
        if (!isPermissionGranted()) return doubleArrayOf(DEFAULT_LNG, DEFAULT_LAT)
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return doubleArrayOf(DEFAULT_LNG, DEFAULT_LAT)

        var location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        if (location == null) {
            location = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }
        if (location != null) return doubleArrayOf(location.longitude, location.latitude)

        location = requestFreshLocation(locationManager, LocationManager.GPS_PROVIDER)
        if (location == null) {
            location = requestFreshLocation(locationManager, LocationManager.NETWORK_PROVIDER)
        }
        if (location == null) return doubleArrayOf(DEFAULT_LNG, DEFAULT_LAT)
        return doubleArrayOf(location.longitude, location.latitude)
    }

    private fun requestFreshLocation(locationManager: LocationManager, provider: String): Location? {
        if (!locationManager.isProviderEnabled(provider)) return null
        val result = arrayOfNulls<Location>(1)
        val latch = CountDownLatch(1)
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                result[0] = location
                latch.countDown()
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) {
                latch.countDown()
            }
        }

        return try {
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            latch.await(LOCATION_TIMEOUT_SECONDS.toLong(), TimeUnit.SECONDS)
            result[0]
        } catch (e: Exception) {
            null
        } finally {
            locationManager.removeUpdates(listener)
        }
    }

    fun isPermissionGranted(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val LOCATION_TIMEOUT_SECONDS = 5
        private const val DEFAULT_LNG = 114.264573
        private const val DEFAULT_LAT = 30.405298
    }
}
