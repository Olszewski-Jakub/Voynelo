package com.sethlen.voynelo.ui.trip // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedShapeDistanceText // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBlockIdLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedWheelchairLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedBikesLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceExceptionLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDayNames // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDates // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedServiceDateList // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDistinctArrival // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedApproximateTimepointLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteShapeMap // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(
    tripId: String,
    onBack: () -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    modifier: Modifier = Modifier,
    serviceDate: String? = null,
    viewModel: TripDetailViewModel = koinViewModel(parameters = { parametersOf(tripId, serviceDate) }),
) {
    val state by viewModel.state.collectAsState()
    val tripDate by viewModel.tripDate.collectAsState()
    val dateError by viewModel.dateError.collectAsState()
    val backDescription = stringResource(R.string.action_back)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is TripDetailUiState.Content ->
                                ui.trip.routeShortName ?: ui.trip.headsign ?: stringResource(R.string.trip_title)
                            else -> stringResource(R.string.trip_title)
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
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TripDateControls(
                tripDate = tripDate,
                dateError = dateError,
                onDateChange = viewModel::setTripDate,
                onShowDate = viewModel::showTripDate,
                onShowCurrent = viewModel::showCurrentDate,
            )
            when (val ui = state) {
                TripDetailUiState.Loading ->
                    LoadingView(
                        message = stringResource(R.string.loading_trip),
                        modifier = Modifier.fillMaxSize(),
                    )
                is TripDetailUiState.Error ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (ui.offline) OfflineBanner()
                        ErrorView(
                            title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_trip),
                            message = ui.error.toUserMessage(),
                            onRetry = viewModel::refresh,
                        )
                    }
                is TripDetailUiState.Content ->
                    TripDetailContent(
                        trip = ui.trip,
                        loadingMoreStops = ui.loadingMoreStops,
                        loadingMoreShape = ui.loadingMoreShape,
                        fromCache = ui.fromCache,
                        scheduleCacheStale = ui.scheduleCacheStale,
                        fetchedAtEpochMs = ui.fetchedAtEpochMs,
                        onOpenStop = onOpenStop,
                        onOpenRoute = onOpenRoute,
                        onLoadMoreStops = viewModel::loadMoreStops,
                        onLoadMoreShape = viewModel::loadMoreShape,
                    )
            }
        }
    }
}

@Composable
private fun CachedTripHonesty(
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    timeZone: String?,
) {
    if (!fromCache && !scheduleCacheStale) return
    if (scheduleCacheStale) {
        OfflineBanner(message = stringResource(R.string.trip_cache_stale))
    } else {
        OfflineBanner(message = stringResource(R.string.trip_cache_shown))
    }
    val tripFetched = stringResource(R.string.trip_cache_fetched_at)
    val timestamp =
        cachedScheduleTimestampLabel(
            fetchedAtEpochMs,
            timeZone,
            scheduleCopy().copy(cacheFetched = { formatted, zone -> tripFetched.format(formatted, zone) }),
        )
    Text(
        timestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun TripDateControls(
    tripDate: String,
    dateError: String?,
    onDateChange: (String) -> Unit,
    onShowDate: () -> Unit,
    onShowCurrent: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = tripDate,
            onValueChange = onDateChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.trip_date_label)) },
            supportingText = {
                Text(dateError?.let { localizedKnownCopy(it) } ?: stringResource(R.string.trip_date_help))
            },
            isError = dateError != null,
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onShowDate) {
                Text(stringResource(R.string.trip_show_date))
            }
            TextButton(onClick = onShowCurrent) {
                Text(stringResource(R.string.trip_current_date))
            }
        }
    }
}

