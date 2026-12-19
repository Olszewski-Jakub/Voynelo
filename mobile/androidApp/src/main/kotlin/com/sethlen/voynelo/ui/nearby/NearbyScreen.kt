package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.theme.Aqua // pragma: allowlist secret
import com.sethlen.voynelo.ui.theme.TealDeep // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyScreen(
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: NearbyViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val mapConfig = remember { MapStyleConfig.fromBuildConfig() }
    val (location, requestLocation) =
        rememberLocationPermissionController { pin, usingDevice ->
            viewModel.setOrigin(pin, usingDevice)
        }
    val context = LocalContext.current
    val flagStore = remember(context) { SharedPreferencesFlagStore(context) }
    var showLocationExplanation by remember {
        mutableStateOf(LocationExplanationGate.needsExplanation(flagStore))
    }

    if (showLocationExplanation) {
        AlertDialog(
            onDismissRequest = {
                LocationExplanationGate.markExplained(flagStore)
                showLocationExplanation = false // pragma: allowlist secret
            },
            title = { Text("Location is optional") },
            text = {
                Text(
                    "Voynelo can use a one-shot location to find nearby stops. " + // pragma: allowlist secret
                        "The fix is kept in memory only and is not stored as travel history. " +
                        "If you deny permission, Search and the demo origin still work.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        LocationExplanationGate.markExplained(flagStore)
                        showLocationExplanation = false // pragma: allowlist secret
                        requestLocation()
                    },
                ) {
                    Text("Use my location")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        LocationExplanationGate.markExplained(flagStore)
                        showLocationExplanation = false // pragma: allowlist secret
                    },
                ) {
                    Text("Not now")
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Nearby stops", modifier = Modifier.semantics { heading() }) },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            LocationOriginBanner(
                location = location.state,
                onRequestLocation = requestLocation,
                onUseDemo = location::useDemoOrigin,
                onOpenSearch = onOpenSearch,
            )
            when (val ui = state) {
                NearbyUiState.Loading ->
                    LoadingView(message = "Loading nearby stops…")
                is NearbyUiState.Empty ->
                    EmptyView(
                        title = "No stops nearby",
                        body = "No published stops within range of ${ui.pinLabel}.",
                    )
                is NearbyUiState.Error ->
                    ErrorView(
                        title = if (ui.offline) "Offline" else "Could not load nearby stops",
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                is NearbyUiState.Content ->
                    NearbyContent(
                        ui = ui,
                        mapConfig = mapConfig,
                        onSelectMode = viewModel::setMode,
                        onOpenStop = onOpenStop,
                        onToggleFavourite = { stop -> viewModel.toggleFavourite(stop.id, stop.name) },
                        onVisibleBounds = viewModel::onMapViewport,
                    )
            }
        }
    }
}

