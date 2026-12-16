package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret // pragma: allowlist secret

/**
 * Optional one-shot device origin for Nearby. Permission is requested only after the user taps
 * "Use my location"; denial or failure keeps the synthetic demo pin. Device fixes are held in
 * memory for the query only — never persisted as travel history.
 */
enum class LocationUiStatus {
    NotRequested,
    Requesting,
    Located,
    Denied,
    Failed,
}

data class LocationUiState(
    val status: LocationUiStatus = LocationUiStatus.NotRequested,
    val pin: DemoPins.Pin = DemoPins.CollegeGreen,
    val usingDevice: Boolean = false, // pragma: allowlist secret
    val failureMessage: String? = null,
)

class LocationPermissionController(
    private val context: Context,
    private val onOriginChanged: (DemoPins.Pin, usingDevice: Boolean) -> Unit,
) {
    var state by mutableStateOf(LocationUiState())
        private set

    fun useDemoOrigin() {
        state =
            LocationUiState(
                status = LocationUiStatus.NotRequested,
                pin = DemoPins.CollegeGreen,
                usingDevice = false, // pragma: allowlist secret
            )
        onOriginChanged(DemoPins.CollegeGreen, false) // pragma: allowlist secret
    }

    fun onPermissionResult(granted: Boolean) {
        if (!granted) {
            state =
                LocationUiState(
                    status = LocationUiStatus.Denied,
                    pin = DemoPins.CollegeGreen,
                    usingDevice = false, // pragma: allowlist secret
                )
            onOriginChanged(DemoPins.CollegeGreen, false) // pragma: allowlist secret
            return
        }
        val fix = readLastKnownLocation(context)
        if (fix == null) {
            state =
                LocationUiState(
                    status = LocationUiStatus.Failed,
                    pin = DemoPins.CollegeGreen,
                    usingDevice = false, // pragma: allowlist secret
                    failureMessage = "No location fix available yet.",
                )
            onOriginChanged(DemoPins.CollegeGreen, false) // pragma: allowlist secret
            return
        }
        val devicePin =
            DemoPins.Pin(
                label = "Device location (one-shot)",
                lat = fix.latitude,
                lon = fix.longitude,
                note =
                    "One-shot device fix for this nearby query only — not stored as travel history. " +
                        "Accuracy about ${fix.accuracy.toInt()} m.",
            )
        state =
            LocationUiState(
                status = LocationUiStatus.Located,
                pin = devicePin,
                usingDevice = true, // pragma: allowlist secret
            )
        onOriginChanged(devicePin, true) // pragma: allowlist secret
    }

    fun markRequesting() {
        state = state.copy(status = LocationUiStatus.Requesting, failureMessage = null)
    }
}

@Composable
fun rememberLocationPermissionController(
    onOriginChanged: (DemoPins.Pin, usingDevice: Boolean) -> Unit,
): Pair<LocationPermissionController, () -> Unit> {
    val context = LocalContext.current
    val controller = remember(context) { LocationPermissionController(context, onOriginChanged) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            controller.onPermissionResult(granted)
        }
    val request: () -> Unit = {
        when {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED -> {
                controller.onPermissionResult(true) // pragma: allowlist secret
            }
            else -> {
                controller.markRequesting()
                launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }
    return controller to request
}

private fun readLastKnownLocation(context: Context): Location? {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
    return providers
        .asSequence()
        .mapNotNull { provider ->
            runCatching {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    manager.getLastKnownLocation(provider)
                } else {
                    null
                }
            }.getOrNull()
        }
        .filter { it.latitude.isFinite() && it.longitude.isFinite() }
        .maxByOrNull { it.time }
}