@Composable
private fun TripDetailContent(
    trip: TripDetail,
    loadingMoreStops: Boolean,
    loadingMoreShape: Boolean,
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    onLoadMoreStops: () -> Unit,
    onLoadMoreShape: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapsReady = MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true
    Column(
        modifier =
            modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        CachedTripHonesty(fromCache, scheduleCacheStale, fetchedAtEpochMs, trip.timeZone)
        RouteBadge(
            label = trip.routeShortName ?: trip.routeId,
            color = trip.color,
            textColor = trip.textColor,
        )
        Text(
            listOfNotNull(trip.routeShortName, trip.headsign).joinToString(" · ").ifBlank { trip.externalId },
            style = MaterialTheme.typography.headlineSmall,
        )
        trip.routeLongName?.trim()?.takeIf { it.isNotEmpty() }?.let { longName ->
            Text(
                longName,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        publishedAgencyName(trip.agencyName)?.let { agencyName ->
            Text(
                agencyName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyUrl(trip.agencyUrl)?.let { agencyUrl ->
            Text(
                stringResource(R.string.agency_url_value, agencyUrl),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyLang(trip.agencyLang)?.let { agencyLang ->
            Text(
                stringResource(R.string.agency_lang_value, agencyLang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trip.tripShortName?.trim()?.takeIf { it.isNotEmpty() }?.let { tripName ->
            Text(
                tripName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedBlockIdLabel(trip.blockId, scheduleCopy())?.let { block ->
            Text(
                block,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedWheelchairLabel(trip.wheelchairAccessible, scheduleCopy())?.let { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedBikesLabel(trip.bikesAllowed, scheduleCopy())?.let { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceExceptionLabel(trip.serviceException, scheduleCopy())?.let { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDayNames(trip.serviceDays)?.let { names ->
            Text(
                stringResource(R.string.service_days, names),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDates(trip.serviceStartDate, trip.serviceEndDate)?.let { dates ->
            Text(
                stringResource(R.string.service_dates, dates.first, dates.second),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDateList(trip.addedServiceDates)?.let { dates ->
            Text(
                stringResource(R.string.service_added_dates, dates),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDateList(trip.removedServiceDates)?.let { dates ->
            Text(
                stringResource(R.string.service_removed_dates, dates),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trip.serviceExceptionsTruncated == true) { // pragma: allowlist secret
            Text(
                stringResource(R.string.service_exceptions_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            trip.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        trip.externalId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_external_id_value, it), style = MaterialTheme.typography.bodySmall)
        }
        trip.providerId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_provider_value, it), style = MaterialTheme.typography.bodySmall)
        }
        trip.feedId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_feed_value, it), style = MaterialTheme.typography.bodySmall)
        }
        trip.snapshotId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_snapshot_value, it), style = MaterialTheme.typography.bodySmall)
        }
        trip.shapeId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_shape_id_value, it), style = MaterialTheme.typography.bodySmall)
        }
        trip.routeId.trim().takeIf { it.isNotEmpty() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
        trip.routeExternalId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.label_external_id_value, it), style = MaterialTheme.typography.bodySmall)
        }
        Text(stringResource(R.string.service_named, trip.serviceId, trip.timeZone), modifier = Modifier.padding(top = 12.dp))
        Text(
            publishedModeLabel(trip.mode, scheduleCopy())?.let { stringResource(R.string.mode_named, it) } ?: stringResource(R.string.mode_unknown),
            style = MaterialTheme.typography.bodyMedium,
        )
        trip.serviceDate?.let {
            Text(stringResource(R.string.service_date_named, it), style = MaterialTheme.typography.bodySmall)
        }
        trip.directionId?.let { directionId ->
            Text(
                stringResource(R.string.route_direction, directionId.toString()),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TextButton(onClick = { onOpenRoute(trip.routeId, trip.serviceDate) }) {
            Text(stringResource(R.string.trip_open_route_named, trip.routeShortName ?: trip.routeId))
        }
        if (trip.shape.size >= 2) {
            if (mapsReady) {
                val mapStops =
                    trip.stopTimes.map {
                        com.sethlen.voynelo.shared.domain.RouteStopCall( // pragma: allowlist secret
                            id = it.id,
                            externalId = it.externalId,
                            name = it.name,
                            lat = it.lat,
                            lon = it.lon,
                            stopSequence = it.stopSequence,
                        )
                    }
                var selectedStopId by remember(trip.id, trip.serviceDate) { mutableStateOf<String?>(null) }
                val selectedStop = mapStops.firstOrNull { it.id == selectedStopId }
                RouteShapeMap(
                    shape = trip.shape,
                    color = trip.color,
                    stops = mapStops,
                    modifier = Modifier.fillMaxWidth().height(220.dp).padding(top = 8.dp),
                    onStopClick = { selectedStopId = it },
                )
                if (selectedStop != null) {
                    Text(
                        selectedStop.name,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    selectedStop.id.trim().takeIf { it.isNotEmpty() }?.let { stopId ->
                        TextButton(onClick = { onOpenStop(stopId, selectedStop.name, trip.serviceDate) }) {
                            Text(stringResource(R.string.map_open_stop))
                        }
                    }
                    TextButton(onClick = { selectedStopId = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            } else {
                Text(
                    stringResource(R.string.trip_maps_key, trip.shape.size),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            publishedShapeDistanceText(trip.shape.lastOrNull()?.shapeDistTraveled)?.let { distance ->
                Text(
                    stringResource(
                        if (trip.shapeTruncated) R.string.shape_distance_partial else R.string.shape_distance,
                        distance,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (trip.shapeTruncated) {
                Text(stringResource(R.string.shape_truncated), style = MaterialTheme.typography.bodySmall)
                TextButton(
                    onClick = onLoadMoreShape,
                    enabled = !loadingMoreShape,
                ) {
                    Text(stringResource(R.string.shape_load_more))
                }
            }
        } else {
            Text(
                stringResource(R.string.shape_missing),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (trip.stopTimesTruncated) {
            Text(
                stringResource(R.string.stop_times_truncated),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
            TextButton(
                onClick = onLoadMoreStops,
                enabled = !loadingMoreStops,
            ) {
                Text(stringResource(R.string.trip_stops_load_more))
            }
        }
        trip.stopTimes.forEach { stop ->
            val time = stop.departureTime ?: stop.arrivalTime ?: "—"
            val planned = stop.plannedDepartureAt ?: stop.plannedArrivalAt
            val estimated = stop.estimatedDepartureAt ?: stop.estimatedArrivalAt
            val cancelled = stop.freshness == "CANCELLED" || trip.freshness == "CANCELLED"
            Column(
                modifier =
                    Modifier
                        .padding(top = 8.dp)
                        .clickable { onOpenStop(stop.id, stop.name, trip.serviceDate) },
            ) {
                Text(
                    if (planned.isNullOrBlank()) {
                        "${stop.stopSequence}. ${stop.name}  $time"
                    } else {
                        "${stop.stopSequence}. ${stop.name}  $time · $planned"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!cancelled) {
                    departureCountdownLabel(
                        departureCountdownMinutes(
                            freshness = stop.freshness ?: trip.freshness,
                            plannedDepartureAt = stop.plannedDepartureAt ?: stop.plannedArrivalAt,
                            estimatedDepartureAt = stop.estimatedDepartureAt ?: stop.estimatedArrivalAt,
                            nowEpochMs = System.currentTimeMillis(),
                        ),
                        scheduleCopy(),
                    )?.let { countdown ->
                        Text(
                            countdown,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                publishedDistinctArrival(stop.arrivalTime, stop.departureTime)?.let { arrival ->
                    Text(
                        stringResource(R.string.arrival_differs, arrival),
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
                stop.id.trim().takeIf { it.isNotEmpty() }?.let { stopId ->
                    Text(
                        stopId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                stop.externalId.trim().takeIf { it.isNotEmpty() }?.let { externalId ->
                    Text(
                        stringResource(R.string.label_external_id_value, externalId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                publishedStopHeadsignLabel(stop.stopHeadsign, scheduleCopy())?.let { headsign ->
                    Text(
                        headsign,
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
                stop.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
                    Text(
                        stringResource(R.string.timezone_value, zone),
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
                if (cancelled) {
                    Text(
                        stringResource(R.string.trip_stop_cancelled),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (!estimated.isNullOrBlank()) {
                    Text(
                        stringResource(R.string.estimated_named, estimated),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    stop.delaySeconds?.let { delay ->
                        Text(
                            stringResource(R.string.trip_stop_delay, delay),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(
                when {
                    trip.operatesOnServiceDate == false -> R.string.trip_not_operating // pragma: allowlist secret
                    trip.freshness == "LIVE_OPERATOR" -> R.string.trip_updates_live
                    trip.freshness == "CANCELLED" -> R.string.trip_updates_cancelled
                    trip.freshness == "STALE" -> R.string.trip_updates_stale
                    else -> R.string.trip_updates_scheduled
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
        publishedProvenanceLabel(trip.provenance, scheduleCopy())?.let { provenance ->
            Text(
                provenance,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        trip.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
            Text(
                stringResource(
                    R.string.source_received,
                    source,
                    trip.receivedAt?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.freshness_unknown).lowercase(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
