package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

data class ApproxLocationResult(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

object LocationHelper {

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationServiceEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    @SuppressLint("MissingPermission")
    suspend fun getApproximateLocation(context: Context): Result<ApproxLocationResult> {
        if (!hasCoarseLocationPermission(context)) {
            return Result.failure(SecurityException("Autorisation de localisation approximative refusée."))
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Service de localisation indisponible sur cet appareil."))

        if (!LocationManagerCompat.isLocationEnabled(manager)) {
            return Result.failure(IllegalStateException("Activez la localisation dans les paramètres de votre appareil."))
        }

        val lastKnown = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER,
        ).mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        val fresh = if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 5 * 60 * 1000L) {
            lastKnown
        } else {
            val provider = when {
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> LocationManager.PASSIVE_PROVIDER
            }
            withTimeoutOrNull(8_000L) {
                requestSingleFix(context, manager, provider)
            } ?: lastKnown
        }

        val finalLocation = fresh
            ?: return Result.failure(IllegalStateException("Impossible d’obtenir votre position actuelle. Réessayez en extérieur ou avec le Wi-Fi activé."))

        val label = reverseGeocodeLabel(context, finalLocation.latitude, finalLocation.longitude)
        return Result.success(
            ApproxLocationResult(
                latitude = finalLocation.latitude,
                longitude = finalLocation.longitude,
                label = label,
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        manager: LocationManager,
        provider: String,
    ): Location? = suspendCancellableCoroutine { cont ->
        val cancelSignal = CancellationSignal()
        cont.invokeOnCancellation { cancelSignal.cancel() }
        try {
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                cancelSignal,
                ContextCompat.getMainExecutor(context),
            ) { location ->
                if (cont.isActive) {
                    cont.resume(location)
                }
            }
        } catch (_: Exception) {
            if (cont.isActive) {
                cont.resume(null)
            }
        }
    }

    private suspend fun reverseGeocodeLabel(
        context: Context,
        lat: Double,
        lon: Double,
    ): String = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext ""
        runCatching {
            val geocoder = Geocoder(context, Locale.FRANCE)
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { list ->
                        if (cont.isActive) cont.resume(list.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
            listOfNotNull(
                address?.subLocality ?: address?.featureName,
                address?.locality ?: address?.subAdminArea,
                address?.countryName,
            ).map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(", ").take(120)
        }.getOrDefault("")
    }

    fun openCoordinatesInMaps(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String,
    ): Result<Unit> = runCatching {
        val encodedLabel = URLEncoder.encode(label.ifBlank { "Participant Savoir" }, "UTF-8")
        val geoUri = "geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)".toUri()
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        if (geoIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(geoIntent)
        } else {
            val osmUrl = "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=13/$latitude/$longitude"
            context.startActivity(Intent(Intent.ACTION_VIEW, osmUrl.toUri()))
        }
    }

    fun openCityInMaps(
        context: Context,
        city: String,
        neighborhood: String,
    ): Result<Unit> = runCatching {
        val query = listOf(neighborhood.trim(), city.trim()).filter { it.isNotEmpty() }.joinToString(", ")
        val encoded = URLEncoder.encode(query.ifBlank { "Abidjan" }, "UTF-8")
        val geoUri = "geo:0,0?q=$encoded".toUri()
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        if (geoIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(geoIntent)
        } else {
            val osmUrl = "https://www.openstreetmap.org/search?query=$encoded"
            context.startActivity(Intent(Intent.ACTION_VIEW, osmUrl.toUri()))
        }
    }
}
