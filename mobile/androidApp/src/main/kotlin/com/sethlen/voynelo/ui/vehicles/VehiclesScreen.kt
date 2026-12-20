package com.sethlen.voynelo.ui.vehicles // pragma: allowlist secret

import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.DemoPins // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedVehicleStatusLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedRouteFilterLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTripShortName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.catalogLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.filterVehicleMarkers // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.filterVehiclePositions // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(
    modifier: Modifier = Modifier,
    viewModel: VehiclesViewModel = koinViewModel(),
    onOpenTrip: (tripId: String) -> Unit = {},
    onOpenRoute: (routeId: String) -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val mapConfig = remember { MapStyleConfig.fromBuildConfig() }
    val refreshDescription = stringResource(R.string.vehicles_refresh)
    var showMap by remember { mutableStateOf(false) } // pragma: allowlist secret

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.live_vehicles), modifier = Modifier.semantics { heading() }) },
                actions = {
                    TextButton(
                        onClick = { viewModel.refresh() },
                        modifier = Modifier.semantics { contentDescription = refreshDescription },
                    ) {
                        Text(stringResource(R.string.action_refresh))
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            VehiclesUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.loading_vehicles),
                    modifier = Modifier.padding(padding),
                )
            is VehiclesUiState.Empty ->
                VehiclesEmpty(
                    ui = ui,
                    mapConfig = mapConfig,
                    showMap = showMap,
                    onShowMap = { showMap = it },
                    onVisibleBounds = viewModel::onMapViewport,
                    modifier = Modifier.padding(padding),
                )
            is VehiclesUiState.Error ->
                ErrorView(
                    title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_vehicles),
                    message = "${localizedKnownCopy(ui.feedLabel)}: ${ui.error.toUserMessage()}",
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.padding(padding),
                )
            is VehiclesUiState.Content ->
                VehiclesContent(
                    ui = ui,
                    mapConfig = mapConfig,
                    showMap = showMap,
                    onShowMap = { showMap = it },
                    onVisibleBounds = viewModel::onMapViewport,
                    onOpenTrip = onOpenTrip,
                    onOpenRoute = onOpenRoute,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun VehiclesEmpty(
    ui: VehiclesUiState.Empty,
    mapConfig: MapStyleConfig?,
    showMap: Boolean,
    onShowMap: (Boolean) -> Unit,
    onVisibleBounds: (Double, Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        VehiclesModeRow(showMap = showMap, onShowMap = onShowMap)
        if (showMap) {
            VehiclesMapPanel(
                mapConfig = mapConfig,
                vehicles = emptyList(),
                feedIsStale = ui.freshness == FreshnessKind.STALE,
                selectedRouteId = null,
                onVisibleBounds = onVisibleBounds,
                modifier = Modifier.weight(1f),
            )
        }
        val localizedNotes = ui.notes.map { localizedKnownCopy(it) }
        val emptyBody =
            buildString {
                append(localizedKnownCopy(ui.feedNote))
                append(" ")
                append(stringResource(R.string.freshness_named, ui.freshness.catalogLabel()))
                if (localizedNotes.isNotEmpty()) {
                    append(' ')
                    append(localizedNotes.joinToString(" "))
                }
                append(" ")
                append(stringResource(R.string.vehicles_missing_gps))
            }
        EmptyView(
            title = stringResource(R.string.no_gps_vehicles),
            body = emptyBody,
            modifier = if (showMap) Modifier else Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun VehiclesContent(
    ui: VehiclesUiState.Content,
    mapConfig: MapStyleConfig?,
    showMap: Boolean,
    onShowMap: (Boolean) -> Unit,
    onVisibleBounds: (Double, Double, Double, Double) -> Unit,
    onOpenTrip: (tripId: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedDescription = stringResource(R.string.synthetic_feed, localizedKnownCopy(ui.feedLabel))
    val unknownLabel = stringResource(R.string.freshness_unknown).lowercase()
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.showStaleBanner) {
            StaleBanner(
                message =
                    stringResource(R.string.vehicles_stale),
            )
        }
        Text(
            text = localizedKnownCopy(ui.feedLabel),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = feedDescription },
        )
        Text(
            text = localizedKnownCopy(ui.feedNote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        VehiclesModeRow(showMap = showMap, onShowMap = onShowMap)
        val routeIds =
            ui.vehicles.mapNotNull { it.routeId?.trim()?.takeIf(String::isNotEmpty) }.distinct()
        var selectedRouteId by remember(ui.vehicles) { mutableStateOf<String?>(null) }
        val visibleVehicles = filterVehiclePositions(ui.vehicles, selectedRouteId)
        Text(
            text =
                stringResource(
                    R.string.vehicles_gps_summary,
                    ui.providerId,
                    ui.feedId,
                    ui.freshness.catalogLabel(),
                    visibleVehicles.size,
                ),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (routeIds.isNotEmpty()) {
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
                    onClick = { selectedRouteId = null },
                    label = { Text(stringResource(R.string.all_routes)) },
                )
                routeIds.forEach { routeId ->
                    val label =
                        publishedRouteFilterLabel(
                            routeId,
                            ui.vehicles.filter { it.routeId == routeId }.map { it.routeShortName },
                        )
                    FilterChip(
                        selected = selectedRouteId == routeId,
                        onClick = { selectedRouteId = if (selectedRouteId == routeId) null else routeId },
                        label = { Text(label) },
                    )
                }
            }
        }
        ui.sourceTimestamp?.let { ts ->
            Text(
                text = stringResource(R.string.source_received, ts, ui.receivedAt ?: unknownLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (showMap) {
            VehiclesMapPanel(
                mapConfig = mapConfig,
                vehicles = ui.vehicles,
                feedIsStale = ui.freshness == FreshnessKind.STALE,
                selectedRouteId = selectedRouteId,
                onVisibleBounds = onVisibleBounds,
                onOpenTrip = onOpenTrip,
                onOpenRoute = onOpenRoute,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(visibleVehicles, key = { it.entityId }) { vehicle ->
                    VehicleRow(vehicle, onOpenTrip, onOpenRoute)
                }
                if (ui.notes.isNotEmpty()) {
                    item {
                        Text(
                            text = ui.notes.map { localizedKnownCopy(it) }.joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehiclesModeRow(
    showMap: Boolean,
    onShowMap: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = !showMap,
            onClick = { onShowMap(false) }, // pragma: allowlist secret
            label = { Text(stringResource(R.string.action_list)) },
        )
        FilterChip(
            selected = showMap,
            onClick = { onShowMap(true) },
            label = { Text(stringResource(R.string.action_map)) },
        )
    }
}

@Composable
private fun VehiclesMapPanel(
    mapConfig: MapStyleConfig?,
    vehicles: List<VehiclePosition>,
    feedIsStale: Boolean,
    selectedRouteId: String?,
    onVisibleBounds: (Double, Double, Double, Double) -> Unit,
    onOpenTrip: (tripId: String) -> Unit = {},
    onOpenRoute: (routeId: String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val markers = filterVehicleMarkers(liveVehicleMarkers(vehicles, feedIsStale), selectedRouteId)
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }
    val selectedVehicle = markers.firstOrNull { it.entityId == selectedVehicleId }
    val mapA11y = stringResource(R.string.vehicles_map_a11y, markers.size)
    val mapAttributionDescription = mapConfig?.attribution?.let { stringResource(R.string.map_attribution, it) }
    Column(modifier = modifier.fillMaxWidth()) {
        when {
            mapConfig == null ->
                EmptyView(
                    title = stringResource(R.string.map_unavailable),
                    body = stringResource(R.string.vehicles_map_unavailable),
                )
            !mapConfig.mapsApiKeyPresent ->
                EmptyView(
                    title = stringResource(R.string.google_maps_key_required),
                    body =
                        stringResource(R.string.vehicles_maps_key_body),
                )
            else ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .height(280.dp),
                ) {
                    VehiclesMap(
                        originLat = DemoPins.CollegeGreen.lat,
                        originLon = DemoPins.CollegeGreen.lon,
                        vehicles = markers,
                        onVisibleBounds = onVisibleBounds,
                        onVehicleClick = { selectedVehicleId = it },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .semantics { contentDescription = mapA11y },
                    )
                    if (selectedVehicle != null) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            tonalElevation = 4.dp,
                            shadowElevation = 4.dp,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(selectedVehicle.label, style = MaterialTheme.typography.titleMedium)
                                selectedVehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
                                    Text(
                                        shortName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                selectedVehicle.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
                                    TextButton(onClick = { onOpenTrip(tripId) }) {
                                        Text(stringResource(R.string.plan_open_trip))
                                    }
                                }
                                selectedVehicle.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
                                    val routeLabel = selectedVehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId
                                    TextButton(onClick = { onOpenRoute(routeId) }) {
                                        Text(stringResource(R.string.trip_open_route_named, routeLabel))
                                    }
                                }
                                TextButton(onClick = { selectedVehicleId = null }) {
                                    Text(stringResource(R.string.action_close))
                                }
                            }
                        }
                    }
                }
        }
        mapConfig?.attribution?.let { attribution ->
            Text(
                text = attribution,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics { contentDescription = mapAttributionDescription ?: attribution },
            )
        }
    }
}

@Composable
private fun VehicleRow(
    vehicle: VehiclePosition,
    onOpenTrip: (tripId: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
) {
    val freshness = parseFreshness(vehicle.freshness)
    val title =
        vehicle.vehicleLabel?.takeIf { it.isNotBlank() }
            ?: vehicle.vehicleId?.takeIf { it.isNotBlank() }
            ?: vehicle.entityId
    val rowA11y =
        buildString {
            append(stringResource(R.string.vehicle_row_a11y, title, vehicle.lat.toString(), vehicle.lon.toString()))
            vehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { append(", $it") }
            publishedModeLabel(vehicle.mode, scheduleCopy())?.let { append(", ")
                append(stringResource(R.string.mode_named, it)) }
            vehicle.headsign?.trim()?.takeIf { it.isNotEmpty() }?.let { append(", $it") }
            vehicle.routeLongName?.trim()?.takeIf { it.isNotEmpty() }?.let { append(", $it") }
            publishedTripShortName(vehicle.tripShortName)?.let { append(", $it") }
            publishedAgencyName(vehicle.agencyName)?.let { append(", $it") }
            publishedAgencyUrl(vehicle.agencyUrl)?.let { append(", ")
                append(stringResource(R.string.agency_url_value, it)) }
            publishedAgencyLang(vehicle.agencyLang)?.let { append(", ")
                append(stringResource(R.string.agency_lang_value, it)) }
            vehicle.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { append(", ")
                append(stringResource(R.string.timezone_value, it)) }
            vehicle.routeId?.let { append(", ")
                append(stringResource(R.string.route_id_named, it)) }
            publishedVehicleStatusLabel(vehicle.currentStatus, scheduleCopy())?.let { append(", $it") }
            vehicle.bearing?.let { append(", "); append(stringResource(R.string.bearing_named, it.toString())) }
            append(", ${freshness.catalogLabel()}. ")
            append(stringResource(R.string.vehicle_coords_feed_only))
            publishedProvenanceLabel(vehicle.provenance, scheduleCopy())?.let { append(" "); append(it) }
            vehicle.sourceTimestamp?.let { append(" "); append(stringResource(R.string.observed_at, it)) }
        }
    Column(modifier = Modifier.fillMaxWidth()) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = rowA11y },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            FreshnessBadge(freshness)
        }
        Text(
            stringResource(R.string.vehicle_lat_lon, vehicle.lat.toString(), vehicle.lon.toString()),
            style = MaterialTheme.typography.bodyMedium,
        )
        val publishedRoute =
            listOfNotNull(
                vehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() },
                publishedModeLabel(vehicle.mode, scheduleCopy())?.let { stringResource(R.string.mode_named, it) },
                vehicle.headsign?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" · ")
        vehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
            RouteBadge(
                label = shortName,
                color = vehicle.color,
                textColor = vehicle.textColor,
            )
        }
        if (publishedRoute.isNotEmpty()) {
            Text(
                publishedRoute,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        vehicle.routeLongName?.trim()?.takeIf { it.isNotEmpty() }?.let { longName ->
            Text(
                longName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedTripShortName(vehicle.tripShortName)?.let { tripName ->
            Text(
                tripName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyName(vehicle.agencyName)?.let { agencyName ->
            Text(
                agencyName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyUrl(vehicle.agencyUrl)?.let { agencyUrl ->
            Text(
                stringResource(R.string.agency_url_value, agencyUrl),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyLang(vehicle.agencyLang)?.let { agencyLang ->
            Text(
                stringResource(R.string.agency_lang_value, agencyLang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        vehicle.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
            Text(
                stringResource(R.string.timezone_value, zone),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val details =
            listOfNotNull(
                vehicle.bearing?.let { stringResource(R.string.bearing_named, it.toString()) },
                publishedVehicleStatusLabel(vehicle.currentStatus, scheduleCopy()),
                vehicle.routeId?.let { stringResource(R.string.route_id_named, it) },
            ).joinToString(" · ")
        if (details.isNotEmpty()) {
            Text(
                details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedProvenanceLabel(vehicle.provenance, scheduleCopy())?.let { provenance ->
            Text(
                provenance,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        vehicle.sourceTimestamp?.let { ts ->
            Text(
                stringResource(R.string.observed_at, ts),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
        vehicle.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
            TextButton(onClick = { onOpenTrip(tripId) }) {
                Text(stringResource(R.string.plan_open_trip))
            }
        }
        vehicle.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
            val routeLabel = vehicle.routeShortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId
            TextButton(onClick = { onOpenRoute(routeId) }) {
                Text(stringResource(R.string.trip_open_route_named, routeLabel))
            }
        }
    }
}
