package com.sethlen.voynelo.ui.stop // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret

/**
 * Draws one marker only when the published stop coordinates are finite and in range.
 * Missing or invalid coordinates draw nothing. The map never invents a location.
 */
@Composable
fun StopLocationMap(
    name: String,
    lat: Double?,
    lon: Double?,
    modifier: Modifier = Modifier,
) {
    val coordinate = publishedStopCoordinate(lat, lon) ?: return
    val position = LatLng(coordinate.first, coordinate.second)
    val cameraPositionState =
        rememberCameraPositionState {
            this.position = CameraPosition.fromLatLngZoom(position, 15f)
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
        Marker(
            state = MarkerState(position = position),
            title = name,
        )
    }
}
