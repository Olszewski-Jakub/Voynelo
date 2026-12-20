package com.sethlen.voynelo.ui.vehicles // pragma: allowlist secret

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.R // pragma: allowlist secret
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.VehicleMarker // pragma: allowlist secret

private const val SINGLE_POINT_ZOOM = 13f
private const val DARK_MAP_STYLE_JSON =
    """[
      {"elementType":"geometry","stylers":[{"color":"#1d2c3d"}]},
      {"elementType":"labels.text.fill","stylers":[{"color":"#8ec3b9"}]},
      {"elementType":"labels.text.stroke","stylers":[{"color":"#1a3646"}]},
      {"featureType":"road","elementType":"geometry","stylers":[{"color":"#304a62"}]},
      {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0e1626"}]}
    ]"""

/** Live vehicle map. Markers require fresh published GPS; camera idle drives the next bbox fetch. */
@Composable
fun VehiclesMap(
    originLat: Double,
    originLon: Double,
    vehicles: List<VehicleMarker>,
    onVisibleBounds: (minLat: Double, minLon: Double, maxLat: Double, maxLon: Double) -> Unit,
    onVehicleClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val currentOnVisibleBounds by rememberUpdatedState(onVisibleBounds)
    val currentOnVehicleClick by rememberUpdatedState(onVehicleClick)
    val dark = isSystemInDarkTheme()
    val cameraPositionState =
        rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(LatLng(originLat, originLon), SINGLE_POINT_ZOOM)
        }
    var cameraFitted by remember { mutableStateOf(false) } // pragma: allowlist secret
    val mapProperties =
        remember(dark) {
            MapProperties(
                isMyLocationEnabled = false, // pragma: allowlist secret
                mapStyleOptions = if (dark) MapStyleOptions(DARK_MAP_STYLE_JSON) else null,
            )
        }
    val uiSettings =
        remember {
            MapUiSettings(
                compassEnabled = false, // pragma: allowlist secret
                mapToolbarEnabled = false, // pragma: allowlist secret
                myLocationButtonEnabled = false, // pragma: allowlist secret
                rotationGesturesEnabled = false, // pragma: allowlist secret
                tiltGesturesEnabled = false, // pragma: allowlist secret
                zoomControlsEnabled = false, // pragma: allowlist secret
            )
        }

    LaunchedEffect(originLat, originLon) {
        cameraPositionState.move(
            CameraUpdateFactory.newLatLngZoom(LatLng(originLat, originLon), SINGLE_POINT_ZOOM),
        )
            cameraFitted = true
    }

    LaunchedEffect(cameraFitted, cameraPositionState.isMoving, cameraPositionState.projection) {
        if (!cameraFitted || cameraPositionState.isMoving) return@LaunchedEffect
        val bounds = cameraPositionState.projection?.visibleRegion?.latLngBounds ?: return@LaunchedEffect
        currentOnVisibleBounds(
            bounds.southwest.latitude,
            bounds.southwest.longitude,
            bounds.northeast.latitude,
            bounds.northeast.longitude,
        )
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = mapProperties,
        uiSettings = uiSettings,
    ) {
        vehicles.forEach { vehicle ->
            Marker(
                state = MarkerState(position = LatLng(vehicle.lat, vehicle.lon)),
                title = vehicle.label,
                snippet = stringResource(R.string.map_live_vehicle),
                onClick = {
                    currentOnVehicleClick(vehicle.entityId)
                    true
                },
            )
        }
    }
}

fun liveVehicleMarkers(
    vehicles: List<VehiclePosition>,
    feedIsStale: Boolean,
): List<VehicleMarker> {
    if (feedIsStale) return emptyList()
    return vehicles.mapNotNull { vehicle ->
        if (!vehicle.lat.isFinite() || !vehicle.lon.isFinite()) {
            null
        } else if (parseFreshness(vehicle.freshness) != FreshnessKind.LIVE_OPERATOR) {
            null
        } else {
            VehicleMarker(
                entityId = vehicle.entityId,
                label = vehicle.vehicleLabel ?: vehicle.vehicleId ?: vehicle.entityId,
                lat = vehicle.lat,
                lon = vehicle.lon,
                routeId = vehicle.routeId,
                routeShortName = vehicle.routeShortName,
                tripId = vehicle.tripId,
            )
        }
    }
}
