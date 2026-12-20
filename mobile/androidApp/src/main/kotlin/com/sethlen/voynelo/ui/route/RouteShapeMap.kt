package com.sethlen.voynelo.ui.route // pragma: allowlist secret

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
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.sethlen.voynelo.shared.domain.RouteShapePoint // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteStopCall // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.publishedHexColor // pragma: allowlist secret

/**
 * Draws only published GTFS shape points and stop coordinates from the route payload.
 * Missing coordinates are omitted; the map never invents a path.
 */
@Composable
fun RouteShapeMap(
    shape: List<RouteShapePoint>,
    stops: List<RouteStopCall>,
    color: String? = null,
    modifier: Modifier = Modifier,
    onStopClick: (String) -> Unit = {},
) {
    val points =
        shape.mapNotNull { point ->
            if (point.lat.isFinite() && point.lon.isFinite() &&
                point.lat in -90.0..90.0 && point.lon in -180.0..180.0
            ) {
                LatLng(point.lat, point.lon)
            } else {
                null
            }
        }
    val cameraPositionState =
        rememberCameraPositionState {
            val first = points.firstOrNull() ?: LatLng(0.0, 0.0)
            position = CameraPosition.fromLatLngZoom(first, 14f)
        }
    var mapLoaded by remember { mutableStateOf(false) } // pragma: allowlist secret
    LaunchedEffect(points, mapLoaded) {
        if (!mapLoaded || points.size < 2) return@LaunchedEffect
        val bounds = LatLngBounds.builder()
        points.forEach { bounds.include(it) }
        try {
            cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds.build(), 48))
        } catch (_: Exception) {
            cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(points.first(), 14f))
        }
    }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings =
            MapUiSettings(
                compassEnabled = false, // pragma: allowlist secret
                mapToolbarEnabled = false, // pragma: allowlist secret
                myLocationButtonEnabled = false, // pragma: allowlist secret
                zoomControlsEnabled = false, // pragma: allowlist secret
            ),
        onMapLoaded = { mapLoaded = true },
    ) {
        if (points.size >= 2) {
            Polyline(points = points, color = publishedMapStroke(color), width = 8f)
        }
        stops.forEach { stop ->
            val lat = stop.lat ?: return@forEach
            val lon = stop.lon ?: return@forEach
            if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                return@forEach
            }
            Marker(
                state = MarkerState(position = LatLng(lat, lon)),
                title = stop.name,
                onClick = {
                    val stopId = stop.id.trim()
                    if (stopId.isNotEmpty()) {
                        onStopClick(stopId)
                    }
                    true
                },
            )
        }
    }
}

/** Published route colour when it parses. A missing colour stays a neutral map stroke. */
internal fun publishedMapStroke(raw: String?): Color = publishedHexColor(raw) ?: Color(0xFF5F6368)
