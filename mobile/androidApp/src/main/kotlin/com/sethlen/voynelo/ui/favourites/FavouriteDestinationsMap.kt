package com.sethlen.voynelo.ui.favourites // pragma: allowlist secret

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
import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret

/** A saved destination drawn only when its stored coordinates are finite and in range. */
data class FavouriteDestinationMarker(
    val id: String,
    val stopId: String?,
    val name: String,
    val lat: Double,
    val lon: Double,
)

/**
 * Builds destination markers only from stored destination coordinates.
 * Missing or invalid coordinates stay off the map. The map never invents a location.
 */
fun favouriteDestinationMarkers(destinations: List<FavouriteDestination>): List<FavouriteDestinationMarker> =
    destinations.mapNotNull { destination ->
        val coordinate = publishedStopCoordinate(destination.lat, destination.lon) ?: return@mapNotNull null
        val id = destination.destinationId.trim()
        if (id.isEmpty()) return@mapNotNull null
        FavouriteDestinationMarker(
            id = "dest:$id",
            stopId = destination.stopId?.trim()?.takeIf { it.isNotEmpty() },
            name = destination.name,
            lat = coordinate.first,
            lon = coordinate.second,
        )
    }

/**
 * Builds map markers for favourite stops from published stop coordinates and for
 * destinations from the coordinates saved with the destination.
 * A stop whose detail has not loaded, or whose published coordinates are missing
 * or invalid, stays off the map. The map never invents a location.
 */
fun favouriteMapMarkers(
    stops: List<FavouriteStop>,
    destinations: List<FavouriteDestination>,
    stopCoordinates: Map<String, Pair<Double, Double>>,
): List<FavouriteDestinationMarker> {
    val stopMarkers =
        stops.mapNotNull { stop ->
            val stopId = stop.stopId.trim()
            if (stopId.isEmpty()) return@mapNotNull null
            val stored = stopCoordinates[stopId] ?: return@mapNotNull null
            val coordinate = publishedStopCoordinate(stored.first, stored.second) ?: return@mapNotNull null
            FavouriteDestinationMarker(
                id = "stop:$stopId",
                stopId = stopId,
                name = stop.name,
                lat = coordinate.first,
                lon = coordinate.second,
            )
        }
    return stopMarkers + favouriteDestinationMarkers(destinations)
}

@Composable
fun FavouriteDestinationsMap(
    markers: List<FavouriteDestinationMarker>,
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
