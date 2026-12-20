package com.sethlen.voynelo.ui.search // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret

/** A search hit drawn only when the published coordinates are finite and in range. */
data class SearchStopMarker(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
)

/**
 * Builds search markers only from published stop coordinates.
 * Missing or invalid coordinates stay off the map. The map never invents a location.
 */
fun searchStopMarkers(stops: List<SearchStopHit>): List<SearchStopMarker> =
    stops.mapNotNull { stop ->
        val coordinate = publishedStopCoordinate(stop.lat, stop.lon) ?: return@mapNotNull null
        val id = stop.id.trim()
        if (id.isEmpty()) return@mapNotNull null
        SearchStopMarker(id, stop.name, coordinate.first, coordinate.second)
    }

@Composable
fun SearchStopsMap(
    markers: List<SearchStopMarker>,
    modifier: Modifier = Modifier,
    onStopClick: (String) -> Unit = {},
) {
    if (markers.isEmpty()) return
    val points = markers.map { LatLng(it.lat, it.lon) }
    val cameraPositionState =
        rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(points.first(), 14f)
        }
    LaunchedEffect(points) {
        if (points.size < 2) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(points.first(), 15f)
            return@LaunchedEffect
        }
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
    ) {
        markers.forEach { marker ->
            Marker(
                state = MarkerState(position = LatLng(marker.lat, marker.lon)),
                title = marker.name,
                onClick = {
                    onStopClick(marker.id)
                    true
                },
            )
        }
    }
}
