package com.example.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Resolves the foreground device location to a city; coordinates are not stored or uploaded to GlamSpot. */
@Suppress("DEPRECATION", "MissingPermission")
suspend fun detectCity(context: Context): String {
  val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
  val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
  check(fine || coarse) { "Location permission required." }
  val options = buildList {
    if (fine) add(LocationManager.GPS_PROVIDER)
    add(LocationManager.NETWORK_PROVIDER)
  }.filter { manager.isProviderEnabled(it) }
  check(options.isNotEmpty()) { "Enable device location." }
  val location = withTimeoutOrNull(15_000) {
    suspendCancellableCoroutine<Location> { continuation ->
      val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
          manager.removeUpdates(this)
          if (continuation.isActive) continuation.resume(location)
        }
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
      }
      continuation.invokeOnCancellation { manager.removeUpdates(listener) }
      try {
        options.forEach { manager.requestSingleUpdate(it, listener, Looper.getMainLooper()) }
      } catch (error: Exception) {
        manager.removeUpdates(listener)
        if (continuation.isActive) continuation.resumeWithException(error)
      }
    }
  } ?: error("No location signal.")
  return withContext(Dispatchers.IO) {
    check(Geocoder.isPresent()) { "City lookup unavailable." }
    val address = Geocoder(context, Locale.ENGLISH).getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
    address?.locality?.takeIf { it.isNotBlank() }
      ?: address?.subAdminArea?.takeIf { it.isNotBlank() }
      ?: error("City not found.")
  }
}
