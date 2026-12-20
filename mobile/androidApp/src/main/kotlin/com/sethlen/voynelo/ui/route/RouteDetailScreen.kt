package com.sethlen.voynelo.ui.route // pragma: allowlist secret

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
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
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDirection // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureBoardTimeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureInstantCaption // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedShapeDistanceText // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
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
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.catalogLabel // pragma: allowlist secret
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(
    routeId: String,
    onBack: () -> Unit,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    modifier: Modifier = Modifier,
    serviceDate: String? = null,
    viewModel: RouteDetailViewModel = koinViewModel(parameters = { parametersOf(routeId, serviceDate) }),
) {
    val state by viewModel.state.collectAsState()
    val routeDate by viewModel.routeDate.collectAsState()
    val dateError by viewModel.dateError.collectAsState()
    val backDescription = stringResource(R.string.action_back)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is RouteDetailUiState.Content ->
                                ui.route.shortName ?: ui.route.longName ?: stringResource(R.string.label_route)
                            else -> stringResource(R.string.label_route)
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
            RouteDateControls(
                routeDate = routeDate,
                dateError = dateError,
                onDateChange = viewModel::setRouteDate,
                onShowDate = viewModel::showRouteDate,
                onShowCurrent = viewModel::showCurrentDate,
            )
        when (val ui = state) {
            RouteDetailUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.loading_route),
                    modifier = Modifier.fillMaxSize(),
                )
            is RouteDetailUiState.Error ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_route),
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is RouteDetailUiState.Content -> {
                val route = ui.route
                Column(
                    modifier =
                        Modifier
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    CachedRouteHonesty(
                        fromCache = ui.routeFromCache,
                        scheduleCacheStale = ui.routeCacheStale,
                        fetchedAtEpochMs = ui.routeFetchedAtEpochMs,
                        timeZone = route.timeZone,
                    )
                    RouteBadge(
                        label = route.shortName ?: route.externalId,
                        color = route.color,
                        textColor = route.textColor,
                    )
                    Text(
                        listOfNotNull(route.shortName, route.longName)
                            .joinToString(" — ")
                            .ifBlank { route.externalId },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        route.id,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        stringResource(R.string.label_external_id_value, route.externalId),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        stringResource(R.string.label_provider_value, route.providerId),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(R.string.label_feed_value, route.feedId),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    route.description?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
                    }
                    Text(
                        publishedModeLabel(route.mode, scheduleCopy())?.let { stringResource(R.string.route_mode_with_type, it, route.routeType) }
                            ?: stringResource(R.string.route_mode_unknown_type, route.routeType),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    publishedAgencyName(route.agencyName)?.let { agencyName ->
                        Text(agencyName)
                    }
                    publishedAgencyUrl(route.agencyUrl)?.let { agencyUrl ->
                        Text(stringResource(R.string.agency_url_value, agencyUrl))
                    }
                    publishedAgencyLang(route.agencyLang)?.let { agencyLang ->
                        Text(stringResource(R.string.agency_lang_value, agencyLang))
                    }
                    Text(stringResource(R.string.label_agency_value, route.agencyId ?: "—"))
                    Text(stringResource(R.string.label_snapshot_value, route.snapshotId))
                    route.serviceDate?.let {
                        Text(stringResource(R.string.service_date_named, it), style = MaterialTheme.typography.bodySmall)
                    }
                    route.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
                        Text(stringResource(R.string.timezone_value, zone), style = MaterialTheme.typography.bodySmall)
                    }
                    RouteTimetable(
                        timetable = ui.timetable,
                        serviceDate = route.serviceDate,
                        remainingOnly = ui.timetableRemainingOnly,
                        fromCache = ui.timetableFromCache,
                        scheduleCacheStale = ui.timetableCacheStale,
                        fetchedAtEpochMs = ui.timetableFetchedAtEpochMs,
                        onOpenTrip = onOpenTrip,
                    )
                    RoutePatterns(
                        route = route,
                        loadingMoreDirections = ui.loadingMoreDirections,
                        loadingShapeTripId = ui.loadingShapeTripId,
                        loadingStopsTripId = ui.loadingStopsTripId,
                        onOpenTrip = onOpenTrip,
                        onOpenStop = onOpenStop,
                        onLoadMoreDirections = viewModel::loadMoreDirections,
                        onLoadMoreShape = viewModel::loadMoreShape,
                        onLoadMoreStops = viewModel::loadMoreStops,
                    )
                    Text(
                        stringResource(R.string.schedule_snapshot_no_tracking),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }
        }
    }
}


