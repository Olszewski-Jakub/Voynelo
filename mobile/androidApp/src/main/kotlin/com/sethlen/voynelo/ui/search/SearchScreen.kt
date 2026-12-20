package com.sethlen.voynelo.ui.search // pragma: allowlist secret

import com.sethlen.voynelo.ui.searchNextDepartureLine // pragma: allowlist secret
import com.sethlen.voynelo.ui.searchRouteNextDepartureLine // pragma: allowlist secret
import com.sethlen.voynelo.ui.searchNextOvernightPlanned // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.searchCacheTimeZone // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsState()
    val state by viewModel.state.collectAsState()
    var selectedStopId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_search), modifier = Modifier.semantics { heading() }) }) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.search_field_label)) },
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                singleLine = true,
            )
            when (val ui = state) {
                SearchUiState.Idle ->
                    Text(
                        stringResource(R.string.search_idle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                SearchUiState.Loading ->
                    LoadingView(message = stringResource(R.string.search_loading), modifier = Modifier.padding(top = 24.dp))
                is SearchUiState.Empty ->
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        CachedSearchHonesty(
                            fromCache = ui.fromCache,
                            scheduleCacheStale = ui.scheduleCacheStale,
                            fetchedAtEpochMs = ui.fetchedAtEpochMs,
                        )
                        EmptyView(
                            title = stringResource(R.string.search_no_matches),
                            body = stringResource(R.string.search_empty_body, ui.query),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                is SearchUiState.Error ->
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        if (ui.offline) OfflineBanner()
                        ErrorView(
                            title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.search_failed),
                            message = ui.error.toUserMessage(),
                            onRetry = { viewModel.onQueryChange(query) },
                        )
                    }
                is SearchUiState.Content ->
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (ui.fromCache || ui.scheduleCacheStale) {
                            item {
                                CachedSearchHonesty(
                                    fromCache = ui.fromCache,
                                    scheduleCacheStale = ui.scheduleCacheStale,
                                    fetchedAtEpochMs = ui.fetchedAtEpochMs,
                                    timeZone = searchCacheTimeZone(ui.result),
                                )
                            }
                        }
                        val providerIds =
                            ui.result.stops.map { it.providerId } + ui.result.routes.map { it.providerId }
                        ScheduleHonesty.scheduleSourceNote(providerIds)?.let { note ->
                            item {
                                Text(
                                    localizedKnownCopy(note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ui.result.routes.size > SearchViewModel.MAX_SEARCH_NEXT_DEPARTURES) {
                            item {
                                Text(
                                    stringResource(R.string.search_next_routes_capped),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ui.result.stops.size > SearchViewModel.MAX_SEARCH_NEXT_DEPARTURES) {
                            item {
                                Text(
                                    stringResource(R.string.search_next_departures_capped),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ui.result.stopsTruncated) {
                            item {
                                Text(
                                    stringResource(R.string.search_stops_truncated),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ui.result.routesTruncated) {
                            item {
                                Text(
                                    stringResource(R.string.search_routes_truncated),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ui.result.stopsTruncated || ui.result.routesTruncated) {
                            item {
                                TextButton(
                                    onClick = viewModel::loadMore,
                                    enabled = !ui.loadingMore,
                                ) {
                                    Text(
                                        stringResource(
                                            if (ui.loadingMore) R.string.search_loading else R.string.search_load_more,
                                        ),
                                    )
                                }
                            }
                        }
                        if (ui.result.stops.isNotEmpty()) {
                            item {
                                Text(stringResource(R.string.section_stops), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            }
                            val searchMarkers = searchStopMarkers(ui.result.stops)
                            if (searchMarkers.isNotEmpty()) {
                                item {
                                    val mapsReady = com.sethlen.voynelo.data.map.MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true // pragma: allowlist secret
                                    if (mapsReady) {
                                        val selectedStop = searchMarkers.firstOrNull { it.id == selectedStopId }
                                        SearchStopsMap(
                                            markers = searchMarkers,
                                            modifier = Modifier.fillMaxWidth().height(220.dp),
                                            onStopClick = { selectedStopId = it },
                                        )
                                        Text(
                                            stringResource(R.string.search_map_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (selectedStop != null) {
                                            Text(selectedStop.name, style = MaterialTheme.typography.titleSmall)
                                            TextButton(onClick = { onOpenStop(selectedStop.id, selectedStop.name) }) {
                                                Text(stringResource(R.string.map_open_stop))
                                            }
                                            TextButton(onClick = { selectedStopId = null }) {
                                                Text(stringResource(R.string.action_close))
                                            }
                                        }
                                    } else {
                                        Text(
                                            stringResource(R.string.search_maps_key, searchMarkers.size),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            items(ui.result.stops, key = { "s-${it.id}" }) { stop ->
                                val nextState = ui.nextDepartures[stop.id]
                                val nextLine = searchNextDepartureLine(nextState)
                                val nextDeparture = (nextState as? SearchStopNext.Ready)?.next
                                val nextTripId = nextDeparture?.tripId?.trim()?.takeIf { it.isNotEmpty() }
                                val nextRouteId = nextDeparture?.routeId?.trim()?.takeIf { it.isNotEmpty() }
                                val plannedLine =
                                    searchNextOvernightPlanned(nextState)?.let {
                                        stringResource(R.string.planned_named, it)
                                    }
                                val cacheLine =
                                    (nextState as? SearchStopNext.Ready)?.takeIf { it.fromCache && it.fetchedAtEpochMs > 0L }?.let { ready ->
                                        stringResource(
                                            R.string.search_next_cached,
                                            cachedScheduleTimestampLabel(ready.fetchedAtEpochMs, ready.timeZone, scheduleCopy()),
                                        )
                                    }
                                val stopDescription =
                                    listOfNotNull(
                                        stringResource(R.string.search_stop_a11y, stop.name),
                                        nextLine,
                                        nextTripId?.let { stringResource(R.string.trip_named, it) },
                                        nextRouteId,
                                        plannedLine,
                                        cacheLine,
                                        publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let {
                                            stringResource(R.string.translated_stop_name, it)
                                        },
                                        publishedStopCodeLabel(stop.stopCode, scheduleCopy()),
                                        publishedPlatformLabel(stop.platformCode, scheduleCopy()),
                                        stop.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.timezone_value, it)
                                        },
                                        stop.id,
                                        stop.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_external_id_value, it)
                                        },
                                        stop.providerId.trim().takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_provider_value, it)
                                        },
                                        stop.feedId.trim().takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_feed_value, it)
                                        },
                                        stop.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_snapshot_value, it)
                                        },
                                    ).joinToString(". ")
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(onClickLabel = stringResource(R.string.open_stop_details)) { onOpenStop(stop.id, stop.name) }
                                            .semantics { contentDescription = stopDescription },
                                ) {
                                    Text(stop.name, style = MaterialTheme.typography.titleSmall)
                                    if (nextLine != null) {
                                        Text(
                                            nextLine,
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
                                    searchNextOvernightPlanned(nextState)?.let { planned ->
                                        Text(
                                            stringResource(R.string.planned_named, planned),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    val ready = nextState as? SearchStopNext.Ready
                                    if (ready?.fromCache == true && ready.fetchedAtEpochMs > 0L) {
                                        cachedScheduleTimestampLabel(ready.fetchedAtEpochMs, ready.timeZone, scheduleCopy()).let { stamp ->
                                            Text(
                                                stringResource(R.string.search_next_cached, stamp),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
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
                                    Text(
                                        stop.id,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    stop.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
                                        Text(
                                            stringResource(R.string.label_external_id_value, externalId),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    stop.providerId.trim().takeIf { it.isNotEmpty() }?.let { providerId ->
                                        Text(
                                            stringResource(R.string.label_provider_value, providerId),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    stop.feedId.trim().takeIf { it.isNotEmpty() }?.let { feedId ->
                                        Text(
                                            stringResource(R.string.label_feed_value, feedId),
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
                                }
                            }
                        }
                        if (ui.result.routes.isNotEmpty()) {
                            item {
                                Text(stringResource(R.string.section_routes), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            }
                            items(ui.result.routes, key = { "r-${it.id}" }) { route ->
                                val label =
                                    listOfNotNull(route.shortName, route.longName)
                                        .joinToString(" — ")
                                        .ifBlank { route.id }
                                val nextState = ui.nextRouteDepartures[route.id]
                                val nextLine = searchRouteNextDepartureLine(nextState)
                                val nextDeparture = (nextState as? SearchStopNext.Ready)?.next
                                val nextTripId = nextDeparture?.tripId?.trim()?.takeIf { it.isNotEmpty() }
                                val nextRouteId = nextDeparture?.routeId?.trim()?.takeIf { it.isNotEmpty() }
                                val plannedLine =
                                    searchNextOvernightPlanned(nextState)?.let {
                                        stringResource(R.string.planned_named, it)
                                    }
                                val routeCacheLine =
                                    (nextState as? SearchStopNext.Ready)?.takeIf { it.fromCache && it.fetchedAtEpochMs > 0L }?.let { ready ->
                                        stringResource(
                                            R.string.search_next_cached,
                                            cachedScheduleTimestampLabel(ready.fetchedAtEpochMs, ready.timeZone, scheduleCopy()),
                                        )
                                    }
                                val routeDescription =
                                    listOfNotNull(
                                        stringResource(R.string.search_route_a11y, label),
                                        nextLine,
                                        nextTripId?.let { stringResource(R.string.trip_named, it) },
                                        nextRouteId,
                                        plannedLine,
                                        routeCacheLine,
                                        "${publishedModeLabel(route.mode, scheduleCopy()) ?: stringResource(R.string.mode_unknown_lower)} · ${route.id}",
                                        route.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_external_id_value, it)
                                        },
                                        publishedAgencyName(route.agencyName),
                                        publishedAgencyUrl(route.agencyUrl)?.let { stringResource(R.string.agency_url_value, it) },
                                        publishedAgencyLang(route.agencyLang)?.let { stringResource(R.string.agency_lang_value, it) },
                                        route.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.timezone_value, it)
                                        },
                                        route.providerId.trim().takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_provider_value, it)
                                        },
                                        route.feedId.trim().takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_feed_value, it)
                                        },
                                        route.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                            stringResource(R.string.label_snapshot_value, it)
                                        },
                                    ).joinToString(". ")
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(onClickLabel = stringResource(R.string.open_route_detail)) { onOpenRoute(route.id) }
                                            .semantics { contentDescription = routeDescription },
                                ) {
                                    RouteBadge(
                                        label = route.shortName ?: route.longName ?: route.id,
                                        color = route.color,
                                        textColor = route.textColor,
                                    )
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    if (nextLine != null) {
                                        Text(
                                            nextLine,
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
                                    searchNextOvernightPlanned(nextState)?.let { planned ->
                                        Text(
                                            stringResource(R.string.planned_named, planned),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    val ready = nextState as? SearchStopNext.Ready
                                    if (ready?.fromCache == true && ready.fetchedAtEpochMs > 0L) {
                                        cachedScheduleTimestampLabel(ready.fetchedAtEpochMs, ready.timeZone, scheduleCopy()).let { stamp ->
                                            Text(
                                                stringResource(R.string.search_next_cached, stamp),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        "${publishedModeLabel(route.mode, scheduleCopy()) ?: stringResource(R.string.mode_unknown_lower)} · ${route.id}",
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
                                    route.providerId.trim().takeIf { it.isNotEmpty() }?.let { providerId ->
                                        Text(
                                            stringResource(R.string.label_provider_value, providerId),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    route.feedId.trim().takeIf { it.isNotEmpty() }?.let { feedId ->
                                        Text(
                                            stringResource(R.string.label_feed_value, feedId),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    route.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let { snapshotId ->
                                        Text(
                                            stringResource(R.string.label_snapshot_value, snapshotId),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun CachedSearchHonesty(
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
    val timestamp =
        cachedScheduleTimestampLabel(
            fetchedAtEpochMs,
            timeZone,
            scheduleCopy().copy(cacheFetched = { formatted, zone -> searchFetched.format(formatted, zone) }),
        )
    Text(
        timestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}
