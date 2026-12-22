package com.example.integration

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.calendar.CityLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone

class LocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(): Result<CityLocation> = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            return@withContext Result.failure(SecurityException("Location permission not granted."))
        }
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLocation: Location? = null
            for (provider in providers) {
                val loc = try {
                    lm.getLastKnownLocation(provider)
                } catch (_: Exception) {
                    null
                }
                if (loc != null && (bestLocation == null || loc.time > bestLocation.time)) {
                    bestLocation = loc
                }
            }
            if (bestLocation == null) {
                return@withContext Result.failure(
                    IllegalStateException("No recent GPS/network location available. Choose a city from the list.")
                )
            }

            val lat = bestLocation.latitude
            val lon = bestLocation.longitude
            val tzId = TimeZone.getDefault().id
            var cityName = "Current Location"
            var country = tzId.substringAfter("/", tzId).replace("_", " ")
            var isIsrael = tzId.equals("Asia/Jerusalem", ignoreCase = true) ||
                (lat in 29.4..33.4 && lon in 34.2..35.9)

            try {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull()
                if (addr != null) {
                    cityName = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: cityName
                    country = addr.countryName ?: country
                    if (addr.countryCode.equals("IL", ignoreCase = true)) {
                        isIsrael = true
                    }
                }
            } catch (_: Exception) {
                // Geocoder optional; coordinates still give exact Zmanim
            }

            Result.success(
                CityLocation(
                    name = cityName,
                    country = country,
                    latitude = lat,
                    longitude = lon,
                    timeZoneId = tzId,
                    isIsrael = isIsrael
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