@Composable
private fun CachedRouteHonesty(
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    timeZone: String?,
) {
    if (!fromCache && !scheduleCacheStale) return
    if (scheduleCacheStale) {
        OfflineBanner(message = stringResource(R.string.route_cache_stale))
    } else {
        OfflineBanner(message = stringResource(R.string.route_cache_shown))
    }
    val routeFetched = stringResource(R.string.route_cache_fetched_at)
    val timestamp =
        cachedScheduleTimestampLabel(
            fetchedAtEpochMs,
            timeZone,
            scheduleCopy().copy(cacheFetched = { formatted, zone -> routeFetched.format(formatted, zone) }),
        )
    Text(
        timestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun CachedTimetableHonesty(
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    timeZone: String?,
) {
    if (!fromCache && !scheduleCacheStale) return
    if (scheduleCacheStale) {
        OfflineBanner(message = stringResource(R.string.departures_cache_stale))
    } else {
        OfflineBanner(message = stringResource(R.string.departures_cache_shown))
    }
    val timestamp = cachedScheduleTimestampLabel(fetchedAtEpochMs, timeZone, scheduleCopy())
    Text(
        timestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun RouteTimetable(
    timetable: RouteDeparturesResponse?,
    serviceDate: String?,
    remainingOnly: Boolean,
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
) {
    Text(
        stringResource(R.string.route_timetable),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp),
    )
    CachedTimetableHonesty(fromCache, scheduleCacheStale, fetchedAtEpochMs, timetable?.timeZone)
    if (remainingOnly) {
        Text(
            stringResource(R.string.route_timetable_remaining),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    if (timetable != null) {
        val freshness = parseFreshness(timetable.freshness)
        if (freshness == FreshnessKind.STALE) {
            StaleBanner(message = stringResource(R.string.banner_stale_board))
        }
        if (freshness == FreshnessKind.CANCELLED) {
            StaleBanner(message = stringResource(R.string.departures_all_cancelled))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            FreshnessBadge(freshness)
            Text(
                stringResource(
                    R.string.departures_board_line,
                    freshness.catalogLabel(),
                    timetable.serviceDate,
                    timetable.timeZone,
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        timetable.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
            Text(
                stringResource(
                    R.string.source_received,
                    source,
                    timetable.receivedAt?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.freshness_unknown).lowercase(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        timetable.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
            Text(
                stringResource(R.string.label_external_id_value, externalId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        timetable.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let { snapshotId ->
            Text(
                stringResource(R.string.label_snapshot_value, snapshotId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        timetable.providerId?.trim()?.takeIf { it.isNotEmpty() }?.let { providerId ->
            Text(
                stringResource(R.string.label_provider_value, providerId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        timetable.feedId?.trim()?.takeIf { it.isNotEmpty() }?.let { feedId ->
            Text(
                stringResource(R.string.label_feed_value, feedId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    if (timetable == null) {
        Text(
            stringResource(R.string.route_timetable_unavailable),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp),
        )
        return
    }
    if (timetable.departures.isEmpty()) {
        Text(
            stringResource(if (remainingOnly) R.string.route_timetable_none_remaining else R.string.route_timetable_empty),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp),
        )
        return
    }
    timetable.departures.forEach { departure ->
        RouteTimetableRow(departure, serviceDate, onOpenTrip)
    }
}

@Composable
private fun RouteTimetableRow(
    departure: ScheduledDeparture,
    serviceDate: String?,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
) {
    val timeLabel =
        departureBoardTimeLabel(
            departureTime = departure.departureTime,
            scheduledDepartureTime = departure.scheduledDepartureTime,
            delaySeconds = departure.delaySeconds,
            freshness = departure.freshness,
            copy = scheduleCopy(),
        )
    val headsign = departure.headsign?.takeIf { it.isNotBlank() } ?: departure.stopHeadsign ?: departure.routeShortName ?: departure.routeId
    val stopName = departure.stopName ?: departure.stopId ?: ""
    val freshness = parseFreshness(departure.freshness).catalogLabel()
    val label = stringResource(R.string.route_timetable_row, timeLabel, headsign, stopName)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onOpenTrip(departure.tripId, departure.serviceDate ?: serviceDate) }
                .padding(top = 8.dp),
    ) {
        RouteBadge(
            label = departure.routeShortName ?: departure.routeId,
            color = departure.color,
            textColor = departure.textColor,
        )
        Text(
            "$label · $freshness",
            style = MaterialTheme.typography.bodyMedium,
        )
        departureCountdownLabel(
            departureCountdownMinutes(
                freshness = departure.freshness,
                plannedDepartureAt = departure.plannedDepartureAt,
                estimatedDepartureAt = departure.estimatedDepartureAt,
                nowEpochMs = System.currentTimeMillis(),
            ),
            scheduleCopy(),
        )?.let { countdown ->
            Text(
                countdown,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        publishedDistinctArrival(departure.arrivalTime, departure.departureTime)?.let { arrival ->
            Text(
                stringResource(R.string.arrival_differs, arrival),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedRouteLongName(departure.routeLongName)?.let { longName ->
            Text(
                longName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyName(departure.agencyName)?.let { agencyName ->
            Text(
                agencyName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyUrl(departure.agencyUrl)?.let { agencyUrl ->
            Text(
                stringResource(R.string.agency_url_value, agencyUrl),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedAgencyLang(departure.agencyLang)?.let { agencyLang ->
            Text(
                stringResource(R.string.agency_lang_value, agencyLang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedTripShortName(departure.tripShortName)?.let { tripName ->
            Text(
                tripName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        departure.tripId.trim().takeIf { it.isNotEmpty() }?.let { tripId ->
            Text(
                stringResource(R.string.trip_named, tripId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        departure.stopId?.trim()?.takeIf { it.isNotEmpty() }?.let { stopId ->
            Text(
                stopId,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedBlockIdLabel(departure.blockId, scheduleCopy())?.let { block ->
            Text(
                block,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedApproximateTimepointLabel(departure.timepoint, scheduleCopy())?.let { timepoint ->
            Text(
                timepoint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedWheelchairLabel(departure.wheelchairAccessible, scheduleCopy())?.let { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedBikesLabel(departure.bikesAllowed, scheduleCopy())?.let { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceExceptionLabel(departure.serviceException, scheduleCopy())?.let { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDayNames(departure.serviceDays)?.let { names ->
            Text(
                stringResource(R.string.service_days, names),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDates(departure.serviceStartDate, departure.serviceEndDate)?.let { dates ->
            Text(
                stringResource(R.string.service_dates, dates.first, dates.second),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDateList(departure.addedServiceDates)?.let { dates ->
            Text(
                stringResource(R.string.service_added_dates, dates),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedServiceDateList(departure.removedServiceDates)?.let { dates ->
            Text(
                stringResource(R.string.service_removed_dates, dates),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (departure.serviceExceptionsTruncated == true) { // pragma: allowlist secret
            Text(
                stringResource(R.string.service_exceptions_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedPickupLabel(departure.pickupType, scheduleCopy())?.let { pickup ->
            Text(
                pickup,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        departure.directionId?.let { directionId ->
            Text(
                stringResource(R.string.route_direction, directionId.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedStopHeadsignLabel(departure.stopHeadsign, scheduleCopy())?.let { stopHeadsign ->
            Text(
                stopHeadsign,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedDropOffLabel(departure.dropOffType, scheduleCopy())?.let { dropOff ->
            Text(
                dropOff,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        departureInstantCaption(departure.plannedDepartureAt, departure.estimatedDepartureAt, scheduleCopy())?.let { caption ->
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedProvenanceLabel(departure.provenance, scheduleCopy())?.let { provenance ->
            Text(
                provenance,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        departure.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
            Text(
                stringResource(R.string.timezone_value, zone),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        departure.sourceTimestamp?.trim()?.takeIf { it.isNotEmpty() }?.let { source ->
            Text(
                stringResource(
                    R.string.source_received,
                    source,
                    departure.receivedAt?.trim()?.takeIf { it.isNotEmpty() }
                        ?: stringResource(R.string.freshness_unknown).lowercase(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedTranslatedStopName(departure.stopName, departure.translatedStopName)?.let { translated ->
            Text(
                stringResource(R.string.translated_stop_name, translated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedStopCodeLabel(departure.stopCode, scheduleCopy())?.let { code ->
            Text(
                code,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedPlatformLabel(departure.platformCode, scheduleCopy())?.let { platform ->
            Text(
                platform,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RouteDateControls(
    routeDate: String,
    dateError: String?,
    onDateChange: (String) -> Unit,
    onShowDate: () -> Unit,
    onShowCurrent: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = routeDate,
            onValueChange = onDateChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.route_date_label)) },
            supportingText = {
                Text(dateError?.let { localizedKnownCopy(it) } ?: stringResource(R.string.route_date_help))
            },
            isError = dateError != null,
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onShowDate) {
                Text(stringResource(R.string.route_show_date))
            }
            TextButton(onClick = onShowCurrent) {
                Text(stringResource(R.string.route_current_date))
            }
        }
    }
}

@Composable
private fun RoutePatterns(
    route: RouteDetail,
    loadingMoreDirections: Boolean,
    loadingShapeTripId: String?,
    loadingStopsTripId: String?,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    onLoadMoreDirections: () -> Unit,
    onLoadMoreShape: (tripId: String) -> Unit,
    onLoadMoreStops: (tripId: String) -> Unit,
) {
    if (route.directions.isEmpty()) {
        Text(
            stringResource(R.string.route_no_sequence),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        return
    }
    if (route.directionsTruncated) {
        Text(
            stringResource(R.string.route_bounded_patterns),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        TextButton(
            onClick = onLoadMoreDirections,
            enabled = !loadingMoreDirections,
        ) {
            Text(stringResource(R.string.route_directions_load_more))
        }
    }
    val mapConfig = MapStyleConfig.fromBuildConfig()
    route.directions.forEach { direction ->
        RouteDirectionBlock(
            direction,
            mapConfig?.mapsApiKeyPresent == true,
            route.serviceDate,
            route.color,
            loadingShape = loadingShapeTripId == direction.tripId,
            loadingStops = loadingStopsTripId == direction.tripId,
            onOpenTrip,
            onOpenStop,
            onLoadMoreShape,
            onLoadMoreStops,
        )
    }
}

@Composable
private fun RouteDirectionBlock(
    direction: RouteDirection,
    mapsReady: Boolean,
    serviceDate: String?,
    color: String?,
    loadingShape: Boolean,
    loadingStops: Boolean,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    onOpenStop: (stopId: String, stopName: String, serviceDate: String?) -> Unit,
    onLoadMoreShape: (tripId: String) -> Unit,
    onLoadMoreStops: (tripId: String) -> Unit,
) {
    val title = direction.headsign ?: stringResource(R.string.route_direction, direction.directionId?.toString() ?: "—")
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 20.dp).semantics { heading() },
    )
    Text(
        stringResource(R.string.route_sequence_trip, direction.tripId),
        style = MaterialTheme.typography.bodySmall,
    )
    direction.shapeId?.trim()?.takeIf { it.isNotEmpty() }?.let { shapeId ->
        Text(
            stringResource(R.string.label_shape_id_value, shapeId),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedTripShortName(direction.tripShortName)?.let { tripName ->
        Text(
            tripName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedBlockIdLabel(direction.blockId, scheduleCopy())?.let { block ->
        Text(
            block,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedWheelchairLabel(direction.wheelchairAccessible, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedBikesLabel(direction.bikesAllowed, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceExceptionLabel(direction.serviceException, scheduleCopy())?.let { label ->
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDayNames(direction.serviceDays)?.let { names ->
        Text(
            stringResource(R.string.service_days, names),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDates(direction.serviceStartDate, direction.serviceEndDate)?.let { dates ->
        Text(
            stringResource(R.string.service_dates, dates.first, dates.second),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDateList(direction.addedServiceDates)?.let { dates ->
        Text(
            stringResource(R.string.service_added_dates, dates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    publishedServiceDateList(direction.removedServiceDates)?.let { dates ->
        Text(
            stringResource(R.string.service_removed_dates, dates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (direction.serviceExceptionsTruncated == true) { // pragma: allowlist secret
        Text(
            stringResource(R.string.service_exceptions_truncated),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (direction.operatesOnServiceDate == false) { // pragma: allowlist secret
        Text(
            stringResource(R.string.route_pattern_not_operating),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    direction.freshness?.trim()?.takeIf { it.isNotEmpty() }?.let { freshness ->
        FreshnessBadge(parseFreshness(freshness))
    }
    publishedProvenanceLabel(direction.provenance, scheduleCopy())?.let { provenance ->
        Text(
            provenance,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    direction.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
        Text(
            stringResource(
                R.string.source_received,
                source,
                direction.receivedAt?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.freshness_unknown).lowercase(),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val canonicalTripId = direction.canonicalTripId
    if (!canonicalTripId.isNullOrBlank()) {
        TextButton(onClick = { onOpenTrip(canonicalTripId, serviceDate) }) {
            Text(stringResource(R.string.open_trip_timetable))
        }
    }
    if (direction.shape.size >= 2) {
        if (mapsReady) {
            var selectedStopId by remember(direction.tripId, serviceDate) { mutableStateOf<String?>(null) }
            val selectedStop = direction.stops.firstOrNull { it.id == selectedStopId }
            RouteShapeMap(
                shape = direction.shape,
                stops = direction.stops,
                color = color,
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
                    TextButton(onClick = { onOpenStop(stopId, selectedStop.name, serviceDate) }) {
                        Text(stringResource(R.string.map_open_stop))
                    }
                }
                TextButton(onClick = { selectedStopId = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        } else {
            Text(
                stringResource(R.string.route_maps_key, direction.shape.size),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        publishedShapeDistanceText(direction.shape.lastOrNull()?.shapeDistTraveled)?.let { distance ->
            Text(
                stringResource(
                    if (direction.shapeTruncated) R.string.shape_distance_partial else R.string.shape_distance,
                    distance,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (direction.shapeTruncated) {
            Text(
                stringResource(R.string.shape_truncated),
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(
                onClick = { onLoadMoreShape(direction.tripId) },
                enabled = !loadingShape,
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
    direction.stops.forEach { stop ->
        val publishedTime = stop.departureTime ?: stop.arrivalTime
        val translatedLabel =
            publishedTranslatedStopName(stop.name, stop.translatedStopName)?.let {
                stringResource(R.string.translated_stop_name, it)
            }
        val arrivalLabel =
            publishedDistinctArrival(stop.arrivalTime, stop.departureTime)?.let {
                stringResource(R.string.arrival_differs, it)
            }
        val stopLine =
            listOfNotNull(
                "${stop.stopSequence}. ${stop.name}",
                publishedTime?.takeIf { it.isNotBlank() },
                arrivalLabel,
                translatedLabel,
                publishedStopCodeLabel(stop.stopCode, scheduleCopy()),
                publishedPlatformLabel(stop.platformCode, scheduleCopy()),
                stop.id.trim().takeIf { it.isNotEmpty() },
                stop.externalId.trim().takeIf { it.isNotEmpty() }?.let {
                    stringResource(R.string.label_external_id_value, it)
                },
                publishedStopHeadsignLabel(stop.stopHeadsign, scheduleCopy()),
                publishedPickupLabel(stop.pickupType, scheduleCopy()),
                publishedDropOffLabel(stop.dropOffType, scheduleCopy()),
                publishedApproximateTimepointLabel(stop.timepoint, scheduleCopy()),
            ).joinToString(" · ")
        val cancelled = stop.freshness == "CANCELLED" || direction.freshness == "CANCELLED"
        val planned = (stop.plannedDepartureAt ?: stop.plannedArrivalAt)?.takeIf { it.isNotBlank() }
        val countdown =
            if (stop.freshness == "CANCELLED") {
                null
            } else {
                departureCountdownLabel(
                    departureCountdownMinutes(
                        freshness = stop.freshness ?: "SCHEDULED",
                        plannedDepartureAt = stop.plannedDepartureAt ?: stop.plannedArrivalAt,
                        estimatedDepartureAt = stop.estimatedDepartureAt ?: stop.estimatedArrivalAt,
                        nowEpochMs = System.currentTimeMillis(),
                    ),
                    scheduleCopy(),
                )
            }
        val freshnessLabel = stop.freshness?.trim()?.takeIf { it.isNotEmpty() }?.let { parseFreshness(it).catalogLabel() }
        val estimated =
            if (cancelled) {
                null
            } else {
                (stop.estimatedDepartureAt ?: stop.estimatedArrivalAt)?.takeIf { it.isNotBlank() }?.let {
                    stringResource(R.string.estimated_named, it)
                }
            }
        val stopA11y =
            listOfNotNull(
                stringResource(R.string.search_stop_a11y, stop.name),
                stopLine,
                planned,
                countdown,
                freshnessLabel,
                if (cancelled) stringResource(R.string.trip_stop_cancelled) else estimated,
            ).joinToString(". ")
        Text(
            stopLine,
            style = MaterialTheme.typography.bodyMedium,
            modifier =
                Modifier
                    .padding(top = 6.dp)
                    .clickable(onClickLabel = stringResource(R.string.open_stop_details)) { onOpenStop(stop.id, stop.name, serviceDate) }
                    .semantics { contentDescription = stopA11y },
        )
        (stop.plannedDepartureAt ?: stop.plannedArrivalAt)?.takeIf { it.isNotBlank() }?.let { planned ->
            Text(
                planned,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (stop.freshness != "CANCELLED") {
            departureCountdownLabel(
                departureCountdownMinutes(
                    freshness = stop.freshness ?: "SCHEDULED",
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
        val estimatedInstant = stop.estimatedDepartureAt ?: stop.estimatedArrivalAt
        if (cancelled) {
            Text(
                stringResource(R.string.trip_stop_cancelled),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (!estimatedInstant.isNullOrBlank()) {
            Text(
                stringResource(R.string.estimated_named, estimatedInstant),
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
    if (direction.stopsTruncated) {
        Text(
            stringResource(R.string.route_stops_truncated),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp),
        )
        TextButton(
            onClick = { onLoadMoreStops(direction.tripId) },
            enabled = !loadingStops,
        ) {
            Text(stringResource(R.string.trip_stops_load_more))
        }
    }
}
