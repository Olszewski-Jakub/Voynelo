package com.sethlen.voynelo.ui.departures // pragma: allowlist secret

import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedModeLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedPlatformLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopCodeLabel // pragma: allowlist secret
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
import com.sethlen.voynelo.shared.domain.publishedPickupLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedStopHeadsignLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedTranslatedStopName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedDropOffLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureBoardTimeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureCountdownMinutes // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureInstantCaption // pragma: allowlist secret
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.catalogLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeparturesScreen(
    stopId: String,
    stopName: String?,
    onBack: () -> Unit,
    onOpenRoute: (routeId: String, serviceDate: String?) -> Unit,
    onOpenTrip: (tripId: String, serviceDate: String?) -> Unit,
    modifier: Modifier = Modifier,
    serviceDate: String? = null,
    viewModel: DeparturesViewModel =
        koinViewModel(parameters = { parametersOf(stopId, stopName, serviceDate) }),
) {
    val state by viewModel.state.collectAsState()
    val boardDate by viewModel.boardDate.collectAsState()
    val dateError by viewModel.dateError.collectAsState()
    val backDescription = stringResource(R.string.action_back)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is DeparturesUiState.Content -> ui.stopName
                            is DeparturesUiState.Empty -> ui.stopName
                            else -> stopName ?: stringResource(R.string.departures_title)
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
                actions = {
                    val favourited =
                        when (val ui = state) {
                            is DeparturesUiState.Content -> ui.isFavourite
                            is DeparturesUiState.Empty -> ui.isFavourite
                            else -> false // pragma: allowlist secret
                        }
                    val favouriteName =
                        when (val ui = state) {
                            is DeparturesUiState.Content -> ui.stopName
                            is DeparturesUiState.Empty -> ui.stopName
                            else -> stopName ?: stringResource(R.string.stop_title)
                        }
                    val favouriteDescription =
                        if (favourited) {
                            stringResource(R.string.remove_named_favourite, favouriteName)
                        } else {
                            stringResource(R.string.add_named_favourite, favouriteName)
                        }
                    IconButton(
                        onClick = viewModel::toggleFavourite,
                        modifier = Modifier.semantics { contentDescription = favouriteDescription },
                    ) {
                        Icon(
                        imageVector = if (favourited) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (favourited) stringResource(R.string.favourited) else stringResource(R.string.add_favourite),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            DepartureDateControls(
                boardDate = boardDate,
                dateError = dateError,
                onDateChange = viewModel::setBoardDate,
                onShowDate = viewModel::showBoardDate,
                onShowCurrent = viewModel::showCurrentBoard,
            )
        when (val ui = state) {
            DeparturesUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.loading_departures),
                    modifier = Modifier.fillMaxSize(),
                )
            is DeparturesUiState.Empty ->
                Column(modifier = Modifier.fillMaxSize()) {
                    CachedDeparturesHonesty(
                        fromCache = ui.fromCache,
                        scheduleCacheStale = ui.scheduleCacheStale,
                        fetchedAtEpochMs = ui.fetchedAtEpochMs,
                        timeZone = ui.timeZone,
                    )
                    publishedPlatformLabel(ui.platformCode, scheduleCopy())?.let { platform ->
                        Text(
                            platform,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    publishedTranslatedStopName(ui.stopName, ui.translatedStopName)?.let { translated ->
                        Text(
                            stringResource(R.string.translated_stop_name, translated),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    publishedStopCodeLabel(ui.stopCode, scheduleCopy())?.let { code ->
                        Text(
                            code,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.stopId?.trim()?.takeIf { it.isNotEmpty() }?.let { publishedStopId ->
                        Text(
                            publishedStopId,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
                        Text(
                            stringResource(R.string.label_external_id_value, externalId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let { snapshotId ->
                        Text(
                            stringResource(R.string.label_snapshot_value, snapshotId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.providerId?.trim()?.takeIf { it.isNotEmpty() }?.let { providerId ->
                        Text(
                            stringResource(R.string.label_provider_value, providerId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.feedId?.trim()?.takeIf { it.isNotEmpty() }?.let { feedId ->
                        Text(
                            stringResource(R.string.label_feed_value, feedId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                        Text(
                            stringResource(
                                R.string.source_received,
                                source,
                                ui.receivedAt?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.freshness_unknown).lowercase(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    EmptyView(
                        title = stringResource(R.string.no_departures),
                        body =
stringResource(
                            R.string.departures_empty_body,
                            ui.freshness.catalogLabel().lowercase(),
                            ui.serviceDate ?: stringResource(R.string.today),
                            ui.timeZone ?: stringResource(R.string.agency_tz),
                        ),
                    )
                }
            is DeparturesUiState.Error ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_departures),
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is DeparturesUiState.Content ->
                Column(modifier = Modifier.fillMaxSize()) {
                    CachedDeparturesHonesty(
                        fromCache = ui.fromCache,
                        scheduleCacheStale = ui.scheduleCacheStale,
                        fetchedAtEpochMs = ui.fetchedAtEpochMs,
                        timeZone = ui.timeZone,
                    )
                    if (ui.showStaleBanner) StaleBanner()
                    if (ui.freshness == FreshnessKind.CANCELLED) {
                        StaleBanner(
                            message = stringResource(R.string.departures_all_cancelled),
                        )
                    }
                    val freshnessLabel = ui.freshness.catalogLabel()
                    val boardZone = ui.timeZone ?: stringResource(R.string.agency_tz)
                    val boardA11y =
                        stringResource(
                            R.string.departures_board_a11y,
                            freshnessLabel,
                            ui.serviceDate,
                            boardZone,
                        )
                    Text(
                        stringResource(
                            R.string.departures_board_line,
                            freshnessLabel,
                            ui.serviceDate,
                            boardZone,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        modifier =
                            Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .semantics { contentDescription = boardA11y },
                    )
                    publishedPlatformLabel(ui.platformCode, scheduleCopy())?.let { platform ->
                        Text(
                            platform,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    publishedTranslatedStopName(ui.stopName, ui.translatedStopName)?.let { translated ->
                        Text(
                            stringResource(R.string.translated_stop_name, translated),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    publishedStopCodeLabel(ui.stopCode, scheduleCopy())?.let { code ->
                        Text(
                            code,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.stopId?.trim()?.takeIf { it.isNotEmpty() }?.let { publishedStopId ->
                        Text(
                            publishedStopId,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.externalId?.trim()?.takeIf { it.isNotEmpty() }?.let { externalId ->
                        Text(
                            stringResource(R.string.label_external_id_value, externalId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.snapshotId?.trim()?.takeIf { it.isNotEmpty() }?.let { snapshotId ->
                        Text(
                            stringResource(R.string.label_snapshot_value, snapshotId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.providerId?.trim()?.takeIf { it.isNotEmpty() }?.let { providerId ->
                        Text(
                            stringResource(R.string.label_provider_value, providerId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.feedId?.trim()?.takeIf { it.isNotEmpty() }?.let { feedId ->
                        Text(
                            stringResource(R.string.label_feed_value, feedId),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ui.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                        Text(
                            stringResource(
                                R.string.source_received,
                                source,
                                ui.receivedAt?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.freshness_unknown).lowercase(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(ui.departures, key = { "${it.tripId}:${it.stopSequence}" }) { dep ->
                            DepartureRow(
                                dep,
                                onOpenRoute = { routeId, rowDate ->
                                    onOpenRoute(routeId, rowDate ?: ui.serviceDate)
                                },
                                onOpenTrip = { tripId, rowDate ->
                                    onOpenTrip(tripId, rowDate ?: ui.serviceDate)
                                },
                            )
                        }
                    }
                }
        }
        }
    }
}

@Composable
private fun DepartureDateControls(
    boardDate: String,
    dateError: String?,
    onDateChange: (String) -> Unit,
    onShowDate: () -> Unit,
    onShowCurrent: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = boardDate,
            onValueChange = onDateChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.departures_date_label)) },
            supportingText = {
                Text(dateError?.let { localizedKnownCopy(it) } ?: stringResource(R.string.departures_date_help))
            },
            isError = dateError != null,
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onShowDate) {
                Text(stringResource(R.string.departures_show_date))
            }
            TextButton(onClick = onShowCurrent) {
                Text(stringResource(R.string.departures_current_board))
            }
        }
    }
}

@Composable
private fun CachedDeparturesHonesty(
    fromCache: Boolean,
    scheduleCacheStale: Boolean,
    fetchedAtEpochMs: Long,
    timeZone: String?,
) {
    if (!fromCache && !scheduleCacheStale) return
    if (scheduleCacheStale) {
        OfflineBanner(
            message = stringResource(R.string.departures_cache_stale),
        )
    } else {
        OfflineBanner(
            message = stringResource(R.string.departures_cache_shown),
        )
    }
    val timestamp = cachedScheduleTimestampLabel(fetchedAtEpochMs, timeZone, scheduleCopy())
    Text(
        timestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .semantics { contentDescription = timestamp },
    )
}

@Composable
private fun DepartureRow(
    departure: ScheduledDeparture,
    onOpenRoute: (String, String?) -> Unit,
    onOpenTrip: (String, String?) -> Unit,
) {
    val title =
        listOfNotNull(departure.routeShortName, publishedModeLabel(departure.mode, scheduleCopy()), departure.headsign?.takeIf { it.isNotBlank() } ?: departure.stopHeadsign)
            .joinToString(" · ")
            .ifBlank { departure.routeLongName ?: departure.routeId }
    val freshness = parseFreshness(departure.freshness)
    val timeLabel =
        departureBoardTimeLabel(
            departureTime = departure.departureTime,
            scheduledDepartureTime = departure.scheduledDepartureTime,
            delaySeconds = departure.delaySeconds,
            freshness = departure.freshness,
            copy = scheduleCopy(),
        )
    val openTripLabel = stringResource(R.string.open_trip_timetable_action)
    val departsLabel = stringResource(R.string.departs_label, timeLabel)
    val freshnessLabel = freshness.catalogLabel()
    val provenanceLabel = publishedProvenanceLabel(departure.provenance, scheduleCopy())
    val countdown =
        departureCountdownLabel(
            departureCountdownMinutes(
                freshness = departure.freshness,
                plannedDepartureAt = departure.plannedDepartureAt,
                estimatedDepartureAt = departure.estimatedDepartureAt,
                nowEpochMs = System.currentTimeMillis(),
            ),
            scheduleCopy(),
        )
    val instantCaption =
        departureInstantCaption(departure.plannedDepartureAt, departure.estimatedDepartureAt, scheduleCopy())
    val rowDescription =
        listOfNotNull(
            if (freshness == FreshnessKind.CANCELLED) {
                stringResource(R.string.departures_row_cancelled_a11y, title, timeLabel)
            } else {
                stringResource(R.string.departures_row_a11y, title, departsLabel, freshnessLabel)
            },
            publishedDistinctArrival(departure.arrivalTime, departure.departureTime)?.let {
                stringResource(R.string.arrival_differs, it)
            },
            publishedRouteLongName(departure.routeLongName),
            publishedAgencyName(departure.agencyName),
            publishedAgencyUrl(departure.agencyUrl)?.let { stringResource(R.string.agency_url_value, it) },
            publishedAgencyLang(departure.agencyLang)?.let { stringResource(R.string.agency_lang_value, it) },
            publishedTripShortName(departure.tripShortName),
            publishedBlockIdLabel(departure.blockId, scheduleCopy()),
            publishedApproximateTimepointLabel(departure.timepoint, scheduleCopy()),
            publishedWheelchairLabel(departure.wheelchairAccessible, scheduleCopy()),
            publishedBikesLabel(departure.bikesAllowed, scheduleCopy()),
            publishedServiceExceptionLabel(departure.serviceException, scheduleCopy()),
            publishedServiceDayNames(departure.serviceDays)?.let { stringResource(R.string.service_days, it) },
            publishedServiceDates(departure.serviceStartDate, departure.serviceEndDate)?.let {
                stringResource(R.string.service_dates, it.first, it.second)
            },
            publishedServiceDateList(departure.addedServiceDates)?.let { stringResource(R.string.service_added_dates, it) },
            publishedServiceDateList(departure.removedServiceDates)?.let { stringResource(R.string.service_removed_dates, it) },
            if (departure.serviceExceptionsTruncated == true) { // pragma: allowlist secret
                stringResource(R.string.service_exceptions_truncated)
            } else {
                null
            },
            publishedPickupLabel(departure.pickupType, scheduleCopy()),
            departure.directionId?.let { stringResource(R.string.route_direction, it.toString()) },
            publishedStopHeadsignLabel(departure.stopHeadsign, scheduleCopy()),
            publishedDropOffLabel(departure.dropOffType, scheduleCopy()),
            countdown,
            stringResource(R.string.trip_named, departure.tripId),
            departure.routeId.trim().takeIf { it.isNotEmpty() },
            instantCaption,
            provenanceLabel,
            departure.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.timezone_value, it) },
            departure.sourceTimestamp?.trim()?.takeIf { it.isNotEmpty() }?.let { source ->
                stringResource(
                    R.string.source_received,
                    source,
                    departure.receivedAt?.trim()?.takeIf { it.isNotEmpty() }
                        ?: stringResource(R.string.freshness_unknown).lowercase(),
                )
            },
        ).joinToString(". ")
    Column(modifier = Modifier.fillMaxWidth()) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = openTripLabel) { onOpenTrip(departure.tripId, departure.serviceDate) }
                .clearAndSetSemantics { contentDescription = rowDescription },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            RouteBadge(
                label = departure.routeShortName ?: departure.routeLongName ?: departure.routeId,
                color = departure.color,
                textColor = departure.textColor,
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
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
            countdown?.let { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                FreshnessBadge(freshness)
                Text(
                    stringResource(R.string.trip_named, departure.tripId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            departure.routeId.trim().takeIf { it.isNotEmpty() }?.let { routeId ->
                Text(
                    routeId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            instantCaption?.let { caption ->
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            provenanceLabel?.let { provenance ->
                Text(
                    provenance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            departure.timeZone?.trim()?.takeIf { it.isNotEmpty() }?.let { zone ->
                Text(
                    stringResource(R.string.timezone_value, zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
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
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Text(
            timeLabel,
            style = MaterialTheme.typography.titleMedium,
        )
    }
        departure.routeId.trim().takeIf { it.isNotEmpty() }?.let { routeId ->
            TextButton(
                onClick = { onOpenRoute(routeId, departure.serviceDate) },
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(stringResource(R.string.trip_open_route_named, departure.routeShortName ?: routeId))
            }
        }
    }
}
