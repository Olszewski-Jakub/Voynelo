package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.sethlen.voynelo.shared.domain.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.publishedMapStroke // pragma: allowlist secret

/**
 * Draws only OTP-published leg geometry. Missing geometry is omitted; the map
 * never invents a straight line between the leg endpoints.
 */
@Composable
fun JourneyItineraryMap(
    itinerary: JourneyItinerary,
    modifier: Modifier = Modifier,
) {
    val legs =
        itinerary.legs.mapNotNull { leg ->
            val points =
                leg.geometry.mapNotNull { point ->
                    if (point.lat.isFinite() && point.lon.isFinite() &&
                        point.lat in -90.0..90.0 && point.lon in -180.0..180.0
                    ) {
                        LatLng(point.lat, point.lon)
                    } else {
                        null
                    }
                }
            if (points.size >= 2) {
                points to if (leg.mode.equals("WALK", ignoreCase = true)) Color(0xFF5F6368) else publishedMapStroke(leg.color)
            } else {
                null
            }
        }
    val allPoints = legs.flatMap { it.first }
    val cameraPositionState =
        rememberCameraPositionState {
            val first = allPoints.firstOrNull() ?: LatLng(0.0, 0.0)
            position = CameraPosition.fromLatLngZoom(first, 14f)
        }
    var mapLoaded by remember { mutableStateOf(false) } // pragma: allowlist secret
    LaunchedEffect(allPoints, mapLoaded) {
        if (!mapLoaded || allPoints.size < 2) return@LaunchedEffect
        val bounds = LatLngBounds.builder()
        allPoints.forEach { bounds.include(it) }
        try {
            cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds.build(), 48))
        } catch (_: Exception) {
            cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(allPoints.first(), 14f))
        }
    }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings =
            MapUiSettings(
                compassEnabled = true,
                mapToolbarEnabled = false, // pragma: allowlist secret
                myLocationButtonEnabled = false, // pragma: allowlist secret
                zoomControlsEnabled = false, // pragma: allowlist secret
            ),
        onMapLoaded = { mapLoaded = true },
    ) {
        legs.forEach { (points, color) ->
            Polyline(points = points, color = color, width = 8f)
        }
    }
}
