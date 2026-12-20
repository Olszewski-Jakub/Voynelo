package com.sethlen.voynelo.ui.favourites // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStopBoard // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedRouteLongName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTripShortName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceExceptionLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDayNames // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDates // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDateList // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctArrival // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedApproximateTimepointLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureBoardTimeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.favouriteTimeZoneLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedFreshnessLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavouritesScreen(
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit = { _, _ -> },
    onOpenDestination: (stopId: String, stopName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavouritesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.refreshDepartures()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_favourites), modifier = Modifier.semantics { heading() }) }) },
    ) { padding ->
        when (val ui = state) {
            FavouritesUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.loading_favourites),
                    modifier = Modifier.padding(padding),
                )
            is FavouritesUiState.Empty ->
                EmptyView(
                    title = stringResource(R.string.no_favourites),
                    body = stringResource(R.string.favourites_empty_body),
                    modifier = Modifier.padding(padding),
                )
            is FavouritesUiState.Error ->
                ErrorView(
                    title = stringResource(R.string.could_not_load_favourites),
                    message = localizedKnownCopy(ui.message),
                    onRetry = null,
                    modifier = Modifier.padding(padding),
                )
            is FavouritesUiState.Content ->
                FavouritesContent(
                    ui = ui,
                    onOpenStop = onOpenStop,
                    onOpenRoute = onOpenRoute,
                    onOpenTrip = onOpenTrip,
                    onOpenDestination = onOpenDestination,
                    onRemoveStop = viewModel::removeStop,
                    onRemoveRoute = viewModel::removeRoute,
                    onRemoveDestination = viewModel::removeDestination,
                    onMoveStop = viewModel::moveStop,
                    onMoveRoute = viewModel::moveRoute,
                    onMoveDestination = viewModel::moveDestination,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun FavouritesContent(
    ui: FavouritesUiState.Content,
    onOpenStop: (String, String) -> Unit,
    onOpenRoute: (String, String?) -> Unit,
    onOpenTrip: (String, String?) -> Unit,
    onOpenDestination: (String, String) -> Unit,
    onRemoveStop: (String) -> Unit,
    onRemoveRoute: (String) -> Unit,
    onRemoveDestination: (String) -> Unit,
    onMoveStop: (String, Int) -> Unit,
    onMoveRoute: (String, Int) -> Unit,
    onMoveDestination: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val localA11y = stringResource(R.string.favourites_local_a11y)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.favourites_local_only),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { contentDescription = localA11y },
            )
        }
        val mapMarkers = favouriteMapMarkers(ui.stops, ui.destinations, ui.stopCoordinates)
        if (mapMarkers.isNotEmpty()) {
            item {
                val mapsReady = com.sethlen.voynelo.data.map.MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true // pragma: allowlist secret
                if (mapsReady) {
                    var selectedMarkerId by remember(mapMarkers.map { it.id }) { mutableStateOf<String?>(null) }
                    val selectedMarker = mapMarkers.firstOrNull { it.id == selectedMarkerId }
                    FavouriteDestinationsMap(
                        markers = mapMarkers,
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        onStopClick = { selectedMarkerId = it },
                    )
                    Text(
                        stringResource(R.string.favourites_map_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (selectedMarker != null) {
                        Text(selectedMarker.name, style = MaterialTheme.typography.titleSmall)
                        selectedMarker.stopId?.let { stopId ->
                            TextButton(onClick = { onOpenStop(stopId, selectedMarker.name) }) {
                                Text(stringResource(R.string.map_open_stop))
                            }
                        }
                        TextButton(onClick = { selectedMarkerId = null }) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                } else {
                    Text(
                        stringResource(R.string.favourites_maps_key, mapMarkers.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (ui.stops.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.section_stops),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(ui.stops, key = { _, stop -> "s-${stop.stopId}" }) { index, stop ->
                FavouriteStopRow(
                    stop = stop,
                    board = ui.stopBoards[stop.stopId],
                    canMoveUp = index > 0,
                    canMoveDown = index < ui.stops.lastIndex,
                    onOpen = { onOpenStop(stop.stopId, stop.name) },
                    onOpenTrip = onOpenTrip,
                    onOpenRoute = onOpenRoute,
                    onRemove = { onRemoveStop(stop.stopId) },
                    onMoveUp = { onMoveStop(stop.stopId, -1) },
                    onMoveDown = { onMoveStop(stop.stopId, 1) },
                )
            }
        }
        if (ui.routes.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.section_routes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(ui.routes, key = { _, route -> "r-${route.routeId}" }) { index, route ->
                FavouriteRouteRow(
                    route = route,
                    board = ui.routeBoards[route.routeId],
                    canMoveUp = index > 0,
                    canMoveDown = index < ui.routes.lastIndex,
                    onOpen = {
                        onOpenRoute(
                            route.routeId,
                            ui.routeBoards[route.routeId]?.next?.serviceDate?.trim()?.takeIf { it.isNotEmpty() },
                        )
                    },
                    onOpenTrip = onOpenTrip,
                    onRemove = { onRemoveRoute(route.routeId) },
                    onMoveUp = { onMoveRoute(route.routeId, -1) },
                    onMoveDown = { onMoveRoute(route.routeId, 1) },
                )
            }
        }
        if (ui.destinations.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.section_destinations),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(ui.destinations, key = { _, destination -> "d-${destination.destinationId}" }) { index, destination ->
                FavouriteDestinationRow(
                    destination = destination,
                    board = ui.destinationBoards[destination.destinationId],
                    canMoveUp = index > 0,
                    canMoveDown = index < ui.destinations.lastIndex,
                    onOpen = {
                        val stopId = destination.stopId
                        if (!stopId.isNullOrBlank()) {
                            onOpenDestination(stopId, destination.name)
                        }
                    },
                    onOpenTrip = onOpenTrip,
                    onOpenRoute = onOpenRoute,
                    onRemove = { onRemoveDestination(destination.destinationId) },
                    onMoveUp = { onMoveDestination(destination.destinationId, -1) },
                    onMoveDown = { onMoveDestination(destination.destinationId, 1) },
                )
            }
        }
    }
}

@Composable
private fun FavouriteStopRow(
    stop: FavouriteStop,
    board: FavouriteStopBoard?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onOpenTrip: (String, String?) -> Unit,
    onOpenRoute: (String, String?) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val stopA11y =
        listOfNotNull(
            stringResource(R.string.favourite_stop_a11y, stop.name),
            publishedTranslatedStopName(stop.name, board?.translatedStopName)?.let {
                stringResource(R.string.translated_stop_name, it)
            },
            stop.stopId,
            favouriteStopSpokenCaption(board),
        ).joinToString(". ")
    val moveUpA11y = stringResource(R.string.move_up, stop.name)
    val moveDownA11y = stringResource(R.string.move_down, stop.name)
    val removeA11y = stringResource(R.string.remove_named_favourite, stop.name)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = stopA11y },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.open_stop_details), onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stop.name, style = MaterialTheme.typography.titleMedium)
                publishedTranslatedStopName(stop.name, board?.translatedStopName)?.let { translated ->
                    Text(
                        stringResource(R.string.translated_stop_name, translated),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stop.stopId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FavouriteStopDepartureCaption(board)
                FavouriteNextDepartureActions(board, onOpenTrip, onOpenRoute)
            }
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.semantics { contentDescription = moveUpA11y },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.semantics { contentDescription = moveDownA11y },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier.semantics { contentDescription = removeA11y },
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.favourite),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FavouriteStopDepartureCaption(board: FavouriteStopBoard?) {
    if (board == null || board.loading) {
        Text(
            stringResource(R.string.loading_departures),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    if (board.unavailable) {
        Text(
            stringResource(R.string.favourite_departure_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val next = board.next
    val line =
        if (next == null) {
            stringResource(R.string.nearby_no_remaining)
        } else {
            val route = next.routeShortName?.takeIf { it.isNotBlank() } ?: next.routeId.substringAfterLast('/')
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
            val routeLabel = if (headsign == null) route else "$route · $headsign"
            val clock =
                departureBoardTimeLabel(
                    departureTime = next.departureTime,
                    scheduledDepartureTime = next.scheduledDepartureTime,
                    delaySeconds = next.delaySeconds,
                    freshness = next.freshness,
                    copy = scheduleCopy(),
                )
            val countdown =
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = next.freshness,
                        plannedDepartureAt = next.plannedDepartureAt,
                        estimatedDepartureAt = next.estimatedDepartureAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            val time = if (countdown == null) clock else "$countdown · $clock"
            stringResource(R.string.favourite_next_departure, routeLabel, time, publishedFreshnessLabel(next.freshness, scheduleCopy()))
        }
    board.next?.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
        RouteBadge(
            label = shortName,
            color = board.next?.color,
            textColor = board.next?.textColor,
        )
    }
    Text(
        line,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    publishedModeLabel(board.next?.mode, scheduleCopy())?.let { mode ->
        Text(
            stringResource(R.string.mode_named, mode),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedOvernightPlanned(board.next?.departureTime, board.next?.plannedDepartureAt)?.let { planned ->
        Text(
            stringResource(R.string.planned_named, planned),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedRouteLongName(board.next?.routeLongName)?.let { longName ->
        Text(
            longName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedAgencyName(board.next?.agencyName)?.let { agencyName ->
        Text(
            agencyName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedAgencyUrl(board.next?.agencyUrl)?.let { agencyUrl ->
        Text(
            stringResource(R.string.agency_url_value, agencyUrl),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedAgencyLang(board.next?.agencyLang)?.let { agencyLang ->
        Text(
            stringResource(R.string.agency_lang_value, agencyLang),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedTripShortName(board.next?.tripShortName)?.let { tripName ->
        Text(
            tripName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    board.next?.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
        Text(
            stringResource(R.string.trip_named, tripId),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    board.next?.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
        Text(
            routeId,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedWheelchairLabel(board.next?.wheelchairAccessible, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedBikesLabel(board.next?.bikesAllowed, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceExceptionLabel(board.next?.serviceException, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDayNames(board.next?.serviceDays)?.let { names ->
        Text(
            stringResource(R.string.service_days, names),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDates(board.next?.serviceStartDate, board.next?.serviceEndDate)?.let { dates ->
        Text(
            stringResource(R.string.service_dates, dates.first, dates.second),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDateList(board.next?.addedServiceDates)?.let { dates ->
        Text(
            stringResource(R.string.service_added_dates, dates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDateList(board.next?.removedServiceDates)?.let { dates ->
        Text(
            stringResource(R.string.service_removed_dates, dates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (board.next?.serviceExceptionsTruncated == true) { // pragma: allowlist secret
        Text(
            stringResource(R.string.service_exceptions_truncated),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedDistinctArrival(board.next?.arrivalTime, board.next?.departureTime)?.let { arrival ->
        Text(
            stringResource(R.string.arrival_differs, arrival),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedBlockIdLabel(board.next?.blockId, scheduleCopy())?.let { block ->
        Text(
            block,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedApproximateTimepointLabel(board.next?.timepoint, scheduleCopy())?.let { timepoint ->
        Text(
            timepoint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedPickupLabel(board.next?.pickupType, scheduleCopy())?.let { pickup ->
        Text(
            pickup,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    board.next?.directionId?.let { directionId ->
        Text(
            stringResource(R.string.route_direction, directionId.toString()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedStopHeadsignLabel(board.next?.stopHeadsign, scheduleCopy())?.let { stopHeadsign ->
        Text(
            stopHeadsign,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedDropOffLabel(board.next?.dropOffType, scheduleCopy())?.let { dropOff ->
        Text(
            dropOff,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedProvenanceLabel(board.next?.provenance, scheduleCopy())?.let { provenance ->
        Text(
            provenance,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedStopCodeLabel(board.stopCode, scheduleCopy())?.let { code ->
        Text(
            code,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedPlatformLabel(board.platformCode, scheduleCopy())?.let { platform ->
        Text(
            platform,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    favouriteTimeZoneLabel(board)?.let { zone ->
        Text(
            stringResource(R.string.timezone_value, zone),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    FavouriteCachedTimestamp(board)
}

@Composable
private fun FavouriteRouteDepartureCaption(board: FavouriteStopBoard?) {
    if (board == null || board.loading) {
        Text(
            stringResource(R.string.loading_departures),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    if (board.unavailable) {
        Text(
            stringResource(R.string.favourite_departure_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val next = board.next
    val line =
        if (next == null) {
            stringResource(R.string.nearby_no_remaining)
        } else {
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() } ?: next.routeShortName ?: next.routeId.substringAfterLast('/')
            val clock =
                departureBoardTimeLabel(
                    departureTime = next.departureTime,
                    scheduledDepartureTime = next.scheduledDepartureTime,
                    delaySeconds = next.delaySeconds,
                    freshness = next.freshness,
                    copy = scheduleCopy(),
                )
            val countdown =
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = next.freshness,
                        plannedDepartureAt = next.plannedDepartureAt,
                        estimatedDepartureAt = next.estimatedDepartureAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            val time = if (countdown == null) clock else "$countdown · $clock"
            stringResource(R.string.favourite_next_departure, headsign, time, publishedFreshnessLabel(next.freshness, scheduleCopy()))
        }
    board.next?.routeShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { shortName ->
        RouteBadge(
            label = shortName,
            color = board.next?.color,
            textColor = board.next?.textColor,
        )
    }
    Text(
        line,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    publishedModeLabel(board.next?.mode, scheduleCopy())?.let { mode ->
        Text(
            stringResource(R.string.mode_named, mode),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedOvernightPlanned(board.next?.departureTime, board.next?.plannedDepartureAt)?.let { planned ->
        Text(
            stringResource(R.string.planned_named, planned),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedRouteLongName(board.next?.routeLongName)?.let { longName ->
        Text(
            longName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedAgencyName(board.next?.agencyName)?.let { agencyName ->
        Text(
            agencyName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedAgencyUrl(board.next?.agencyUrl)?.let { agencyUrl ->
        Text(
            stringResource(R.string.agency_url_value, agencyUrl),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedAgencyLang(board.next?.agencyLang)?.let { agencyLang ->
        Text(
            stringResource(R.string.agency_lang_value, agencyLang),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedTripShortName(board.next?.tripShortName)?.let { tripName ->
        Text(
            tripName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    board.next?.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
        Text(
            stringResource(R.string.trip_named, tripId),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    board.next?.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
        Text(
            routeId,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedWheelchairLabel(board.next?.wheelchairAccessible, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedBikesLabel(board.next?.bikesAllowed, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceExceptionLabel(board.next?.serviceException, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDayNames(board.next?.serviceDays)?.let { names ->
        Text(
            stringResource(R.string.service_days, names),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDates(board.next?.serviceStartDate, board.next?.serviceEndDate)?.let { dates ->
        Text(
            stringResource(R.string.service_dates, dates.first, dates.second),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDateList(board.next?.addedServiceDates)?.let { dates ->
        Text(
            stringResource(R.string.service_added_dates, dates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDateList(board.next?.removedServiceDates)?.let { dates ->
        Text(
            stringResource(R.string.service_removed_dates, dates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (board.next?.serviceExceptionsTruncated == true) { // pragma: allowlist secret
        Text(
            stringResource(R.string.service_exceptions_truncated),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedDistinctArrival(board.next?.arrivalTime, board.next?.departureTime)?.let { arrival ->
        Text(
            stringResource(R.string.arrival_differs, arrival),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedBlockIdLabel(board.next?.blockId, scheduleCopy())?.let { block ->
        Text(
            block,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedApproximateTimepointLabel(board.next?.timepoint, scheduleCopy())?.let { timepoint ->
        Text(
            timepoint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedPickupLabel(board.next?.pickupType, scheduleCopy())?.let { pickup ->
        Text(
            pickup,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    board.next?.directionId?.let { directionId ->
        Text(
            stringResource(R.string.route_direction, directionId.toString()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedStopHeadsignLabel(board.next?.stopHeadsign, scheduleCopy())?.let { stopHeadsign ->
        Text(
            stopHeadsign,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedDropOffLabel(board.next?.dropOffType, scheduleCopy())?.let { dropOff ->
        Text(
            dropOff,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedProvenanceLabel(board.next?.provenance, scheduleCopy())?.let { provenance ->
        Text(
            provenance,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedStopCodeLabel(board.stopCode, scheduleCopy())?.let { code ->
        Text(
            code,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedPlatformLabel(board.platformCode, scheduleCopy())?.let { platform ->
        Text(
            platform,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    favouriteTimeZoneLabel(board)?.let { zone ->
        Text(
            stringResource(R.string.timezone_value, zone),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    FavouriteCachedTimestamp(board)
}

@Composable
private fun favouriteStopSpokenCaption(board: FavouriteStopBoard?): String =
    favouriteSpokenCaption(board, routeStyle = false) // pragma: allowlist secret

@Composable
private fun favouriteRouteSpokenCaption(board: FavouriteStopBoard?): String =
    favouriteSpokenCaption(board, routeStyle = true) // pragma: allowlist secret

@Composable
private fun favouriteSpokenCaption(
    board: FavouriteStopBoard?,
    routeStyle: Boolean,
): String {
    if (board == null || board.loading) {
        return stringResource(R.string.loading_departures)
    }
    if (board.unavailable) {
        return stringResource(R.string.favourite_departure_unavailable)
    }
    val next = board.next
    if (next == null) {
        return listOfNotNull(
            stringResource(R.string.nearby_no_remaining),
            publishedProvenanceLabel(board.next?.provenance, scheduleCopy()),
            publishedStopCodeLabel(board.stopCode, scheduleCopy()),
            publishedPlatformLabel(board.platformCode, scheduleCopy()),
            favouriteTimeZoneLabel(board)?.let { stringResource(R.string.timezone_value, it) },
            if (board.fromCache || board.scheduleCacheStale) {
                cachedScheduleTimestampLabel(board.fetchedAtEpochMs, board.timeZone, scheduleCopy())
            } else {
                null
            },
        ).joinToString(". ")
    }
    val clock =
        departureBoardTimeLabel(
            departureTime = next.departureTime,
            scheduledDepartureTime = next.scheduledDepartureTime,
            delaySeconds = next.delaySeconds,
            freshness = next.freshness,
            copy = scheduleCopy(),
        )
    val countdown =
        departureCountdownLabel(
            departureCountdownMinutes(
                freshness = next.freshness,
                plannedDepartureAt = next.plannedDepartureAt,
                estimatedDepartureAt = next.estimatedDepartureAt,
                nowEpochMs = System.currentTimeMillis(),
            ),
            scheduleCopy(),
        )
    val time = if (countdown == null) clock else "$countdown · $clock"
    val freshness = publishedFreshnessLabel(next.freshness, scheduleCopy())
    val line =
        if (routeStyle) {
            val headsign =
                next.headsign?.takeIf { it.isNotBlank() }
                    ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
                    ?: next.routeShortName
                    ?: next.routeId.substringAfterLast('/')
            stringResource(R.string.favourite_next_departure, headsign, time, freshness)
        } else {
            val route = next.routeShortName?.takeIf { it.isNotBlank() } ?: next.routeId.substringAfterLast('/')
            val headsign = next.headsign?.takeIf { it.isNotBlank() } ?: next.stopHeadsign?.takeIf { it.isNotBlank() }
            val routeLabel = if (headsign == null) route else "$route · $headsign"
            stringResource(R.string.favourite_next_departure, routeLabel, time, freshness)
        }
    val parts = mutableListOf(line)
    publishedModeLabel(next.mode, scheduleCopy())?.let { mode ->
        parts += stringResource(R.string.mode_named, mode)
    }
    publishedOvernightPlanned(next.departureTime, next.plannedDepartureAt)?.let { planned ->
        parts += stringResource(R.string.planned_named, planned)
    }
    publishedRouteLongName(next.routeLongName)?.let { parts += it }
    publishedAgencyName(next.agencyName)?.let { parts += it }
    publishedAgencyUrl(next.agencyUrl)?.let { parts += stringResource(R.string.agency_url_value, it) }
    publishedAgencyLang(next.agencyLang)?.let { parts += stringResource(R.string.agency_lang_value, it) }
    publishedTripShortName(next.tripShortName)?.let { parts += it }
    next.tripId.trim().takeIf { it.isNotEmpty() }?.let { parts += stringResource(R.string.trip_named, it) }
    next.routeId.trim().takeIf { it.isNotEmpty() }?.let { parts += it }
    publishedWheelchairLabel(next.wheelchairAccessible, scheduleCopy())?.let { parts += it }
    publishedBikesLabel(next.bikesAllowed, scheduleCopy())?.let { parts += it }
    publishedServiceExceptionLabel(next.serviceException, scheduleCopy())?.let { parts += it }
    publishedServiceDayNames(next.serviceDays)?.let { parts += stringResource(R.string.service_days, it) }
    publishedServiceDates(next.serviceStartDate, next.serviceEndDate)?.let {
        parts += stringResource(R.string.service_dates, it.first, it.second)
    }
    publishedServiceDateList(next.addedServiceDates)?.let { parts += stringResource(R.string.service_added_dates, it) }
    publishedServiceDateList(next.removedServiceDates)?.let { parts += stringResource(R.string.service_removed_dates, it) }
    if (next.serviceExceptionsTruncated == true) { // pragma: allowlist secret
        parts += stringResource(R.string.service_exceptions_truncated)
    }
    publishedDistinctArrival(next.arrivalTime, next.departureTime)?.let {
        parts += stringResource(R.string.arrival_differs, it)
    }
    publishedBlockIdLabel(next.blockId, scheduleCopy())?.let { parts += it }
    publishedApproximateTimepointLabel(next.timepoint, scheduleCopy())?.let { parts += it }
    publishedPickupLabel(next.pickupType, scheduleCopy())?.let { parts += it }
    next.directionId?.let { parts += stringResource(R.string.route_direction, it.toString()) }
    publishedStopHeadsignLabel(next.stopHeadsign, scheduleCopy())?.let { parts += it }
    publishedDropOffLabel(next.dropOffType, scheduleCopy())?.let { parts += it }
    publishedProvenanceLabel(next.provenance, scheduleCopy())?.let { parts += it }
    publishedStopCodeLabel(board.stopCode, scheduleCopy())?.let { parts += it }
    publishedPlatformLabel(board.platformCode, scheduleCopy())?.let { parts += it }
    favouriteTimeZoneLabel(board)?.let { parts += stringResource(R.string.timezone_value, it) }
    if (board.fromCache || board.scheduleCacheStale) {
        parts += cachedScheduleTimestampLabel(board.fetchedAtEpochMs, board.timeZone, scheduleCopy())
    }
    return parts.joinToString(". ")
}

@Composable
private fun FavouriteCachedTimestamp(board: FavouriteStopBoard) {
    if (board.fromCache || board.scheduleCacheStale) {
        val timestamp = cachedScheduleTimestampLabel(board.fetchedAtEpochMs, board.timeZone, scheduleCopy())
        Text(
            timestamp,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { contentDescription = timestamp },
        )
    }
}

@Composable
private fun FavouriteDestinationRow(
    destination: FavouriteDestination,
    board: FavouriteStopBoard?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onOpenTrip: (String, String?) -> Unit,
    onOpenRoute: (String, String?) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val destA11y =
        if (destination.stopId.isNullOrBlank()) {
            listOf(
                stringResource(R.string.favourite_destination_a11y, destination.name),
                destination.destinationId,
            ).joinToString(". ")
        } else {
            listOfNotNull(
                stringResource(R.string.favourite_destination_a11y, destination.name),
                publishedTranslatedStopName(destination.name, board?.translatedStopName)?.let {
                    stringResource(R.string.translated_stop_name, it)
                },
                destination.stopId ?: destination.destinationId,
                favouriteStopSpokenCaption(board),
            ).joinToString(". ")
        }
    val moveUpA11y = stringResource(R.string.move_destination_up, destination.name)
    val moveDownA11y = stringResource(R.string.move_destination_down, destination.name)
    val removeA11y = stringResource(R.string.remove_destination_favourite, destination.name)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = destA11y },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.open_destination_stop), onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(destination.name, style = MaterialTheme.typography.titleMedium)
                publishedTranslatedStopName(destination.name, board?.translatedStopName)?.let { translated ->
                    Text(
                        stringResource(R.string.translated_stop_name, translated),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    destination.stopId ?: destination.destinationId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!destination.stopId.isNullOrBlank()) {
                    FavouriteStopDepartureCaption(board)
                    FavouriteNextDepartureActions(board, onOpenTrip, onOpenRoute)
                }
            }
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.semantics { contentDescription = moveUpA11y },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.semantics { contentDescription = moveDownA11y },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier.semantics { contentDescription = removeA11y },
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.favourite),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FavouriteRouteRow(
    route: FavouriteRoute,
    board: FavouriteStopBoard?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onOpenTrip: (String, String?) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val label = route.shortName ?: route.longName ?: route.routeId
    val routeA11y =
        listOfNotNull(
            stringResource(R.string.favourite_route_a11y, label),
            publishedTranslatedStopName(board?.next?.stopName, board?.translatedStopName)?.let {
                stringResource(R.string.translated_stop_name, it)
            },
            listOfNotNull(route.longName?.takeIf { it != label }, route.routeId).joinToString(" · ").takeIf { it.isNotBlank() },
            favouriteRouteSpokenCaption(board),
        ).joinToString(". ")
    val moveUpA11y = stringResource(R.string.move_route_up, label)
    val moveDownA11y = stringResource(R.string.move_route_down, label)
    val removeA11y = stringResource(R.string.remove_route_favourite, label)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = routeA11y },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.open_route_detail), onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                publishedTranslatedStopName(board?.next?.stopName, board?.translatedStopName)?.let { translated ->
                    Text(
                        stringResource(R.string.translated_stop_name, translated),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val subtitle =
                    listOfNotNull(route.longName?.takeIf { it != label }, route.routeId)
                        .joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FavouriteRouteDepartureCaption(board)
                FavouriteNextDepartureActions(board, onOpenTrip, null)
            }
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.semantics { contentDescription = moveUpA11y },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.semantics { contentDescription = moveDownA11y },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier.semantics { contentDescription = removeA11y },
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.favourite),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FavouriteNextDepartureActions(
    board: FavouriteStopBoard?,
    onOpenTrip: (String, String?) -> Unit,
    onOpenRoute: ((String, String?) -> Unit)?,
) {
    val next = board?.next ?: return
    val serviceDate = next.serviceDate?.trim()?.takeIf { it.isNotEmpty() }
    val tripId = next.tripId.trim()
    val routeId = next.routeId.trim()
    if (tripId.isNotEmpty()) {
        TextButton(onClick = { onOpenTrip(tripId, serviceDate) }) {
            Text(stringResource(R.string.plan_open_trip))
        }
    }
    if (onOpenRoute != null && routeId.isNotEmpty()) {
        val routeLabel = next.routeShortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId
        TextButton(onClick = { onOpenRoute(routeId, serviceDate) }) {
            Text(stringResource(R.string.trip_open_route_named, routeLabel))
        }
    }
}

