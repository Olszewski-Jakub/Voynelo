package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import com.sethlen.voynelo.ui.searchNextDepartureLine // pragma: allowlist secret
import com.sethlen.voynelo.ui.searchNextOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.format.DateTimeFormatter
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopsMap // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.searchStopMarkers // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAlertEffectLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.plannerLegCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.plannerIntermediateCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.itineraryClockTimeZone // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.searchCacheTimeZone // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctArrival // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctPlanned // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedApproximateTimepointLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceExceptionLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDayNames // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDates // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDateList // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTripShortName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedFreshnessLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.routeDisplayLabels // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.stopDisplayLabels // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.rememberLocationPermissionController // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyPlannerScreen(
    modifier: Modifier = Modifier,
    viewModel: JourneyPlannerViewModel = koinViewModel(),
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit = { _, _ -> },
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit = { _, _, _ -> },
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsState()
    val form by viewModel.form.collectAsState()
    val search by viewModel.search.collectAsState()
    val disruptions by viewModel.disruptions.collectAsState()
    val destinationFavourite by viewModel.destinationFavourite.collectAsState()
    LaunchedEffect(form.toPin.stopId) {
        viewModel.refreshDestinationFavourite()
    }
    var picking by remember { mutableStateOf<EndpointTarget?>(null) }
    var stopQuery by remember { mutableStateOf("") }
    val oneshotNote = stringResource(R.string.plan_oneshot_note)
    val (location, requestLocation) =
        rememberLocationPermissionController { pin, usingDevice ->
            if (usingDevice) {
                viewModel.setFrom(
                    PlannerEndpoint(
                        label = pin.label,
                        lat = pin.lat,
                        lon = pin.lon,
                        note = oneshotNote,
                    ),
                )
            }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.plan_title), modifier = Modifier.semantics { heading() }) })
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
        ) {
            Text(
                stringResource(R.string.plan_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.plan_from, localizedKnownCopy(form.fromPin.label)),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(localizedKnownCopy(form.fromPin.note), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    stopQuery = ""
                    viewModel.searchStops("")
                    picking = EndpointTarget.FROM
                },
                modifier = Modifier.padding(top = 4.dp),
            ) { Text(stringResource(R.string.plan_choose_origin)) }
            OutlinedButton(
                onClick = requestLocation,
                modifier = Modifier.padding(top = 4.dp),
            ) { Text(stringResource(R.string.plan_use_location_origin)) }
            if (location.state.failureMessage != null) {
                Text(localizedKnownCopy(location.state.failureMessage ?: ""), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                stringResource(R.string.plan_to, localizedKnownCopy(form.toPin.label)),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(localizedKnownCopy(form.toPin.note), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    stopQuery = ""
                    viewModel.searchStops("")
                    picking = EndpointTarget.TO
                },
                modifier = Modifier.padding(top = 4.dp),
            ) { Text(stringResource(R.string.plan_choose_destination)) }
            if (!form.toPin.stopId.isNullOrBlank() && publishedStopCoordinate(form.toPin.lat, form.toPin.lon) != null) {
                val destinationA11y =
                    if (destinationFavourite) {
                        stringResource(R.string.remove_destination_named, localizedKnownCopy(form.toPin.label))
                    } else {
                        stringResource(R.string.save_destination_named, localizedKnownCopy(form.toPin.label))
                    }
                OutlinedButton(
                    onClick = viewModel::toggleDestinationFavourite,
                    modifier =
                        Modifier
                            .padding(top = 4.dp)
                            .semantics { contentDescription = destinationA11y },
                ) {
                    Text(if (destinationFavourite) stringResource(R.string.stop_remove_destination) else stringResource(R.string.stop_save_destination))
                }
            }
            val swapA11y = stringResource(R.string.plan_swap_a11y)
            OutlinedButton(
                onClick = viewModel::swapEnds,
                modifier =
                    Modifier
                        .padding(top = 8.dp)
                        .semantics { contentDescription = swapA11y },
            ) {
                Text(stringResource(R.string.plan_swap))
            }
            PlanWhenChips(form.planWhen, viewModel::setPlanWhen)
            if (form.planWhen != PlanWhen.LEAVE_NOW) {
                OutlinedTextField(
                    value = form.date,
                    onValueChange = viewModel::setDate,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text(stringResource(R.string.plan_date_label)) },
                    isError = form.dateError != null,
                    supportingText = {
                        Text(form.dateError?.let { localizedKnownCopy(it) } ?: stringResource(R.string.plan_date_help))
                    },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = form.clock,
                    onValueChange = viewModel::setClock,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text(stringResource(R.string.plan_clock_label)) },
                    isError = form.clockError != null,
                    supportingText = {
                        Text(form.clockError?.let { localizedKnownCopy(it) } ?: stringResource(R.string.plan_clock_help))
                    },
                    singleLine = true,
                )
            }

            val planA11y = stringResource(R.string.plan_journey_a11y, localizedKnownCopy(form.fromPin.label), localizedKnownCopy(form.toPin.label))
            Button(
                onClick = viewModel::plan,
                modifier =
                    Modifier
                        .padding(top = 16.dp)
                        .semantics { contentDescription = planA11y },
            ) {
                Text(stringResource(R.string.plan_journey))
            }

            when (val ui = state) {
                JourneyUiState.Idle -> Unit
                JourneyUiState.Loading ->
                    LoadingView(
                        message = stringResource(R.string.plan_loading),
                        modifier = Modifier.padding(top = 24.dp),
                    )
                is JourneyUiState.Error ->
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        if (ui.offline) OfflineBanner()
                        ErrorView(
                            title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.plan_failed),
                            message = ui.error.toUserMessage(),
                            onRetry = viewModel::plan,
                        )
                    }
                is JourneyUiState.Result ->
                    JourneyResult(
                        ui,
                        disruptions = disruptions,
                        onOpenTrip = onOpenTrip,
                        onOpenStop = onOpenStop,
                        onOpenRoute = onOpenRoute,
                        modifier = Modifier.padding(top = 16.dp),
                    )
            }
        }
    }

    val target = picking
    if (target != null) {
        ModalBottomSheet(onDismissRequest = { picking = null }) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text(
                    if (target == EndpointTarget.FROM) stringResource(R.string.plan_choose_origin) else stringResource(R.string.plan_choose_destination),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                OutlinedTextField(
                    value = stopQuery,
                    onValueChange = {
                        stopQuery = it
                        viewModel.searchStops(it)
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text(stringResource(R.string.plan_search_stops)) },
                    singleLine = true,
                )
                when (val result = search) {
                    PlannerSearchState.Idle ->
                        Text(
                            stringResource(R.string.plan_min_chars),
                            modifier = Modifier.padding(top = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    PlannerSearchState.Loading ->
                        Text(stringResource(R.string.search_loading), modifier = Modifier.padding(top = 12.dp))
                    is PlannerSearchState.Empty ->
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            CachedPlannerSearchHonesty(
                                fromCache = result.fromCache,
                                scheduleCacheStale = result.scheduleCacheStale,
                                fetchedAtEpochMs = result.fetchedAtEpochMs,
                            )
                            Text(stringResource(R.string.plan_no_stop_match, result.query))
                        }
                    is PlannerSearchState.Error ->
                        Text(localizedKnownCopy(result.message), modifier = Modifier.padding(top = 12.dp))
                    is PlannerSearchState.Results -> {
                        var selectedStopId by remember(result.stops) { mutableStateOf<String?>(null) }
                        val plannerMarkers = searchStopMarkers(result.stops)
                        LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
                            if (plannerMarkers.isNotEmpty()) {
                                item {
                                    val mapsReady = MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true
                                    if (mapsReady) {
                                        val selectedStop = plannerMarkers.firstOrNull { it.id == selectedStopId }
                                        SearchStopsMap(
                                            markers = plannerMarkers,
                                            modifier = Modifier.fillMaxWidth().height(220.dp),
                                            onStopClick = { selectedStopId = it },
                                        )
                                        Text(
                                            stringResource(R.string.plan_map_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (selectedStop != null) {
                                            val picked = result.stops.firstOrNull { it.id == selectedStop.id }
                                            val endpoint = picked?.toEndpoint()
                                            Text(selectedStop.name, style = MaterialTheme.typography.titleSmall)
                                            if (endpoint != null) {
                                                TextButton(
                                                    onClick = {
                                                        if (target == EndpointTarget.FROM) {
                                                            viewModel.setFrom(endpoint)
                                                        } else {
                                                            viewModel.setTo(endpoint)
                                                        }
                                                        picking = null
                                                    },
                                                ) {
                                                    Text(
                                                        stringResource(
                                                            R.string.plan_use_stop_as,
                                                            selectedStop.name,
                                                            target.name.lowercase(),
                                                        ),
                                                    )
                                                }
                                            }
                                            TextButton(onClick = { selectedStopId = null }) {
                                                Text(stringResource(R.string.action_close))
                                            }
                                        }
                                    } else {
                                        Text(
                                            stringResource(R.string.plan_maps_key, plannerMarkers.size),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (result.fromCache || result.scheduleCacheStale) {
                                item {
                                    CachedPlannerSearchHonesty(
                                        fromCache = result.fromCache,
                                        scheduleCacheStale = result.scheduleCacheStale,
                                        fetchedAtEpochMs = result.fetchedAtEpochMs,
                                        timeZone = searchCacheTimeZone(result.stops),
                                    )
                                }
                            }
                            if (result.stops.isEmpty()) {
                                item {
                                    Text(
                                        stringResource(R.string.plan_no_stop_match, stopQuery),
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                }
                            }
                            if (result.stops.size > JourneyPlannerViewModel.MAX_PLANNER_NEXT_DEPARTURES) {
                                item {
                                    Text(
                                        stringResource(R.string.search_next_departures_capped),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (result.stopsTruncated) {
                                item {
                                    Text(
                                        stringResource(R.string.search_stops_truncated),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                }
                                item {
                                    TextButton(
                                        onClick = viewModel::loadMoreStops,
                                        enabled = !result.loadingMore,
                                    ) {
                                        Text(
                                            stringResource(
                                                if (result.loadingMore) R.string.search_loading else R.string.search_load_more,
                                            ),
                                        )
                                    }
                                }
                            }
                            items(result.stops, key = { it.id }) { stop ->
                                val endpoint = stop.toEndpoint()
                                if (endpoint != null) {
                                    val useStopA11y = stringResource(R.string.plan_use_stop_as, stop.name, target.name.lowercase())
                                    val nextLine = searchNextDepartureLine(result.nextDepartures[stop.id])
                                    val nextReady = (result.nextDepartures[stop.id] as? SearchStopNext.Ready)?.next
                                    val nextTripId = nextReady?.tripId?.trim()?.takeIf { it.isNotEmpty() }
                                    val nextRouteId = nextReady?.routeId?.trim()?.takeIf { it.isNotEmpty() }
                                    val plannedLine =
                                        searchNextOvernightPlanned(result.nextDepartures[stop.id])?.let {
                                            stringResource(R.string.planned_named, it)
                                        }
                                    val useStopDescription =
                                        listOfNotNull(
                                            useStopA11y,
                                            nextLine,
                                            nextTripId?.let { stringResource(R.string.trip_named, it) },
                                            nextRouteId,
                                            plannedLine,
                                            publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let {
                                                stringResource(R.string.translated_stop_name, it)
                                            },
                                            publishedStopCodeLabel(stop.stopCode, scheduleCopy()),
                                            publishedPlatformLabel(stop.platformCode, scheduleCopy()),
                                            stop.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                                stringResource(R.string.timezone_value, it)
                                            },
                                            stop.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                                stringResource(R.string.label_external_id_value, it)
                                            },
                                            stop.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                                stringResource(R.string.label_snapshot_value, it)
                                            },
                                            endpoint.note,
                                        ).joinToString(". ")
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (target == EndpointTarget.FROM) {
                                                        viewModel.setFrom(endpoint)
                                                    } else {
                                                        viewModel.setTo(endpoint)
                                                    }
                                                    picking = null
                                                }
                                                .padding(vertical = 10.dp)
                                                .semantics { contentDescription = useStopDescription },
                                    ) {
                                        Text(stop.name, style = MaterialTheme.typography.titleSmall)
                                        nextLine?.let { line ->
                                            Text(
                                                line,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        nextTripId?.let { tripId ->
                                            Text(
                                                stringResource(R.string.trip_named, tripId),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        nextRouteId?.let { routeId ->
                                            Text(
                                                routeId,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        searchNextOvernightPlanned(result.nextDepartures[stop.id])?.let { planned ->
                                            Text(
                                                stringResource(R.string.planned_named, planned),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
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
                                        publishedPlatformLabel(stop.platformCode, scheduleCopy())?.let { platform ->
                                            Text(
                                                platform,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        stop.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
                                            Text(
                                                stringResource(R.string.timezone_value, zone),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        stop.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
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
                                        Text(endpoint.note, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        }
                }
            }
        }
    }
}

private enum class EndpointTarget { FROM, TO }

@Composable
private fun JourneyResult(
    ui: JourneyUiState.Result,
    disruptions: PlannerDisruptionState,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (ui.response.status) {
        "NO_ROUTE" ->
            EmptyView(
                title = stringResource(R.string.plan_no_route),
                body = ui.response.reason ?: stringResource(R.string.plan_no_route_body),
                modifier = modifier,
            )
        "UNAVAILABLE" ->
            ErrorView(
                title = stringResource(R.string.plan_unavailable),
                message = ui.response.reason ?: stringResource(R.string.plan_unavailable_body),
                onRetry = null,
                modifier = modifier,
            )
        "ITINERARIES" ->
            if (ui.response.itineraries.isEmpty()) {
                EmptyView(
                    title = stringResource(R.string.plan_no_itineraries),
                    body = stringResource(R.string.plan_empty_itineraries),
                    modifier = modifier,
                )
            } else {
                Column(
                    modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DisruptionBlock(disruptions, onOpenRoute, onOpenStop)
                    ui.response.itineraries.forEachIndexed { index, itinerary ->
                        ItineraryCard(index + 1, itinerary, onOpenTrip, onOpenStop, onOpenRoute)
                    }
                }
            }
        else ->
            ErrorView(
                title = stringResource(R.string.plan_unexpected),
                message = stringResource(R.string.plan_unexpected_status, ui.response.status, ui.response.reason.orEmpty()),
                onRetry = null,
                modifier = modifier,
            )
    }
}

@Composable
private fun DisruptionBlock(
    disruptions: PlannerDisruptionState,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
) {
    when (disruptions) {
        PlannerDisruptionState.Idle -> Unit
        PlannerDisruptionState.Loading ->
            Text(stringResource(R.string.plan_loading_disruptions), style = MaterialTheme.typography.bodySmall)
        is PlannerDisruptionState.Unavailable ->
            Text(localizedKnownCopy(disruptions.message), style = MaterialTheme.typography.bodySmall)
        is PlannerDisruptionState.Ready ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.plan_disruptions), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.plan_feed_freshness, localizedKnownCopy(disruptions.feedNote), publishedFreshnessLabel(disruptions.freshness, scheduleCopy())),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (disruptions.matched.isEmpty()) {
                    Text(
                        if (disruptions.loadedCount == 0) {
                            stringResource(R.string.plan_alerts_empty_feed)
                        } else {
                            stringResource(R.string.plan_alerts_unmatched)
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    disruptions.matched.forEach { alert ->
                        Text(
                            alert.headerText ?: alert.entityId,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val routeLabels = alert.routeDisplayLabels()
                        val stopLabels = alert.stopDisplayLabels()
                        if (routeLabels.isNotEmpty()) {
                            Text(
                                stringResource(R.string.routes_list, routeLabels.joinToString()),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        alert.informedRoutes.mapNotNull { it.longName?.trim()?.takeIf { name -> name.isNotEmpty() } }.distinct().forEach { longName ->
                            Text(
                                longName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        alert.informedRoutes.mapNotNull { publishedAgencyName(it.agencyName) }.distinct().forEach { agencyName ->
                            Text(
                                agencyName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        alert.informedRoutes.mapNotNull { publishedAgencyUrl(it.agencyUrl) }.distinct().forEach { agencyUrl ->
                            Text(
                                stringResource(R.string.agency_url_value, agencyUrl),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        alert.informedRoutes.mapNotNull { publishedAgencyLang(it.agencyLang) }.distinct().forEach { agencyLang ->
                            Text(
                                stringResource(R.string.agency_lang_value, agencyLang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        alert.informedRoutes.mapNotNull { it.externalId?.trim()?.takeIf { id -> id.isNotEmpty() } }.distinct().forEach { externalId ->
                            Text(
                                stringResource(R.string.label_external_id_value, externalId),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (stopLabels.isNotEmpty()) {
                            Text(
                                stringResource(R.string.stops_list, stopLabels.joinToString()),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        alert.informedStops.mapNotNull { it.externalId?.trim()?.takeIf { id -> id.isNotEmpty() } }.distinct().forEach { externalId ->
                            Text(
                                stringResource(R.string.label_external_id_value, externalId),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        alert.informedRoutes.forEach { route ->
                            val routeId = route.id.trim()
                            if (routeId.isNotEmpty()) {
                                TextButton(onClick = { onOpenRoute(routeId, null) }) {
                                    Text(stringResource(R.string.alert_open_route, route.shortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId))
                                }
                            }
                        }
                        alert.informedStops.forEach { stop ->
                            val stopId = stop.id.trim()
                            if (stopId.isNotEmpty()) {
                                val stopName = stop.name?.trim()?.takeIf { it.isNotEmpty() } ?: stopId
                                TextButton(onClick = { onOpenStop(stopId, stopName, null) }) {
                                    Text(stringResource(R.string.alert_open_stop, stopName))
                                }
                            }
                        }
                        publishedAlertEffectLabel(alert.effect, scheduleCopy())?.let {
                            Text(stringResource(R.string.plan_effect, it), style = MaterialTheme.typography.bodySmall)
                        }
                        alert.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                            Text(
                                stringResource(
                                    R.string.source_received,
                                    source,
                                    alert.receivedAt?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.freshness_unknown).lowercase(),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        publishedProvenanceLabel(alert.provenance, scheduleCopy())?.let { provenance ->
                            Text(
                                provenance,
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
private fun ItineraryCard(
    index: Int,
    itinerary: JourneyItinerary,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
    ) {
        val transfers = itinerary.numberOfTransfers?.let { stringResource(R.string.plan_transfers, it) }.orEmpty()
        Text(
            stringResource(
                R.string.plan_option,
                index,
                formatDuration(itinerary.durationSeconds),
                transfers,
                itinerary.legs.size,
            ),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        val itineraryZone = plannerDisplayTimeZone(itineraryClockTimeZone(itinerary))
        val window = listOfNotNull(formatClock(itinerary.startTime, itineraryZone), formatClock(itinerary.endTime, itineraryZone))
        if (window.size == 2) {
            Text(
                stringResource(R.string.plan_window, window[0], window[1], itineraryZone),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val plannedStart = itinerary.startTime?.trim().orEmpty()
        val plannedEnd = itinerary.endTime?.trim().orEmpty()
        if (plannedStart.isNotEmpty() && plannedEnd.isNotEmpty()) {
            Text(
                stringResource(R.string.plan_planned_iso, plannedStart, plannedEnd),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        val estimatedArrival = formatClock(itinerary.estimatedEndTime, itineraryZone)
        val estimatedDuration = itinerary.estimatedDurationSeconds
        val cancelled = itinerary.legs.any { it.freshness == "CANCELLED" }
        if (!cancelled && estimatedArrival != null && estimatedDuration != null) {
            Text(
                stringResource(R.string.plan_estimated_arrival, estimatedArrival, formatDuration(estimatedDuration)),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        val estimatedEndIso = itinerary.estimatedEndTime?.trim().orEmpty()
        if (!cancelled && estimatedEndIso.isNotEmpty()) {
            Text(
                stringResource(R.string.plan_estimated_arrival_iso, estimatedEndIso),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (itinerary.estimatedMissesArriveBy == true) {
            Text(
                stringResource(R.string.plan_estimated_misses_arrive_by),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        val geometryPoints = itinerary.legs.sumOf { leg -> leg.geometry.count { it.lat.isFinite() && it.lon.isFinite() } }
        val drawableLegs = itinerary.legs.count { leg -> leg.geometry.count { it.lat.isFinite() && it.lon.isFinite() } >= 2 }
        if (drawableLegs > 0) {
            val mapsReady = MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true
            if (mapsReady) {
                var selectedStopKey by remember(itinerary) { mutableStateOf<String?>(null) }
                val selectedStop = journeyStopMarkers(itinerary).firstOrNull { it.key == selectedStopKey }
                JourneyItineraryMap(
                    itinerary = itinerary,
                    modifier = Modifier.fillMaxWidth().height(220.dp).padding(top = 8.dp),
                    onStopClick = { selectedStopKey = it },
                )
                if (selectedStop != null) {
                    Text(
                        selectedStop.name,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    selectedStop.stopId?.let { stopId ->
                        TextButton(onClick = { onOpenStop(stopId, selectedStop.name, selectedStop.serviceDate) }) {
                            Text(stringResource(R.string.map_open_stop))
                        }
                    }
                    TextButton(onClick = { selectedStopKey = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            } else {
                Text(
                    stringResource(R.string.plan_geometry_key, drawableLegs, geometryPoints),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (itinerary.legs.any { it.geometryTruncated }) {
                Text(
                    stringResource(R.string.plan_geometry_bounded),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            val markedStops = itinerary.legs.any { leg ->
                publishedStopCoordinate(leg.fromLat, leg.fromLon) != null ||
                    publishedStopCoordinate(leg.toLat, leg.toLon) != null ||
                    leg.intermediateStops.orEmpty().any { publishedStopCoordinate(it.lat, it.lon) != null }
            }
            if (markedStops) {
                Text(
                    stringResource(R.string.plan_stop_markers),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            Text(
                stringResource(R.string.plan_geometry_missing),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (itinerary.legs.any { it.freshness == "CANCELLED" }) {
            Text(
                stringResource(R.string.plan_itinerary_cancelled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        itinerary.legs.forEach { leg ->
            leg.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
                RouteBadge(
                    label = shortName,
                    color = leg.color,
                    textColor = leg.textColor,
                )
            }
            val route = leg.routeShortName?.let { " $it" }.orEmpty()
            val legZone = plannerDisplayTimeZone(leg.timeZone)
            val times =
                listOfNotNull(formatClock(leg.startTime, legZone), formatClock(leg.endTime, legZone))
                    .takeIf { it.size == 2 }
                    ?.let { " · ${it[0]}–${it[1]} $legZone" }
                    .orEmpty()
            Text(
                stringResource(
                    R.string.plan_leg_line,
                    publishedModeLabel(leg.mode, scheduleCopy()) ?: leg.mode,
                    route,
                    leg.fromName ?: stringResource(R.string.plan_leg_origin),
                    leg.toName ?: stringResource(R.string.plan_leg_destination),
                    formatDuration(leg.durationSeconds),
                    times,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            departureCountdownLabel(
                plannerLegCountdownMinutes(
                    mode = leg.mode,
                    freshness = leg.freshness,
                    estimatedStartTime = leg.estimatedStartTime,
                    plannedDepartureAt = leg.fromPlannedDepartureAt,
                    startTime = leg.startTime,
                    nowEpochMs = System.currentTimeMillis(),
                ),
                scheduleCopy(),
            )?.let { countdown ->
                Text(
                    countdown,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            leg.headsign?.trim()?.takeIf { it.isNotEmpty() }?.let { headsign ->
                Text(
                    headsign,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.routeLongName?.trim()?.takeIf { it.isNotEmpty() }?.let { longName ->
                Text(
                    longName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedAgencyName(leg.agencyName)?.let { agencyName ->
                Text(
                    agencyName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedAgencyUrl(leg.agencyUrl)?.let { agencyUrl ->
                Text(
                    stringResource(R.string.agency_url_value, agencyUrl),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedAgencyLang(leg.agencyLang)?.let { agencyLang ->
                Text(
                    stringResource(R.string.agency_lang_value, agencyLang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedTripShortName(leg.tripShortName)?.let { tripName ->
                Text(
                    tripName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedBlockIdLabel(leg.blockId, scheduleCopy())?.let { block ->
                Text(
                    block,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedWheelchairLabel(leg.wheelchairAccessible, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedBikesLabel(leg.bikesAllowed, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceExceptionLabel(leg.serviceException, scheduleCopy())?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDayNames(leg.serviceDays)?.let { names ->
                Text(
                    stringResource(R.string.service_days, names),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDates(leg.serviceStartDate, leg.serviceEndDate)?.let { dates ->
                Text(
                    stringResource(R.string.service_dates, dates.first, dates.second),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDateList(leg.addedServiceDates)?.let { dates ->
                Text(
                    stringResource(R.string.service_added_dates, dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedServiceDateList(leg.removedServiceDates)?.let { dates ->
                Text(
                    stringResource(R.string.service_removed_dates, dates),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (leg.serviceExceptionsTruncated == true) { // pragma: allowlist secret
                Text(
                    stringResource(R.string.service_exceptions_truncated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedProvenanceLabel(leg.provenance, scheduleCopy())?.let { provenance ->
                Text(
                    provenance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
                Text(
                    stringResource(R.string.timezone_value, zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (leg.operatesOnServiceDate == false) { // pragma: allowlist secret
                Text(
                    stringResource(R.string.trip_not_operating),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            leg.fromPlatformCode?.trim()?.takeIf { it.isNotEmpty() }?.let { platform ->
                Text(
                    stringResource(R.string.plan_board_platform, platform),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.toPlatformCode?.trim()?.takeIf { it.isNotEmpty() }?.let { platform ->
                Text(
                    stringResource(R.string.plan_alight_platform, platform),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedStopCodeLabel(leg.fromStopCode, scheduleCopy())?.let { code ->
                Text(
                    code,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedStopCodeLabel(leg.toStopCode, scheduleCopy())?.let { code ->
                Text(
                    code,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.fromCanonicalStopId?.trim()?.takeIf { it.isNotEmpty() }?.let { stopId ->
                Text(
                    stopId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.toCanonicalStopId?.trim()?.takeIf { it.isNotEmpty() }?.let { stopId ->
                Text(
                    stopId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.canonicalRouteId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
                Text(
                    routeId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.routeExternalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
                Text(
                    stringResource(R.string.label_external_id_value, externalId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.providerId?.trim()?.takeIf { it.isNotEmpty() }?.let { providerId ->
                Text(
                    stringResource(R.string.label_provider_value, providerId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.feedId?.trim()?.takeIf { it.isNotEmpty() }?.let { feedId ->
                Text(
                    stringResource(R.string.label_feed_value, feedId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.canonicalTripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
                Text(
                    tripId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.fromStopHeadsign?.trim()?.takeIf { it.isNotEmpty() }?.let { headsign ->
                Text(
                    stringResource(R.string.plan_board_stop_headsign, headsign),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.toStopHeadsign?.trim()?.takeIf { it.isNotEmpty() }?.let { headsign ->
                Text(
                    stringResource(R.string.plan_alight_stop_headsign, headsign),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDistinctArrival(leg.fromArrivalTime, leg.fromDepartureTime)?.let { arrival ->
                Text(
                    stringResource(R.string.plan_board_arrives, arrival),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDistinctArrival(leg.toArrivalTime, leg.toDepartureTime)?.let { arrival ->
                Text(
                    stringResource(R.string.plan_alight_arrives, arrival),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDistinctPlanned(leg.fromPlannedDepartureAt, leg.startTime)?.let { planned ->
                Text(
                    stringResource(R.string.plan_board_planned, planned),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDistinctPlanned(leg.toPlannedArrivalAt, leg.endTime)?.let { planned ->
                Text(
                    stringResource(R.string.plan_alight_planned, planned),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.intermediateStops.orEmpty().forEach { stop ->
                val clock = stop.departureTime?.trim()?.takeIf { it.isNotEmpty() }
                    ?: stop.arrivalTime?.trim()?.takeIf { it.isNotEmpty() }
                Text(
                    if (clock != null) {
                        stringResource(R.string.plan_intermediate_stop, stop.name, clock)
                    } else {
                        stringResource(R.string.plan_intermediate_stop_name, stop.name)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                publishedDistinctArrival(stop.arrivalTime, stop.departureTime)?.let { arrival ->
                    Text(
                        stringResource(R.string.arrival_differs, arrival),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                publishedOvernightPlanned(stop.departureTime ?: stop.arrivalTime, stop.plannedDepartureAt ?: stop.plannedArrivalAt)?.let { planned ->
                    Text(
                        stringResource(R.string.plan_intermediate_planned, planned),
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
                stop.id.trim().takeIf { it.isNotEmpty() }?.let { stopId ->
                    Text(
                        stopId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                publishedPickupLabel(stop.pickupType, scheduleCopy())?.let { pickup ->
                    Text(
                        pickup,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                publishedDropOffLabel(stop.dropOffType, scheduleCopy())?.let { dropOff ->
                    Text(
                        dropOff,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                publishedApproximateTimepointLabel(stop.timepoint, scheduleCopy())?.let { timepoint ->
                    Text(
                        timepoint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let { translated ->
                    Text(
                        stringResource(R.string.translated_stop_name, translated),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stop.stopHeadsign?.trim()?.takeIf { it.isNotEmpty() }?.let { headsign ->
                    Text(
                        stringResource(R.string.stop_headsign_value, headsign),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                departureCountdownLabel(
                    plannerIntermediateCountdownMinutes(
                        freshness = stop.freshness,
                        estimatedDepartureAt = stop.estimatedDepartureAt,
                        estimatedArrivalAt = stop.estimatedArrivalAt,
                        plannedDepartureAt = stop.plannedDepartureAt,
                        plannedArrivalAt = stop.plannedArrivalAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )?.let { countdown ->
                    Text(
                        countdown,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val estimated = stop.estimatedDepartureAt ?: stop.estimatedArrivalAt
                formatClock(estimated, legZone)?.let { clockEstimate ->
                    Text(
                        stringResource(R.string.plan_intermediate_estimated, clockEstimate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stop.freshness?.trim()?.takeIf { it.isNotEmpty() }?.let { freshness ->
                    FreshnessBadge(parseFreshness(freshness))
                }
                publishedProvenanceLabel(stop.provenance, scheduleCopy())?.let { provenance ->
                    Text(
                        provenance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stop.sourceTimestamp?.trim()?.takeIf { it.isNotEmpty() }?.let { source ->
                    Text(
                        stringResource(
                            R.string.source_received,
                            source,
                            stop.receivedAt?.trim()?.takeIf { it.isNotEmpty() }
                                ?: stringResource(R.string.freshness_unknown).lowercase(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stop.id.trim().takeIf { it.isNotEmpty() }?.let { stopId ->
                    OutlinedButton(
                        onClick = {
                            onOpenStop(
                                stopId,
                                stop.name,
                                leg.serviceDate ?: itineraryServiceDate(leg.startTime ?: itinerary.startTime, leg.timeZone ?: itineraryClockTimeZone(itinerary)),
                            )
                        },
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Text(stringResource(R.string.plan_open_intermediate_stop, stop.name))
                    }
                }
            }
            if (leg.intermediateStopsTruncated == true) {
                Text(
                    stringResource(R.string.plan_intermediate_truncated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedTranslatedStopName(leg.fromName, leg.fromTranslatedStopName)?.let { translated ->
                Text(
                    stringResource(R.string.translated_stop_name, translated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedTranslatedStopName(leg.toName, leg.toTranslatedStopName)?.let { translated ->
                Text(
                    stringResource(R.string.translated_stop_name, translated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.directionId?.let { directionId ->
                Text(
                    stringResource(R.string.route_direction, directionId.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedPickupLabel(leg.fromPickupType, scheduleCopy())?.let { pickup ->
                Text(
                    stringResource(R.string.plan_board_pickup, pickup),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDropOffLabel(leg.fromDropOffType, scheduleCopy())?.let { dropOff ->
                Text(
                    stringResource(R.string.plan_board_drop_off, dropOff),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedDropOffLabel(leg.toDropOffType, scheduleCopy())?.let { dropOff ->
                Text(
                    stringResource(R.string.plan_alight_drop_off, dropOff),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedPickupLabel(leg.toPickupType, scheduleCopy())?.let { pickup ->
                Text(
                    stringResource(R.string.plan_alight_pickup, pickup),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedApproximateTimepointLabel(leg.fromTimepoint, scheduleCopy())?.let { timepoint ->
                Text(
                    stringResource(R.string.plan_board_timepoint, timepoint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            publishedApproximateTimepointLabel(leg.toTimepoint, scheduleCopy())?.let { timepoint ->
                Text(
                    stringResource(R.string.plan_alight_timepoint, timepoint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val legPlannedStart = leg.startTime?.trim().orEmpty()
            val legPlannedEnd = leg.endTime?.trim().orEmpty()
            if (legPlannedStart.isNotEmpty() && legPlannedEnd.isNotEmpty()) {
                Text(
                    stringResource(R.string.plan_planned_iso, legPlannedStart, legPlannedEnd),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            leg.freshness?.trim()?.takeIf { it.isNotEmpty() }?.let { freshness ->
                FreshnessBadge(parseFreshness(freshness))
            }
            if (leg.freshness == "CANCELLED") {
                Text(
                    stringResource(R.string.plan_leg_cancelled, times.trim().ifBlank { leg.startTime ?: "" }),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                val estimated =
                    listOfNotNull(formatClock(leg.estimatedStartTime, legZone), formatClock(leg.estimatedEndTime, legZone))
                        .takeIf { it.size == 2 }
                        ?.let { "${it[0]}–${it[1]}" }
                val delayMinutes = leg.delaySeconds?.takeIf { it > 0 }?.let { (it + 59) / 60 }
                if (estimated != null && delayMinutes != null) {
                    Text(
                        stringResource(R.string.plan_leg_delayed, estimated, delayMinutes),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val estimatedStartIso = leg.estimatedStartTime?.trim().orEmpty()
                val estimatedEndIso = leg.estimatedEndTime?.trim().orEmpty()
                if (estimatedStartIso.isNotEmpty() && estimatedEndIso.isNotEmpty()) {
                    Text(
                        stringResource(R.string.plan_estimated_iso, estimatedStartIso, estimatedEndIso),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            leg.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                Text(
                    stringResource(
                        R.string.source_received,
                        source,
                        leg.receivedAt?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.freshness_unknown).lowercase(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
        itinerary.legs.forEach { leg ->
            val serviceDate = leg.serviceDate ?: itineraryServiceDate(leg.startTime ?: itinerary.startTime, leg.timeZone ?: itineraryClockTimeZone(itinerary))
            leg.fromCanonicalStopId?.trim()?.takeIf { it.isNotEmpty() }?.let { stopId ->
                OutlinedButton(
                    onClick = { onOpenStop(stopId, leg.fromName ?: stopId, serviceDate) },
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.plan_open_board_stop))
                }
            }
            leg.toCanonicalStopId?.trim()?.takeIf { it.isNotEmpty() }?.let { stopId ->
                OutlinedButton(
                    onClick = { onOpenStop(stopId, leg.toName ?: stopId, serviceDate) },
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.plan_open_alight_stop))
                }
            }
            leg.canonicalRouteId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
                OutlinedButton(
                    onClick = { onOpenRoute(routeId, serviceDate) },
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.plan_open_route))
                }
            }
            val canonicalTripId = leg.canonicalTripId?.takeIf { it.isNotBlank() } ?: return@forEach
            OutlinedButton(
                onClick = { onOpenTrip(canonicalTripId, serviceDate) },
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text(stringResource(R.string.plan_open_trip))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanWhenChips(
    selected: PlanWhen,
    onSelect: (PlanWhen) -> Unit,
) {
    FlowRow(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlanWhen.entries.forEach { option ->
            val label =
                when (option) {
                    PlanWhen.LEAVE_NOW -> stringResource(R.string.plan_leave_now)
                    PlanWhen.DEPART_AT -> stringResource(R.string.plan_depart_at)
                    PlanWhen.ARRIVE_BY -> stringResource(R.string.plan_arrive_by)
                }
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(label) },
            )
        }
    }
}

private val dublinClock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

internal fun plannerDisplayTimeZone(timeZone: String?): String =
    plannerZone(timeZone).id

internal fun formatClock(
    raw: String?,
    timeZone: String? = null,
): String? {
    if (raw.isNullOrBlank()) return null
    return try {
        dublinClock.format(Instant.parse(raw).atZone(plannerZone(timeZone)))
    } catch (_: Exception) {
        null
    }
}

@Composable
internal fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    val rem = seconds % 60
    return when {
        minutes >= 60 -> stringResource(R.string.duration_hours_minutes, (minutes / 60).toInt(), (minutes % 60).toInt())
        minutes > 0 && rem == 0L -> stringResource(R.string.duration_minutes, minutes.toInt())
        minutes > 0 -> stringResource(R.string.duration_minutes_seconds, minutes.toInt(), rem.toInt())
        else -> stringResource(R.string.duration_seconds, rem.toInt())
    }
}

@Composable
private fun CachedPlannerSearchHonesty(
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    timeZone: String? = null,
) {
    if (!fromCache && !scheduleCacheStale) return
    if (scheduleCacheStale) {
        OfflineBanner(message = stringResource(R.string.search_cache_stale))
    } else {
        OfflineBanner(message = stringResource(R.string.search_cache_shown))
    }
    val searchFetched = stringResource(R.string.search_cache_fetched_at)
    Text(
        cachedScheduleTimestampLabel(
            fetchedAtEpochMs,
            timeZone,
            scheduleCopy().copy(cacheFetched = { formatted, zone -> searchFetched.format(formatted, zone) }),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}