@Composable
private fun LocationOriginBanner(
    location: LocationUiState,
    onRequestLocation: () -> Unit,
    onUseDemo: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text =
                "Location is optional. Nearby defaults to the fixed demo pin. " +
                    "If permission is denied, Search still works.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (location.status) {
            LocationUiStatus.Denied ->
                Text(
                    text =
                        "Location permission denied. Showing the fixed demo origin; " +
                            "Search still works.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier.semantics {
                            contentDescription =
                                "Location permission denied. Showing demo origin. Search still works."
                        },
                )
            LocationUiStatus.Failed ->
                Text(
                    text =
                        "Could not get a location fix" +
                            (location.failureMessage?.let { " ($it)" } ?: "") +
                            ". Showing the fixed demo origin.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            LocationUiStatus.Located ->
                Text(
                    text = "Using a one-shot device fix for this query only.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            LocationUiStatus.Requesting ->
                Text(
                    text = "Waiting for location permission…",
                    style = MaterialTheme.typography.bodyMedium,
                )
            LocationUiStatus.NotRequested -> Unit
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = onRequestLocation,
                enabled = location.status != LocationUiStatus.Requesting,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Use my location for nearby stops"
                    },
            ) {
                Text("Use my location")
            }
            TextButton(
                onClick = onUseDemo,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Use fixed demo origin"
                    },
            ) {
                Text("Use demo origin")
            }
            if (location.status == LocationUiStatus.Denied) {
                TextButton(
                    onClick = onOpenSearch,
                    modifier =
                        Modifier.semantics {
                            contentDescription = "Open search without location"
                        },
                ) {
                    Text("Search")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NearbyContent(
    ui: NearbyUiState.Content,
    mapConfig: MapStyleConfig?,
    onSelectMode: (NearbyViewMode) -> Unit,
    onOpenStop: (String, String) -> Unit,
    onToggleFavourite: (NearbyStop) -> Unit,
    onVisibleBounds: (Double, Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.stale) {
            OfflineBanner(
                message = "Nearby schedule cache is stale — reconnect for a fresh snapshot.",
            )
        } else if (ui.fromCache) {
            OfflineBanner(
                message = "Showing last-fetched nearby cache — reconnect for a fresh schedule snapshot.",
            )
        }
        Text(
            text = ui.pinLabel,
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics {
                        contentDescription =
                            if (ui.usingDeviceOrigin) {
                                "Device origin ${ui.pinLabel}"
                            } else {
                                "Demo pin ${ui.pinLabel}"
                            }
                    },
        )
        Text(
            text = ui.pinNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text = "Radius ${ui.radiusM} m · schedule data only",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        SingleChoiceSegmentedButtonRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            NearbyViewMode.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = ui.mode == option,
                    onClick = { onSelectMode(option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = NearbyViewMode.entries.size),
                    modifier =
                        Modifier.semantics {
                            contentDescription =
                                when (option) {
                                    NearbyViewMode.LIST -> "Show nearby stops as a list"
                                    NearbyViewMode.MAP -> "Show nearby stops on a map"
                                }
                        },
                ) {
                    Text(
                        when (option) {
                            NearbyViewMode.LIST -> "List"
                            NearbyViewMode.MAP -> "Map"
                        },
                    )
                }
            }
        }

        when (ui.mode) {
            NearbyViewMode.LIST ->
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(ui.stops, key = { it.id }) { stop ->
                        NearbyStopRow(
                            stop = stop,
                            isFavourite = stop.id in ui.favouriteIds,
                            onOpen = { onOpenStop(stop.id, stop.name) },
                            onToggleFavourite = { onToggleFavourite(stop) },
                        )
                    }
                }
            NearbyViewMode.MAP ->
                when {
                    mapConfig == null ->
                        EmptyView(
                            title = "Map unavailable",
                            body =
                                "Map attribution is not configured for this build. " +
                                    "All ${ui.stops.size} stops remain available in List view.",
                        )
                    !mapConfig.mapsApiKeyPresent ->
                        EmptyView(
                            title = "Google Maps key required",
                            body =
                                "Set mapsApiKey in mobile/local.properties (MAPS_API_KEY) or pass -PmapsApiKey. " +
                                    "for a local Google Maps SDK key. List view still shows all " +
                                    "${ui.stops.size} stops without a key.",
                        )
                    else ->
                        NearbyMapPanel(
                            ui = ui,
                            mapConfig = mapConfig,
                            onOpenStop = onOpenStop,
                            onToggleFavourite = onToggleFavourite,
                            onVisibleBounds = onVisibleBounds,
                            modifier = Modifier.fillMaxSize(),
                        )
                }
        }
    }
}

