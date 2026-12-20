package com.sethlen.voynelo.ui.stop // pragma: allowlist secret

import com.sethlen.voynelo.ui.stopDepartureLine // pragma: allowlist secret
import com.sethlen.voynelo.ui.stopRouteDepartureLine // pragma: allowlist secret
import com.sethlen.voynelo.ui.searchNextOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.ui.departureOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchStopNext // pragma: allowlist secret
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopRouteHit // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopDetailScreen(
    stopId: String,
    stopName: String?,
    serviceDate: String? = null,
    onBack: () -> Unit,
    onOpenDepartures: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StopDetailViewModel = koinViewModel(parameters = { parametersOf(stopId, serviceDate) }),
) {
    val state by viewModel.state.collectAsState()
    val backDescription = stringResource(R.string.action_back)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is StopDetailUiState.Content -> ui.stop.name
                            else -> stopName ?: stringResource(R.string.stop_title)
                        },
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = backDescription },
                    ) { Text(stringResource(R.string.action_back)) }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            StopDetailUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.loading_stop),
                    modifier = Modifier.padding(padding),
                )
            is StopDetailUiState.Error ->
                Column(modifier = Modifier.padding(padding)) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_stop),
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is StopDetailUiState.Content ->
                StopDetailContent(
                    stop = ui.stop,
                    destinationFavourite = ui.destinationFavourite,
                    loadingMoreRoutes = ui.loadingMoreRoutes,
                    fromCache = ui.fromCache,
                    scheduleCacheStale = ui.scheduleCacheStale,
                    fetchedAtEpochMs = ui.fetchedAtEpochMs,
                    nextDeparture = ui.nextDeparture,
                    serviceDate = ui.departureServiceDate,
                    boardDepartures = ui.boardDepartures,
                    boardComplete = ui.boardComplete,
                    onOpenDepartures = onOpenDepartures,
                    onOpenRoute = onOpenRoute,
                    onToggleDestination = viewModel::toggleDestination,
                    onLoadMoreRoutes = viewModel::loadMoreRoutes,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun StopDetailContent(
    stop: StopDetail,
    destinationFavourite: Boolean,
    loadingMoreRoutes: Boolean,
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    nextDeparture: SearchStopNext,
    serviceDate: String?,
    boardDepartures: List<ScheduledDeparture>,
    boardComplete: Boolean,
    onOpenDepartures: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    onToggleDestination: () -> Unit,
    onLoadMoreRoutes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        CachedStopHonesty(fromCache, scheduleCacheStale, fetchedAtEpochMs, stop.timeZone)
        Text(stop.name, style = MaterialTheme.typography.headlineSmall)
        publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let { translated ->
            Text(
                stringResource(R.string.translated_stop_name, translated),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Text(
            stop.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        stop.externalId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_external_id_value, it), style = MaterialTheme.typography.bodySmall)
        }
        stop.providerId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_provider_value, it), style = MaterialTheme.typography.bodySmall)
        }
        stop.feedId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_feed_value, it), style = MaterialTheme.typography.bodySmall)
        }
        stop.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_snapshot_value, it), style = MaterialTheme.typography.bodySmall)
        }
        stop.stopCode?.takeIf { it.isNotBlank() }?.let {
            Text(stringResource(R.string.stop_code_value, it), modifier = Modifier.padding(top = 12.dp))
        }
        stop.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
        }
        Text(stringResource(R.string.location_type_value, locationTypeLabel(stop.locationType)), modifier = Modifier.padding(top = 12.dp))
        stop.parentStation?.takeIf { it.isNotBlank() }?.let {
            Text(stringResource(R.string.parent_station_value, it))
        }
        val mapCoordinate = publishedStopCoordinate(stop.lat, stop.lon)
        if (mapCoordinate != null) {
            Text(stringResource(R.string.coordinates_value, mapCoordinate.first.toString(), mapCoordinate.second.toString()))
            val mapsReady = MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true
            if (mapsReady) {
                StopLocationMap(
                    name = stop.name,
                    lat = mapCoordinate.first,
                    lon = mapCoordinate.second,
                    modifier = Modifier.fillMaxWidth().height(180.dp).padding(top = 8.dp),
                )
                Text(
                    stringResource(R.string.stop_map_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                Text(
                    stringResource(R.string.stop_maps_key),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            Text(stringResource(R.string.stop_coords_missing))
        }
        stop.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
            Text(stringResource(R.string.timezone_value, zone))
        }
        val platform = stop.platformCode?.trim().orEmpty()
        if (platform.isNotEmpty()) {
            Text(stringResource(R.string.platform_value, platform))
        } else {
            Text(stringResource(R.string.stop_platform_missing))
        }
        if (publishedStopCoordinate(stop.lat, stop.lon) != null) {
            val destinationA11y =
                if (destinationFavourite) {
                    stringResource(R.string.remove_destination_named, stop.name)
                } else {
                    stringResource(R.string.save_destination_named, stop.name)
                }
            TextButton(
                onClick = onToggleDestination,
                modifier = Modifier.semantics { contentDescription = destinationA11y },
            ) {
                Text(if (destinationFavourite) stringResource(R.string.stop_remove_destination) else stringResource(R.string.stop_save_destination))
            }
        }
        stopDepartureLine(nextDeparture, serviceDate)?.let { nextLine ->
            Text(
                nextLine,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        val nextReady = (nextDeparture as? SearchStopNext.Ready)?.next
        nextReady?.tripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
            Text(
                stringResource(R.string.trip_named, tripId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        nextReady?.routeId?.trim()?.takeIf { it.isNotEmpty() }?.let { routeId ->
            Text(
                routeId,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        searchNextOvernightPlanned(nextDeparture)?.let { planned ->
            Text(
                stringResource(R.string.planned_named, planned),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val boardA11y = stringResource(R.string.open_departure_board, stop.name)
        TextButton(
            onClick = { onOpenDepartures(stop.id, stop.name) },
            modifier =
                Modifier
                    .padding(top = 8.dp)
                    .semantics { contentDescription = boardA11y },
        ) {
            Text(stringResource(R.string.departure_board))
        }
        Text(
            stringResource(R.string.routes_serving_stop),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() },
        )
        if (stop.routes.isEmpty()) {
            Text(
                stringResource(R.string.no_routes_at_stop),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            stop.routes.forEach { route ->
                val routeDeparture = boardDepartures.firstOrNull { it.routeId == route.id }
                RouteRow(
                    route = route,
                    nextLine =
                        stopRouteDepartureLine(
                            state = nextDeparture,
                            departure = routeDeparture,
                            serviceDate = serviceDate,
                            boardComplete = boardComplete,
                        ),
                    nextTripId = routeDeparture?.tripId,
                    overnightPlanned = departureOvernightPlanned(routeDeparture),
                    onOpenRoute = onOpenRoute,
                )
            }
        }
        if (stop.routesTruncated) {
            Text(
                stringResource(R.string.routes_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            TextButton(
                onClick = onLoadMoreRoutes,
                enabled = !loadingMoreRoutes,
            ) {
                Text(stringResource(R.string.stop_routes_load_more))
            }
        }
        Text(
            stringResource(R.string.schedule_snapshot_no_tracking),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun RouteRow(
    route: StopRouteHit,
    nextLine: String?,
    nextTripId: String?,
    overnightPlanned: String?,
    onOpenRoute: (routeId: String) -> Unit,
) {
    val title =
        listOfNotNull(route.shortName, route.longName)
            .joinToString(" — ")
            .ifBlank { route.id }
    val routeA11y = stringResource(R.string.search_route_mode_a11y, title, publishedModeLabel(route.mode, scheduleCopy()) ?: stringResource(R.string.mode_unknown_lower))
    val spoken =
        listOfNotNull(
            routeA11y,
            nextLine,
            nextTripId?.trim()?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.trip_named, it) },
            overnightPlanned?.let { stringResource(R.string.planned_named, it) },
            publishedModeLabel(route.mode, scheduleCopy()) ?: stringResource(R.string.mode_unknown),
            publishedAgencyName(route.agencyName),
            publishedAgencyUrl(route.agencyUrl)?.let { stringResource(R.string.agency_url_value, it) },
            publishedAgencyLang(route.agencyLang)?.let { stringResource(R.string.agency_lang_value, it) },
            route.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.timezone_value, it) },
            route.id,
            route.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                stringResource(R.string.label_external_id_value, it)
            },
            route.providerId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                stringResource(R.string.label_provider_value, it)
            },
            route.feedId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                stringResource(R.string.label_feed_value, it)
            },
        ).joinToString(". ")
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.open_route_short)) { onOpenRoute(route.id) }
                .padding(vertical = 8.dp)
                .semantics { contentDescription = spoken },
    ) {
        RouteBadge(
            label = route.shortName ?: route.longName ?: route.id,
            color = route.color,
            textColor = route.textColor,
        )
        Text(title, style = MaterialTheme.typography.titleSmall)
        nextLine?.let { line ->
            Text(
                line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        nextTripId?.trim()?.takeIf { it.isNotEmpty() }?.let { tripId ->
            Text(
                stringResource(R.string.trip_named, tripId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        overnightPlanned?.let { planned ->
            Text(
                stringResource(R.string.planned_named, planned),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            publishedModeLabel(route.mode, scheduleCopy()) ?: stringResource(R.string.mode_unknown),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        publishedAgencyName(route.agencyName)?.let { agencyName ->
            Text(
                agencyName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyUrl(route.agencyUrl)?.let { agencyUrl ->
            Text(
                stringResource(R.string.agency_url_value, agencyUrl),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyLang(route.agencyLang)?.let { agencyLang ->
            Text(
                stringResource(R.string.agency_lang_value, agencyLang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        route.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
            Text(
                stringResource(R.string.timezone_value, zone),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            route.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        route.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
            Text(
                stringResource(R.string.label_external_id_value, externalId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        route.providerId?.trim()?.takeIf { it.isNotEmpty() }?.let { providerId ->
            Text(
                stringResource(R.string.label_provider_value, providerId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        route.feedId?.trim()?.takeIf { it.isNotEmpty() }?.let { feedId ->
            Text(
                stringResource(R.string.label_feed_value, feedId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CachedStopHonesty(
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    timeZone: String?,
) {
    if (!fromCache && !scheduleCacheStale) return
    if (scheduleCacheStale) {
        OfflineBanner(message = stringResource(R.string.stop_cache_stale))
    } else {
        OfflineBanner(message = stringResource(R.string.stop_cache_shown))
    }
    val stopFetched = stringResource(R.string.stop_cache_fetched_at)
    val timestamp =
        cachedScheduleTimestampLabel(
            fetchedAtEpochMs,
            timeZone,
            scheduleCopy().copy(cacheFetched = { formatted, zone -> stopFetched.format(formatted, zone) }),
        )
    Text(
        timestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun locationTypeLabel(locationType: Int): String =
    when (locationType) {
        0 -> stringResource(R.string.stop_type_stop)
        1 -> stringResource(R.string.stop_type_station)
        2 -> stringResource(R.string.stop_type_entrance)
        3 -> stringResource(R.string.stop_type_node)
        4 -> stringResource(R.string.stop_type_boarding)
        else -> stringResource(R.string.stop_type_other, locationType)
    }
