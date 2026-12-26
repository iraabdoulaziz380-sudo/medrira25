package com.medira.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.medira.app.domain.model.DeviceCoordinates
import kotlinx.coroutines.tasks.await

class MediraLocationManager(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isGpsEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    @SuppressLint("MissingPermission")
    suspend fun getOneShotLocation(): Result<DeviceCoordinates> = runCatching {
        if (!hasLocationPermission()) {
            error("Autorisation GPS refusée. Activez la localisation pour MEDIRA.")
        }
        if (!isGpsEnabled()) {
            error("Le GPS est désactivé sur votre téléphone. Activez la localisation dans les paramètres.")
        }

        // 1. Try Google Fused Location Provider (one-shot)
        val fused = runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val loc: Location? = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
                ?: client.lastLocation.await()
            loc
        }.getOrNull()

        if (fused != null) {
            return@runCatching DeviceCoordinates(
                latitude = fused.latitude,
                longitude = fused.longitude,
                accuracyMeters = fused.accuracy,
                providerLabel = "Fused GPS"
            )
        }

        // 2. Fallback to Android framework LocationManager (works without Google Play Services)
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        val best = providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        if (best != null) {
            return@runCatching DeviceCoordinates(
                latitude = best.latitude,
                longitude = best.longitude,
                accuracyMeters = best.accuracy,
                providerLabel = best.provider ?: "GPS"
            )
        }

        error("Position GPS introuvable pour le moment. Placez-vous près d'une fenêtre ou réessayez.")
    }
}
