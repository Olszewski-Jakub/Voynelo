package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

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
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

data class NearbyMapColors(
    val stopFill: Color,
    val stopStroke: Color,
    val vehicleFill: Color,
    val vehicleStroke: Color,
    val pinFill: Color,
    val pinHalo: Color,
    val attributionTint: Color,
)

private const val CAMERA_PADDING_PX = 96
private const val SINGLE_POINT_ZOOM = 15f

/**
 * Google Maps (maps-compose) Nearby surface. Draws the demo/device pin, published
 * stop coordinates, and only the vehicle markers the caller passes — never invents GPS.
 */
@Composable
fun NearbyMap(
    pinLat: Double,
    pinLon: Double,
    stops: List<StopMarker>,
    vehicles: List<VehicleMarker>,
    colors: NearbyMapColors,
    onStopClick: (String) -> Unit,
    onVehicleClick: (String) -> Unit = {},
    onMapLoadFailed: (String) -> Unit,
    onVisibleBounds: ((minLat: Double, minLon: Double, maxLat: Double, maxLon: Double) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val currentOnStopClick by rememberUpdatedState(onStopClick)
    val currentOnVehicleClick by rememberUpdatedState(onVehicleClick)
    val currentOnFailure by rememberUpdatedState(onMapLoadFailed)
    val currentOnVisibleBounds by rememberUpdatedState(onVisibleBounds)
    val dark = isSystemInDarkTheme()
    val cameraPositionState =
        rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(LatLng(pinLat, pinLon), SINGLE_POINT_ZOOM)
        }
    var cameraFitted by remember { mutableStateOf(false) } // pragma: allowlist secret
    val mapProperties =
        remember(dark) {
            MapProperties(
                isMyLocationEnabled = false, // pragma: allowlist secret
                mapStyleOptions = if (dark) MapStyleOptions(DARK_MAP_STYLE_JSON) else null, // pragma: allowlist secret
            )
        }
    val cameraFailedFallback = stringResource(R.string.map_camera_failed)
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

    LaunchedEffect(pinLat, pinLon, stops) {
        if (cameraFitted) return@LaunchedEffect
        val bounds = mapBounds(listOf(pinLat to pinLon) + stops.map { it.lat to it.lon }) ?: return@LaunchedEffect
        try {
            if (bounds.isSinglePoint) {
                cameraPositionState.move(
                    CameraUpdateFactory.newLatLngZoom(LatLng(bounds.north, bounds.east), SINGLE_POINT_ZOOM),
                )
            } else {
                val latLngBounds =
                    LatLngBounds.builder()
                        .include(LatLng(bounds.north, bounds.west))
                        .include(LatLng(bounds.north, bounds.east))
                        .include(LatLng(bounds.south, bounds.west))
                        .include(LatLng(bounds.south, bounds.east))
                        .build()
                cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(latLngBounds, CAMERA_PADDING_PX))
            }
            cameraFitted = true
        } catch (e: Exception) {
            currentOnFailure(e.message ?: cameraFailedFallback)
        }
    }

    LaunchedEffect(cameraFitted, cameraPositionState.isMoving, cameraPositionState.projection) {
        if (!cameraFitted || cameraPositionState.isMoving) return@LaunchedEffect
        val bounds = cameraPositionState.projection?.visibleRegion?.latLngBounds ?: return@LaunchedEffect
        currentOnVisibleBounds?.invoke(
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
        onMapLoaded = { /* ready */ },
    ) {
        Marker(
            state = MarkerState(position = LatLng(pinLat, pinLon)),
            title = stringResource(R.string.map_origin_title),
            snippet = stringResource(R.string.map_search_origin),
        )
        stops.forEach { stop ->
            Marker(
                state = MarkerState(position = LatLng(stop.lat, stop.lon)),
                title = stop.name.ifBlank { stop.id },
                onClick = {
                    currentOnStopClick(stop.id)
                    true
                },
            )
        }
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

/** Minimal dark-mode styling so Material night theme is not washed out by the default light basemap. */
private const val DARK_MAP_STYLE_JSON =
    """[
      {"elementType":"geometry","stylers":[{"color":"#1d2c3d"}]},
      {"elementType":"labels.text.fill","stylers":[{"color":"#8ec3b9"}]},
      {"elementType":"labels.text.stroke","stylers":[{"color":"#1a3646"}]},
      {"featureType":"road","elementType":"geometry","stylers":[{"color":"#304a62"}]},
      {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0e1626"}]}
    ]"""
