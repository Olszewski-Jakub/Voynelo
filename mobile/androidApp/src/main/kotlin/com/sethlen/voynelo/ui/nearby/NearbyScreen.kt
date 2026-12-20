package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret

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
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.R // pragma: allowlist secret
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureInstantCaption // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyTimeZoneLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyRouteLongNameLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyAgencyNameLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyAgencyUrlLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyAgencyLangLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyTripShortNameLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyApproximateTimepointLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyServiceExceptionLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDayNames // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDates // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDateList // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctArrival // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedRouteFilterLabel // pragma: allowlist secret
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
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit = { _, _ -> },
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit = { _, _ -> },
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
            title = { Text(stringResource(R.string.location_optional_title)) },
            text = {
                Text(stringResource(R.string.location_optional_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        LocationExplanationGate.markExplained(flagStore)
                        showLocationExplanation = false // pragma: allowlist secret
                        requestLocation()
                    },
                ) {
                    Text(stringResource(R.string.action_use_my_location))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        LocationExplanationGate.markExplained(flagStore)
                        showLocationExplanation = false // pragma: allowlist secret
                    },
                ) {
                    Text(stringResource(R.string.action_not_now))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nearby_title), modifier = Modifier.semantics { heading() }) },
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
                    LoadingView(message = stringResource(R.string.loading_nearby))
                is NearbyUiState.Empty ->
                    EmptyView(
                        title = stringResource(R.string.no_stops_nearby),
                        body = stringResource(R.string.nearby_empty_body, localizedKnownCopy(ui.pinLabel)),
                    )
                is NearbyUiState.Error ->
                    ErrorView(
                        title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_nearby),
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                is NearbyUiState.Content ->
                    NearbyContent(
                        ui = ui,
                        mapConfig = mapConfig,
                        onSelectMode = viewModel::setMode,
                        onOpenStop = onOpenStop,
                        onOpenTrip = onOpenTrip,
                        onOpenRoute = onOpenRoute,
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
    val deniedShort = stringResource(R.string.nearby_location_denied_short)
    val useLocationA11y = stringResource(R.string.nearby_use_location_a11y)
    val useDemoA11y = stringResource(R.string.nearby_use_demo_origin)
    val openSearchA11y = stringResource(R.string.nearby_open_search)
    val failedDetail =
        location.failureMessage?.let { stringResource(R.string.nearby_failed_detail, localizedKnownCopy(it)) }
            ?: stringResource(R.string.nearby_location_failed_fallback)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.nearby_location_default),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (location.status) {
            LocationUiStatus.Denied ->
                Text(
                    text = stringResource(R.string.nearby_location_denied),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { contentDescription = deniedShort },
                )
            LocationUiStatus.Failed ->
                Text(
                    text = failedDetail,
                    style = MaterialTheme.typography.bodyMedium,
                )
            LocationUiStatus.Located ->
                Text(
                    text = stringResource(R.string.nearby_using_device_fix),
                    style = MaterialTheme.typography.bodyMedium,
                )
            LocationUiStatus.Requesting ->
                Text(
                    text = stringResource(R.string.nearby_waiting_permission),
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
                        contentDescription = useLocationA11y
                    },
            ) {
                Text(stringResource(R.string.action_use_my_location))
            }
            TextButton(
                onClick = onUseDemo,
                modifier =
                    Modifier.semantics {
                        contentDescription = useDemoA11y
                    },
            ) {
                Text(stringResource(R.string.nearby_use_demo_origin_short))
            }
            if (location.status == LocationUiStatus.Denied) {
                TextButton(
                    onClick = onOpenSearch,
                    modifier =
                        Modifier.semantics {
                            contentDescription = openSearchA11y
                        },
                ) {
                    Text(stringResource(R.string.tab_search))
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
    onOpenTrip: (String, String?) -> Unit,
    onOpenRoute: (String, String?) -> Unit,
    onToggleFavourite: (NearbyStop) -> Unit,
    onVisibleBounds: (Double, Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val originDescription =
        if (ui.usingDeviceOrigin) {
            stringResource(R.string.nearby_device_origin, localizedKnownCopy(ui.pinLabel))
        } else {
            stringResource(R.string.nearby_demo_pin, localizedKnownCopy(ui.pinLabel))
        }
    val showListA11y = stringResource(R.string.nearby_show_list)
    val showMapA11y = stringResource(R.string.nearby_show_map)
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.stale) {
            OfflineBanner(
                message = stringResource(R.string.nearby_cache_stale),
            )
        } else if (ui.fromCache) {
            OfflineBanner(
                message = stringResource(R.string.nearby_cache_shown),
            )
        }
        Text(
            text = localizedKnownCopy(ui.pinLabel),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = originDescription },
        )
        Text(
            text = localizedKnownCopy(ui.pinNote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text = stringResource(R.string.nearby_radius, ui.radiusM),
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
                                    NearbyViewMode.LIST -> showListA11y
                                    NearbyViewMode.MAP -> showMapA11y
                                }
                        },
                ) {
                    Text(
                        when (option) {
                            NearbyViewMode.LIST -> stringResource(R.string.action_list)
                            NearbyViewMode.MAP -> stringResource(R.string.action_map)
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
                            onOpenTrip = onOpenTrip,
                            onOpenRoute = onOpenRoute,
                        )
                    }
                }
            NearbyViewMode.MAP ->
                when {
                    mapConfig == null ->
                        EmptyView(
                            title = stringResource(R.string.map_unavailable),
                            body =
stringResource(R.string.nearby_map_unavailable_body, ui.stops.size),
                        )
                    !mapConfig.mapsApiKeyPresent ->
                        EmptyView(
                            title = stringResource(R.string.google_maps_key_required),
                            body =
stringResource(R.string.nearby_maps_key_body, ui.stops.size),
                        )
                    else ->
                        NearbyMapPanel(
                            ui = ui,
                            mapConfig = mapConfig,
                            onOpenStop = onOpenStop,
                            onOpenTrip = onOpenTrip,
                            onOpenRoute = onOpenRoute,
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
    onOpenTrip: (String, String?) -> Unit,
    onOpenRoute: (String, String?) -> Unit,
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
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }
    var mapLoadFailed by remember { mutableStateOf(false) } // pragma: allowlist secret
    val selectedStop = ui.stops.firstOrNull { it.id == selectedStopId }
    val selectedVehicle = visibleVehicles.firstOrNull { it.entityId == selectedVehicleId }
    val mapA11y = stringResource(R.string.nearby_map_a11y, stopMarkers.size, localizedKnownCopy(ui.pinLabel), visibleVehicles.size)
    val mapAttributionDescription = stringResource(R.string.map_attribution, mapConfig.attribution)

    Column(modifier = modifier) {
        VehicleStatusLine(ui.vehicles, visibleCount = visibleVehicles.size)
        if (routeIds.isNotEmpty()) {
            NearbyRouteFilterRow(
                routeIds = routeIds,
                routeLabels = routeIds.associateWith { routeId ->
                    publishedRouteFilterLabel(
                        routeId,
                        vehicleMarkers.filter { it.routeId == routeId }.map { it.routeShortName },
                    )
                },
                selectedRouteId = selectedRouteId,
                onSelect = { selectedRouteId = it },
            )
        }
        if (unmappedCount > 0) {
            Text(
                text = stringResource(R.string.nearby_unmapped, unmappedCount),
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
                onStopClick = { id ->
                    selectedStopId = id
                    selectedVehicleId = null
                },
                onVehicleClick = { id ->
                    selectedVehicleId = id
                    selectedStopId = null
                },
                onMapLoadFailed = { mapLoadFailed = true },
                onVisibleBounds = onVisibleBounds,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .semantics {
                            contentDescription = mapA11y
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
stringResource(R.string.nearby_map_load_failed),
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
                    onOpenTrip = onOpenTrip,
                    onOpenRoute = onOpenRoute,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                )
            } else if (selectedVehicle != null) {
                SelectedVehicleCard(
                    vehicle = selectedVehicle,
                    onOpenTrip = onOpenTrip,
                    onOpenRoute = onOpenRoute,
                    onDismiss = { selectedVehicleId = null },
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
                    .semantics { contentDescription = mapAttributionDescription },
        )
    }
}

@Composable
private fun NearbyRouteFilterRow(
    routeIds: List<String>,
    routeLabels: Map<String, String>,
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
            label = { Text(stringResource(R.string.all_routes)) },
        )
        routeIds.forEach { routeId ->
            val label = routeLabels[routeId] ?: routeId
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
            NearbyVehiclesState.NotRequested, NearbyVehiclesState.Loading -> stringResource(R.string.nearby_checking_vehicles)
            is NearbyVehiclesState.Shown ->
stringResource(
                    R.string.nearby_vehicle_markers_full,
                    visibleCount,
                    localizedKnownCopy(vehicles.feedLabel),
                    vehicles.sourceTimestamp ?: stringResource(R.string.time_not_reported),
                )
            is NearbyVehiclesState.Withheld -> localizedKnownCopy(vehicles.reason)
            is NearbyVehiclesState.Unavailable ->
                if (vehicles.offline) {
                    stringResource(R.string.nearby_vehicles_offline)
                } else {
                    stringResource(R.string.nearby_vehicles_unavailable)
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
            LegendRow(colors.pinFill, colors.pinHalo, stringResource(R.string.nearby_demo_pin_legend))
            LegendRow(colors.stopFill, colors.stopStroke, stringResource(R.string.nearby_stop_legend))
            if (showVehicles) {
                LegendRow(colors.vehicleFill, colors.vehicleStroke, stringResource(R.string.nearby_vehicle_legend))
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
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        val openDeparturesDescription = stringResource(R.string.nearby_open_departures, stop.name)
        val favouriteDescription =
            if (isFavourite) {
                stringResource(R.string.remove_named_favourite, stop.name)
            } else {
                stringResource(R.string.add_named_favourite, stop.name)
            }
        val closeDetailsDescription = stringResource(R.string.nearby_close_details)
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stop.name, style = MaterialTheme.typography.titleMedium)
            publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let { translated ->
                Text(
                    stringResource(R.string.translated_stop_name, translated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedStopCodeLabel(stop.stopCode, scheduleCopy())?.let { code ->
                Text(
                    code,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stop.id,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            stop.externalId.trim().takeIf { it.isNotEmpty() }?.let { externalId ->
                Text(
                    stringResource(R.string.label_external_id_value, externalId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let { snapshotId ->
                Text(
                    stringResource(R.string.label_snapshot_value, snapshotId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.nearby_stop_meta, stop.distanceM.toInt(), "${stop.providerId}/${stop.feedId}"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            stop.nextDeparture?.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
                RouteBadge(
                    label = shortName,
                    color = stop.nextDeparture?.color,
                    textColor = stop.nextDeparture?.textColor,
                )
            }
            nearbyRouteLongNameLabel(stop)?.let { longName ->
                Text(
                    longName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyAgencyNameLabel(stop)?.let { agencyName ->
                Text(
                    agencyName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyAgencyUrlLabel(stop)?.let { agencyUrl ->
                Text(
                    stringResource(R.string.agency_url_value, agencyUrl),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyAgencyLangLabel(stop)?.let { agencyLang ->
                Text(
                    stringResource(R.string.agency_lang_value, agencyLang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyTripShortNameLabel(stop)?.let { tripName ->
                Text(
                    tripName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.nextDeparture?.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
                Text(
                    stringResource(R.string.trip_named, tripId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.nextDeparture?.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
                Text(
                    routeId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyBlockIdLabel(stop)?.let { block ->
                Text(
                    publishedBlockIdLabel(block, scheduleCopy()) ?: block,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyApproximateTimepointLabel(stop, scheduleCopy())?.let { timepoint ->
                Text(
                    timepoint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyWheelchairLabel(stop, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyBikesLabel(stop, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyServiceExceptionLabel(stop, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDayNames(stop.nextDeparture?.serviceDays)?.let { names ->
                Text(
                    stringResource(R.string.service_days, names),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDates(stop.nextDeparture?.serviceStartDate, stop.nextDeparture?.serviceEndDate)?.let { dates ->
                Text(
                    stringResource(R.string.service_dates, dates.first, dates.second),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDateList(stop.nextDeparture?.addedServiceDates)?.let { dates ->
                Text(
                    stringResource(R.string.service_added_dates, dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDateList(stop.nextDeparture?.removedServiceDates)?.let { dates ->
                Text(
                    stringResource(R.string.service_removed_dates, dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (stop.nextDeparture?.serviceExceptionsTruncated == true) { // pragma: allowlist secret
                Text(
                    stringResource(R.string.service_exceptions_truncated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedPickupLabel(stop.nextDeparture?.pickupType, scheduleCopy())?.let { pickup ->
                Text(
                    pickup,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.nextDeparture?.directionId?.let { directionId ->
                Text(
                    stringResource(R.string.route_direction, directionId.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedStopHeadsignLabel(stop.nextDeparture?.stopHeadsign, scheduleCopy())?.let { stopHeadsign ->
                Text(
                    stopHeadsign,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDropOffLabel(stop.nextDeparture?.dropOffType, scheduleCopy())?.let { dropOff ->
                Text(
                    dropOff,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDistinctArrival(stop.nextDeparture?.arrivalTime, stop.nextDeparture?.departureTime)?.let { arrival ->
                Text(
                    stringResource(R.string.arrival_differs, arrival),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val nextDepartureLabel = nearbyNextDepartureLabel(stop, scheduleCopy(), System.currentTimeMillis())
            Text(
                nextDepartureLabel,
                style = MaterialTheme.typography.bodyMedium,
                modifier =
                    Modifier.semantics {
                        contentDescription = nextDepartureLabel
                    },
            )
            stop.nextDeparture?.let { next ->
                departureInstantCaption(next.plannedDepartureAt, next.estimatedDepartureAt, scheduleCopy())?.let { caption ->
                    Text(
                        caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            stop.nextDeparture?.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                Text(
                    stringResource(
                        R.string.source_received,
                        source,
                        stop.nextDeparture?.receivedAt?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.freshness_unknown).lowercase(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedProvenanceLabel(stop.nextDeparture?.provenance, scheduleCopy())?.let { provenance ->
                Text(
                    provenance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyTimeZoneLabel(stop)?.let { zone ->
                Text(
                    stringResource(R.string.timezone_value, zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyPlatformLabel(stop, scheduleCopy())?.let { platform ->
                Text(
                    platform,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NearbyNextDepartureActions(stop, onOpenTrip, onOpenRoute)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier.semantics { contentDescription = openDeparturesDescription },
                ) {
                    Text(stringResource(R.string.departures_title))
                }
                IconButton(
                    onClick = onToggleFavourite,
                    modifier =
                        Modifier.semantics {
                            contentDescription = favouriteDescription
                        },
                ) {
                    Icon(
                imageVector = if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isFavourite) stringResource(R.string.favourited) else stringResource(R.string.add_favourite),
                tint = MaterialTheme.colorScheme.primary,
            )
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.semantics { contentDescription = closeDetailsDescription },
                ) {
                    Text(stringResource(R.string.action_close))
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
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
) {
    val metresAway = stringResource(R.string.nearby_metres_away, stop.distanceM.toInt())
    val rowFavouriteDescription =
        if (isFavourite) {
            stringResource(R.string.remove_named_favourite, stop.name)
        } else {
            stringResource(R.string.add_named_favourite, stop.name)
        }
    val nearbyTimeZone = nearbyTimeZoneLabel(stop)
    val rowDescription =
        listOfNotNull(
            stop.name,
            publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let {
                stringResource(R.string.translated_stop_name, it)
            },
            publishedStopCodeLabel(stop.stopCode, scheduleCopy()),
            stop.id,
            stop.externalId.trim().takeIf { it.isNotEmpty() }?.let {
                stringResource(R.string.label_external_id_value, it)
            },
            stop.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                stringResource(R.string.label_snapshot_value, it)
            },
            metresAway,
            stringResource(R.string.nearby_stop_meta, stop.distanceM.toInt(), "${stop.providerId}/${stop.feedId}"),
            nearbyTimeZone?.let { stringResource(R.string.timezone_value, it) },
            nearbyPlatformLabel(stop, scheduleCopy()),
            nearbyRouteLongNameLabel(stop),
            nearbyAgencyNameLabel(stop),
            nearbyAgencyUrlLabel(stop)?.let { stringResource(R.string.agency_url_value, it) },
            nearbyAgencyLangLabel(stop)?.let { stringResource(R.string.agency_lang_value, it) },
            nearbyTripShortNameLabel(stop),
            stop.nextDeparture?.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.trip_named, it) },
            stop.nextDeparture?.routeId?.trim()?.takeIf { it.isNotEmpty() },
            nearbyBlockIdLabel(stop)?.let { publishedBlockIdLabel(it, scheduleCopy()) },
            nearbyApproximateTimepointLabel(stop, scheduleCopy()),
            nearbyWheelchairLabel(stop, scheduleCopy()),
            nearbyBikesLabel(stop, scheduleCopy()),
            nearbyServiceExceptionLabel(stop, scheduleCopy()),
            publishedServiceDayNames(stop.nextDeparture?.serviceDays)?.let { stringResource(R.string.service_days, it) },
            publishedServiceDates(stop.nextDeparture?.serviceStartDate, stop.nextDeparture?.serviceEndDate)?.let {
                stringResource(R.string.service_dates, it.first, it.second)
            },
            publishedServiceDateList(stop.nextDeparture?.addedServiceDates)?.let {
                stringResource(R.string.service_added_dates, it)
            },
            publishedServiceDateList(stop.nextDeparture?.removedServiceDates)?.let {
                stringResource(R.string.service_removed_dates, it)
            },
            if (stop.nextDeparture?.serviceExceptionsTruncated == true) { // pragma: allowlist secret
                stringResource(R.string.service_exceptions_truncated)
            } else {
                null
            },
            publishedPickupLabel(stop.nextDeparture?.pickupType, scheduleCopy()),
            stop.nextDeparture?.directionId?.let { stringResource(R.string.route_direction, it.toString()) },
            publishedStopHeadsignLabel(stop.nextDeparture?.stopHeadsign, scheduleCopy()),
            publishedDropOffLabel(stop.nextDeparture?.dropOffType, scheduleCopy()),
            publishedDistinctArrival(stop.nextDeparture?.arrivalTime, stop.nextDeparture?.departureTime)?.let {
                stringResource(R.string.arrival_differs, it)
            },
            nearbyNextDepartureLabel(stop, scheduleCopy(), System.currentTimeMillis()),
            stop.nextDeparture?.let { next ->
                departureInstantCaption(next.plannedDepartureAt, next.estimatedDepartureAt, scheduleCopy())
            },
            stop.nextDeparture?.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                stringResource(
                    R.string.source_received,
                    source,
                    stop.nextDeparture?.receivedAt?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.freshness_unknown).lowercase(),
                )
            },
            publishedProvenanceLabel(stop.nextDeparture?.provenance, scheduleCopy()),
        ).joinToString(", ")
    Column(modifier = Modifier.fillMaxWidth()) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.open_departures), onClick = onOpen)
                .padding(vertical = 8.dp)
                .semantics { contentDescription = rowDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stop.name, style = MaterialTheme.typography.titleMedium)
            publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let { translated ->
                Text(
                    stringResource(R.string.translated_stop_name, translated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedStopCodeLabel(stop.stopCode, scheduleCopy())?.let { code ->
                Text(
                    code,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stop.id,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            stop.externalId.trim().takeIf { it.isNotEmpty() }?.let { externalId ->
                Text(
                    stringResource(R.string.label_external_id_value, externalId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let { snapshotId ->
                Text(
                    stringResource(R.string.label_snapshot_value, snapshotId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.nearby_stop_meta, stop.distanceM.toInt(), "${stop.providerId}/${stop.feedId}"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            stop.nextDeparture?.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
                RouteBadge(
                    label = shortName,
                    color = stop.nextDeparture?.color,
                    textColor = stop.nextDeparture?.textColor,
                )
            }
            nearbyRouteLongNameLabel(stop)?.let { longName ->
                Text(
                    longName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyAgencyNameLabel(stop)?.let { agencyName ->
                Text(
                    agencyName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyAgencyUrlLabel(stop)?.let { agencyUrl ->
                Text(
                    stringResource(R.string.agency_url_value, agencyUrl),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyAgencyLangLabel(stop)?.let { agencyLang ->
                Text(
                    stringResource(R.string.agency_lang_value, agencyLang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyTripShortNameLabel(stop)?.let { tripName ->
                Text(
                    tripName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.nextDeparture?.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
                Text(
                    stringResource(R.string.trip_named, tripId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.nextDeparture?.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
                Text(
                    routeId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyBlockIdLabel(stop)?.let { block ->
                Text(
                    publishedBlockIdLabel(block, scheduleCopy()) ?: block,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyApproximateTimepointLabel(stop, scheduleCopy())?.let { timepoint ->
                Text(
                    timepoint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyWheelchairLabel(stop, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyBikesLabel(stop, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyServiceExceptionLabel(stop, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDayNames(stop.nextDeparture?.serviceDays)?.let { names ->
                Text(
                    stringResource(R.string.service_days, names),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDates(stop.nextDeparture?.serviceStartDate, stop.nextDeparture?.serviceEndDate)?.let { dates ->
                Text(
                    stringResource(R.string.service_dates, dates.first, dates.second),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDateList(stop.nextDeparture?.addedServiceDates)?.let { dates ->
                Text(
                    stringResource(R.string.service_added_dates, dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDateList(stop.nextDeparture?.removedServiceDates)?.let { dates ->
                Text(
                    stringResource(R.string.service_removed_dates, dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (stop.nextDeparture?.serviceExceptionsTruncated == true) { // pragma: allowlist secret
                Text(
                    stringResource(R.string.service_exceptions_truncated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedPickupLabel(stop.nextDeparture?.pickupType, scheduleCopy())?.let { pickup ->
                Text(
                    pickup,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stop.nextDeparture?.directionId?.let { directionId ->
                Text(
                    stringResource(R.string.route_direction, directionId.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedStopHeadsignLabel(stop.nextDeparture?.stopHeadsign, scheduleCopy())?.let { stopHeadsign ->
                Text(
                    stopHeadsign,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDropOffLabel(stop.nextDeparture?.dropOffType, scheduleCopy())?.let { dropOff ->
                Text(
                    dropOff,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                nearbyNextDepartureLabel(stop, scheduleCopy(), System.currentTimeMillis()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            stop.nextDeparture?.let { next ->
                departureInstantCaption(next.plannedDepartureAt, next.estimatedDepartureAt, scheduleCopy())?.let { caption ->
                    Text(
                        caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            stop.nextDeparture?.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                Text(
                    stringResource(
                        R.string.source_received,
                        source,
                        stop.nextDeparture?.receivedAt?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.freshness_unknown).lowercase(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedProvenanceLabel(stop.nextDeparture?.provenance, scheduleCopy())?.let { provenance ->
                Text(
                    provenance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyTimeZone?.let { zone ->
                Text(
                    stringResource(R.string.timezone_value, zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            nearbyPlatformLabel(stop, scheduleCopy())?.let { platform ->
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
                    contentDescription = rowFavouriteDescription
                },
        ) {
            Icon(
                imageVector = if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isFavourite) stringResource(R.string.favourited) else stringResource(R.string.add_favourite),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
        NearbyNextDepartureActions(stop, onOpenTrip, onOpenRoute)
    }
}

@Composable
private fun SelectedVehicleCard(
    vehicle: VehicleMarker,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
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
            Text(vehicle.label, style = MaterialTheme.typography.titleMedium)
            vehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
                Text(
                    shortName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.map_live_vehicle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            vehicle.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
                TextButton(onClick = { onOpenTrip(tripId, null) }) {
                    Text(stringResource(R.string.plan_open_trip))
                }
            }
            vehicle.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
                val routeLabel = vehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId
                TextButton(onClick = { onOpenRoute(routeId, null) }) {
                    Text(stringResource(R.string.trip_open_route_named, routeLabel))
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun NearbyNextDepartureActions(
    stop: NearbyStop,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
) {
    val next = stop.nextDeparture ?: return
    val serviceDate = next.serviceDate.trim().takeIf { it.isNotEmpty() }
    val tripId = next.tripId.trim()
    val routeId = next.routeId.trim()
    if (tripId.isNotEmpty()) {
        TextButton(onClick = { onOpenTrip(tripId, serviceDate) }) {
            Text(stringResource(R.string.plan_open_trip))
        }
    }
    if (routeId.isNotEmpty()) {
        val routeLabel = next.routeShortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId
        TextButton(onClick = { onOpenRoute(routeId, serviceDate) }) {
            Text(stringResource(R.string.trip_open_route_named, routeLabel))
        }
    }
}
