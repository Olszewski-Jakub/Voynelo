package com.sethlen.voynelo.ui.departures // pragma: allowlist secret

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.domain.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureBoardTimeLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.departureInstantCaption // pragma: allowlist secret
import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.userLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeparturesScreen(
    stopId: String,
    stopName: String?,
    onBack: () -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    onOpenTrip: (tripId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeparturesViewModel =
        koinViewModel(parameters = { parametersOf(stopId, stopName) }),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is DeparturesUiState.Content -> ui.stopName
                            is DeparturesUiState.Empty -> ui.stopName
                            else -> stopName ?: "Departures"
                        },
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = "Back" },
                    ) { Text("Back") }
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
                            else -> stopName ?: "stop"
                        }
                    IconButton(
                        onClick = viewModel::toggleFavourite,
                        modifier =
                            Modifier.semantics {
                                contentDescription =
                                    if (favourited) {
                                        "Remove $favouriteName from favourites"
                                    } else {
                                        "Add $favouriteName to favourites"
                                    }
                            },
                    ) {
                        Icon(
                        imageVector = if (favourited) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (favourited) "Favourited" else "Add favourite",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            DeparturesUiState.Loading ->
                LoadingView(
                    message = "Loading departures…",
                    modifier = Modifier.padding(padding),
                )
            is DeparturesUiState.Empty ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    CachedDeparturesHonesty(
                        fromCache = ui.fromCache,
                        scheduleCacheStale = ui.scheduleCacheStale,
                        fetchedAtEpochMs = ui.fetchedAtEpochMs,
                        timeZone = ui.timeZone,
                    )
                    EmptyView(
                        title = "No departures",
                        body =
                            "No ${ui.freshness.userLabel().lowercase()} departures for " +
                                "${ui.serviceDate ?: "today"} (${ui.timeZone ?: "agency TZ"}).",
                    )
                }
            is DeparturesUiState.Error ->
                Column(modifier = Modifier.padding(padding)) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) "Offline" else "Could not load departures",
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is DeparturesUiState.Content ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    CachedDeparturesHonesty(
                        fromCache = ui.fromCache,
                        scheduleCacheStale = ui.scheduleCacheStale,
                        fetchedAtEpochMs = ui.fetchedAtEpochMs,
                        timeZone = ui.timeZone,
                    )
                    if (ui.showStaleBanner) StaleBanner()
                    if (ui.freshness == FreshnessKind.CANCELLED) {
                        StaleBanner(
                            message = "Every remaining departure on this board is cancelled. Do not treat times as a running service.",
                        )
                    }
                    Text(
                        "${ui.freshness.userLabel()} · ${ui.serviceDate} · ${ui.timeZone}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier =
                            Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .semantics {
                                    contentDescription =
                                        "Freshness ${ui.freshness.userLabel()}, service date ${ui.serviceDate}, timezone ${ui.timeZone}"
                                },
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(ui.departures, key = { "${it.tripId}:${it.stopSequence}" }) { dep ->
                            DepartureRow(dep, onOpenRoute = onOpenRoute, onOpenTrip = onOpenTrip)
                        }
                    }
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
            message = "Departures schedule cache is stale — reconnect for a fresh snapshot.",
        )
    } else {
        OfflineBanner(
            message = "Showing last-fetched departures cache — reconnect for a fresh schedule snapshot.",
        )
    }
    val timestamp = cachedScheduleTimestampLabel(fetchedAtEpochMs, timeZone)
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
    onOpenRoute: (String) -> Unit,
    onOpenTrip: (String) -> Unit,
) {
    val title =
        listOfNotNull(departure.routeShortName, departure.mode, departure.headsign)
            .joinToString(" · ")
            .ifBlank { departure.routeLongName ?: departure.routeId }
    val freshness = parseFreshness(departure.freshness)
    val timeLabel =
        departureBoardTimeLabel(
            departureTime = departure.departureTime,
            scheduledDepartureTime = departure.scheduledDepartureTime,
            delaySeconds = departure.delaySeconds,
            freshness = departure.freshness,
        )
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "open trip timetable") { onOpenTrip(departure.tripId) }
                .clearAndSetSemantics {
                    contentDescription =
                        if (freshness == FreshnessKind.CANCELLED) {
                            "$title, $timeLabel"
                        } else {
                            "$title, departs $timeLabel, ${freshness.userLabel()}"
                        }
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                FreshnessBadge(freshness)
                Text(
                    "trip ${departure.tripId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            departureInstantCaption(departure.plannedDepartureAt, departure.estimatedDepartureAt)?.let { caption ->
                Text(
                    caption,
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
}
