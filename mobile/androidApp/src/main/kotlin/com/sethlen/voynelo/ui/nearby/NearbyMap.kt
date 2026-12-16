package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import android.graphics.PointF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

data class NearbyMapColors(
    val stopFill: Color,
    val stopStroke: Color,
    val vehicleFill: Color,
    val vehicleStroke: Color,
    val pinFill: Color,
    val pinHalo: Color,
    val attributionTint: Color,
)

private const val PIN_SOURCE = "nearby-pin"
private const val STOP_SOURCE = "nearby-stops"
private const val VEHICLE_SOURCE = "nearby-vehicles"
private const val PIN_HALO_LAYER = "nearby-pin-halo"
private const val PIN_LAYER = "nearby-pin-dot"
private const val STOP_LAYER = "nearby-stops-circle"
private const val VEHICLE_LAYER = "nearby-vehicles-circle"
private const val PROP_ID = "id"
private const val CAMERA_PADDING_PX = 96
private const val SINGLE_POINT_ZOOM = 15.0

/**
 * MapLibre Native map hosted in Compose. Draws the demo pin, published stop coordinates
 * and only the vehicle markers the caller passes in — it never derives positions itself.
 */
@Composable
fun NearbyMap(
    styleUrl: String,
    pinLat: Double,
    pinLon: Double,
    stops: List<StopMarker>,
    vehicles: List<VehicleMarker>,
    colors: NearbyMapColors,
    onStopClick: (String) -> Unit,
    onMapLoadFailed: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnStopClick by rememberUpdatedState(onStopClick)
    val currentOnFailure by rememberUpdatedState(onMapLoadFailed)

    val mapView =
        remember {
            MapLibre.getInstance(context)
            MapView(context).apply {
                onCreate(null)
                addOnDidFailLoadingMapListener { message -> currentOnFailure(message) }
            }
        }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var cameraFitted by remember { mutableStateOf(false) } // pragma: allowlist secret

    DisposableEffect(lifecycle, mapView) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { readyMap ->
            readyMap.uiSettings.apply {
                isAttributionEnabled = true
                isLogoEnabled = true
                isRotateGesturesEnabled = false // pragma: allowlist secret
                isTiltGesturesEnabled = false // pragma: allowlist secret
            }
            readyMap.addOnMapClickListener { latLng ->
                val screen: PointF = readyMap.projection.toScreenLocation(latLng)
                val hit =
                    readyMap
                        .queryRenderedFeatures(screen, STOP_LAYER)
                        .firstOrNull()
                        ?.getStringProperty(PROP_ID)
                if (hit != null) {
                    currentOnStopClick(hit)
                    true
                } else {
                    false // pragma: allowlist secret
                }
            }
            map = readyMap
        }
    }

    LaunchedEffect(map, styleUrl, colors) {
        val readyMap = map ?: return@LaunchedEffect
        style = null
        readyMap.uiSettings.setAttributionTintColor(colors.attributionTint.toArgb())
        readyMap.setStyle(Style.Builder().fromUri(styleUrl)) { loaded ->
            addOverlayLayers(loaded, colors)
            style = loaded
        }
    }

    LaunchedEffect(style, pinLat, pinLon, stops, vehicles) {
        val loaded = style ?: return@LaunchedEffect
        loaded.getSourceAs<GeoJsonSource>(PIN_SOURCE)?.setGeoJson(Point.fromLngLat(pinLon, pinLat))
        loaded.getSourceAs<GeoJsonSource>(STOP_SOURCE)?.setGeoJson(
            FeatureCollection.fromFeatures(stops.map { featureWithId(it.lon, it.lat, it.id) }),
        )
        loaded.getSourceAs<GeoJsonSource>(VEHICLE_SOURCE)?.setGeoJson(
            FeatureCollection.fromFeatures(vehicles.map { featureWithId(it.lon, it.lat, it.entityId) }),
        )
    }

    LaunchedEffect(map, pinLat, pinLon, stops) {
        val readyMap = map ?: return@LaunchedEffect
        if (cameraFitted) return@LaunchedEffect
        val bounds = mapBounds(listOf(pinLat to pinLon) + stops.map { it.lat to it.lon }) ?: return@LaunchedEffect
        val update =
            if (bounds.isSinglePoint) {
                CameraUpdateFactory.newLatLngZoom(LatLng(bounds.north, bounds.east), SINGLE_POINT_ZOOM)
            } else {
                CameraUpdateFactory.newLatLngBounds(
                    LatLngBounds.from(bounds.north, bounds.east, bounds.south, bounds.west),
                    CAMERA_PADDING_PX,
                )
            }
        mapView.post {
            readyMap.moveCamera(update)
            cameraFitted = true
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun featureWithId(
    lon: Double,
    lat: Double,
    id: String,
): Feature {
    return Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply { addStringProperty(PROP_ID, id) }
}

private fun addOverlayLayers(
    style: Style,
    colors: NearbyMapColors,
) {
    style.addSource(GeoJsonSource(PIN_SOURCE))
    style.addSource(GeoJsonSource(STOP_SOURCE))
    style.addSource(GeoJsonSource(VEHICLE_SOURCE))
    style.addLayer(
        CircleLayer(PIN_HALO_LAYER, PIN_SOURCE).withProperties(
            circleRadius(16f),
            circleColor(colors.pinHalo.toArgb()),
            circleOpacity(0.25f),
        ),
    )
    style.addLayer(
        CircleLayer(PIN_LAYER, PIN_SOURCE).withProperties(
            circleRadius(6f),
            circleColor(colors.pinFill.toArgb()),
            circleStrokeColor(colors.pinHalo.toArgb()),
            circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        CircleLayer(STOP_LAYER, STOP_SOURCE).withProperties(
            circleRadius(7f),
            circleColor(colors.stopFill.toArgb()),
            circleStrokeColor(colors.stopStroke.toArgb()),
            circleStrokeWidth(3f),
        ),
    )
    style.addLayer(
        CircleLayer(VEHICLE_LAYER, VEHICLE_SOURCE).withProperties(
            circleRadius(9f),
            circleColor(colors.vehicleFill.toArgb()),
            circleStrokeColor(colors.vehicleStroke.toArgb()),
            circleStrokeWidth(2f),
        ),
    )
}