@Composable
private fun NearbyMapPanel(
    ui: NearbyUiState.Content,
    mapConfig: MapStyleConfig,
    onOpenStop: (String, String) -> Unit,
    onToggleFavourite: (NearbyStop) -> Unit,
    onVisibleBounds: (Double, Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = remember(dark) { nearbyMapColors(dark) }
    val stopMarkers = ui.stopMarkers
    val vehicleMarkers = (ui.vehicles as? NearbyVehiclesState.Shown)?.markers.orEmpty()
    val routeIds =
        vehicleMarkers.mapNotNull { it.routeId?.trim()?.takeIf(String::isNotEmpty) }.distinct()
    var selectedRouteId by remember { mutableStateOf<String?>(null) }
    val visibleVehicles = filterVehicleMarkers(vehicleMarkers, selectedRouteId)
    val unmappedCount = ui.stops.size - stopMarkers.size
    var selectedStopId by remember { mutableStateOf<String?>(null) }
    var mapLoadFailed by remember { mutableStateOf(false) } // pragma: allowlist secret
    val selectedStop = ui.stops.firstOrNull { it.id == selectedStopId }

    Column(modifier = modifier) {
        VehicleStatusLine(ui.vehicles, visibleCount = visibleVehicles.size)
        if (routeIds.isNotEmpty()) {
            NearbyRouteFilterRow(
                routeIds = routeIds,
                selectedRouteId = selectedRouteId,
                onSelect = { selectedRouteId = it },
            )
        }
        if (unmappedCount > 0) {
            Text(
                text = "$unmappedCount stops have no published coordinates and appear only in List view.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
        ) {
            NearbyMap(
                pinLat = ui.pinLat,
                pinLon = ui.pinLon,
                stops = stopMarkers,
                vehicles = visibleVehicles,
                colors = colors,
                onStopClick = { id -> selectedStopId = id },
                onMapLoadFailed = { mapLoadFailed = true },
                onVisibleBounds = onVisibleBounds,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .semantics {
                            contentDescription =
                                "Map of ${stopMarkers.size} published stops around ${ui.pinLabel}, " +
                                    "${visibleVehicles.size} vehicle markers from reported GPS. " +
                                    "Tap a stop marker for details; List view offers the same stops."
                        },
            )
            MapLegend(
                colors = colors,
                showVehicles = visibleVehicles.isNotEmpty(),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
            if (mapLoadFailed) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                ) {
                    Text(
                        text =
                            "Google Maps could not load — offline, key invalid, or Play Services unavailable. " +
                                "Stops remain available in List view.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            if (selectedStop != null) {
                SelectedStopCard(
                    stop = selectedStop,
                    isFavourite = selectedStop.id in ui.favouriteIds,
                    onOpen = { onOpenStop(selectedStop.id, selectedStop.name) },
                    onToggleFavourite = { onToggleFavourite(selectedStop) },
                    onDismiss = { selectedStopId = null },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                )
            }
        }
        Text(
            text = mapConfig.attribution,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Map attribution: ${mapConfig.attribution}" },
        )
    }
}

@Composable
private fun NearbyRouteFilterRow(
    routeIds: List<String>,
    selectedRouteId: String?,
    onSelect: (String?) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedRouteId == null,
            onClick = { onSelect(null) },
            label = { Text("All routes") },
        )
        routeIds.forEach { routeId ->
            val label = routeId.substringAfterLast('/').substringAfterLast(':').ifBlank { routeId }
            FilterChip(
                selected = selectedRouteId == routeId,
                onClick = { onSelect(if (selectedRouteId == routeId) null else routeId) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun VehicleStatusLine(
    vehicles: NearbyVehiclesState,
    visibleCount: Int,
) {
    val text =
        when (vehicles) {
            NearbyVehiclesState.NotRequested, NearbyVehiclesState.Loading -> "Checking vehicle feed…"
            is NearbyVehiclesState.Shown ->
                "$visibleCount vehicle markers · Live (operator) GPS · ${vehicles.feedLabel} · " +
                    "source ${vehicles.sourceTimestamp ?: "time not reported"}"
            is NearbyVehiclesState.Withheld -> vehicles.reason
            is NearbyVehiclesState.Unavailable ->
                if (vehicles.offline) {
                    "Offline — vehicle positions unavailable; no vehicle markers shown."
                } else {
                    "Vehicle positions unavailable; no vehicle markers shown."
                }
        }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .semantics { contentDescription = text },
    )
}

@Composable
private fun MapLegend(
    colors: NearbyMapColors,
    showVehicles: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = MaterialTheme.shapes.small,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LegendRow(colors.pinFill, colors.pinHalo, "Demo pin (not your location)")
            LegendRow(colors.stopFill, colors.stopStroke, "Published stop (schedule)")
            if (showVehicles) {
                LegendRow(colors.vehicleFill, colors.vehicleStroke, "Vehicle · reported GPS")
            }
        }
    }
}

@Composable
private fun LegendRow(
    fill: Color,
    stroke: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier =
                Modifier
                    .size(12.dp)
                    .background(fill, CircleShape)
                    .border(2.dp, stroke, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SelectedStopCard(
    stop: NearbyStop,
    isFavourite: Boolean,
    onOpen: () -> Unit,
    onToggleFavourite: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stop.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${stop.distanceM.toInt()} m · ${stop.providerId}/${stop.feedId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                nearbyNextDepartureLabel(stop),
                style = MaterialTheme.typography.bodyMedium,
                modifier =
                    Modifier.semantics {
                        contentDescription = nearbyNextDepartureLabel(stop)
                    },
            )
            nearbyPlatformLabel(stop)?.let { platform ->
                Text(
                    platform,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier.semantics { contentDescription = "Open departures for ${stop.name}" },
                ) {
                    Text("Departures")
                }
                IconButton(
                    onClick = onToggleFavourite,
                    modifier =
                        Modifier.semantics {
                            contentDescription =
                                if (isFavourite) {
                                    "Remove ${stop.name} from favourites"
                                } else {
                                    "Add ${stop.name} to favourites"
                                }
                        },
                ) {
                    Icon(
                imageVector = if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isFavourite) "Favourited" else "Add favourite",
                tint = MaterialTheme.colorScheme.primary,
            )
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = "Close stop details" },
                ) {
                    Text("Close")
                }
            }
        }
    }
}

private fun nearbyMapColors(dark: Boolean): NearbyMapColors =
    if (dark) {
        NearbyMapColors(
            stopFill = Color(0xFF0A2E2B),
            stopStroke = Aqua,
            vehicleFill = Aqua,
            vehicleStroke = Color.White,
            pinFill = Color.White,
            pinHalo = Aqua,
            attributionTint = Aqua,
        )
    } else {
        NearbyMapColors(
            stopFill = Color.White,
            stopStroke = TealDeep,
            vehicleFill = Aqua,
            vehicleStroke = TealDeep,
            pinFill = TealDeep,
            pinHalo = TealDeep,
            attributionTint = TealDeep,
        )
    }

@Composable
private fun NearbyStopRow(
    stop: NearbyStop,
    isFavourite: Boolean,
    onOpen: () -> Unit,
    onToggleFavourite: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "open departures", onClick = onOpen)
                .padding(vertical = 8.dp)
                .semantics {
                    contentDescription =
                        listOfNotNull(
                            stop.name,
                            "${stop.distanceM.toInt()} metres away",
                            nearbyPlatformLabel(stop),
                            nearbyNextDepartureLabel(stop),
                        ).joinToString(", ")
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stop.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${stop.distanceM.toInt()} m · ${stop.providerId}/${stop.feedId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                nearbyNextDepartureLabel(stop),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            nearbyPlatformLabel(stop)?.let { platform ->
                Text(
                    platform,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(
            onClick = onToggleFavourite,
            modifier =
                Modifier.semantics {
                    contentDescription =
                        if (isFavourite) {
                            "Remove ${stop.name} from favourites"
                        } else {
                            "Add ${stop.name} to favourites"
                        }
                },
        ) {
            Icon(
                imageVector = if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isFavourite) "Favourited" else "Add favourite",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
