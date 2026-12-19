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
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.sethlen.voynelo.shared.domain.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.publishedMapStroke // pragma: allowlist secret

/**
 * A published planner stop marker. The open id is the canonical schedule stop
 * id. A blank canonical id stays on the marker and leaves the open action absent.
 */
data class JourneyStopMarker(
    val key: String,
    val stopId: String?,
    val name: String,
    val lat: Double,
    val lon: Double,
    val serviceDate: String?,
)

/**
 * Builds stop markers only from published schedule coordinates and canonical
 * stop ids. OTP stop ids are not used as destinations. Missing coordinates are omitted.
 */
fun journeyStopMarkers(itinerary: JourneyItinerary): List<JourneyStopMarker> {
    val markers = mutableListOf<JourneyStopMarker>()
    val seen = mutableSetOf<String>()

    fun add(stopId: String?, name: String?, fallbackName: String?, lat: Double?, lon: Double?, serviceDate: String?) {
        val coordinate = publishedStopCoordinate(lat, lon) ?: return
        val canonical = stopId?.trim()?.takeIf { it.isNotEmpty() }
        val label = name?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackName?.trim()?.takeIf { it.isNotEmpty() } ?: "Stop"
        val key = canonical ?: "$label-${coordinate.first}-${coordinate.second}"
        if (!seen.add(key)) return
        markers.add(
            JourneyStopMarker(
                key = key,
                stopId = canonical,
                name = label,
                lat = coordinate.first,
                lon = coordinate.second,
                serviceDate = serviceDate?.trim()?.takeIf { it.isNotEmpty() },
            ),
        )
    }

    itinerary.legs.forEach { leg ->
        val serviceDate =
            leg.serviceDate?.trim()?.takeIf { it.isNotEmpty() }
                ?: itineraryServiceDate(leg.startTime, leg.timeZone)
        add(leg.fromCanonicalStopId, leg.fromName, leg.fromStopId, leg.fromLat, leg.fromLon, serviceDate)
        leg.intermediateStops.orEmpty().forEach { stop ->
            add(stop.id, stop.name, null, stop.lat, stop.lon, serviceDate)
        }
        add(leg.toCanonicalStopId, leg.toName, leg.toStopId, leg.toLat, leg.toLon, serviceDate)
    }
    return markers
}

/**
 * Draws only OTP-published leg geometry. Missing geometry is omitted; the map
 * never invents a straight line between the leg endpoints.
 */
@Composable
fun JourneyItineraryMap(
    itinerary: JourneyItinerary,
    modifier: Modifier = Modifier,
    onStopClick: (String) -> Unit = {},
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
    val stopMarkers = journeyStopMarkers(itinerary)
    val allPoints = legs.flatMap { it.first } + stopMarkers.map { LatLng(it.lat, it.lon) }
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
        stopMarkers.forEach { marker ->
            Marker(
                state = MarkerState(position = LatLng(marker.lat, marker.lon)),
                title = marker.name,
                onClick = {
                    onStopClick(marker.key)
                    true
                },
            )
        }
    }
}
