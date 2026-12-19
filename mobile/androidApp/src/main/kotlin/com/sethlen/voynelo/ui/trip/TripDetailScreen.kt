package com.sethlen.voynelo.ui.trip // pragma: allowlist secret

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.TripDetail // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteShapeMap // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(
    tripId: String,
    onBack: () -> Unit,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TripDetailViewModel = koinViewModel(parameters = { parametersOf(tripId) }),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is TripDetailUiState.Content ->
                                ui.trip.routeShortName ?: ui.trip.headsign ?: "Trip"
                            else -> "Trip"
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
            )
        },
    ) { padding ->
        when (val ui = state) {
            TripDetailUiState.Loading ->
                LoadingView(
                    message = "Loading trip…",
                    modifier = Modifier.padding(padding),
                )
            is TripDetailUiState.Error ->
                Column(modifier = Modifier.padding(padding)) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) "Offline" else "Could not load trip",
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is TripDetailUiState.Content ->
                TripDetailContent(
                    trip = ui.trip,
                    onOpenStop = onOpenStop,
                    onOpenRoute = onOpenRoute,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun TripDetailContent(
    trip: TripDetail,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapsReady = MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true
    Column(
        modifier =
            modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        Text(
            listOfNotNull(trip.routeShortName, trip.headsign).joinToString(" · ").ifBlank { trip.externalId },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            trip.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text("Service ${trip.serviceId} · ${trip.timeZone}", modifier = Modifier.padding(top = 12.dp))
        Text(
            trip.mode?.let { "Mode $it" } ?: "Mode unknown",
            style = MaterialTheme.typography.bodyMedium,
        )
        trip.serviceDate?.let {
            Text("Service date $it", style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { onOpenRoute(trip.routeId) }) {
            Text("Open route ${trip.routeShortName ?: trip.routeId}")
        }
        if (trip.shape.size >= 2) {
            if (mapsReady) {
                RouteShapeMap(
                    shape = trip.shape,
                    stops =
                        trip.stopTimes.map {
                            com.sethlen.voynelo.shared.domain.RouteStopCall( // pragma: allowlist secret
                                id = it.id,
                                externalId = it.externalId,
                                name = it.name,
                                lat = it.lat,
                                lon = it.lon,
                                stopSequence = it.stopSequence,
                            )
                        },
                    modifier = Modifier.fillMaxWidth().height(220.dp).padding(top = 8.dp),
                )
            } else {
                Text(
                    "Published shape has ${trip.shape.size} points. Google Maps key required to draw it; the stop list still uses published times.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (trip.shapeTruncated) {
                Text("Shape points were truncated at the API bound.", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            Text(
                "No published GTFS shape for this trip. Geometry is not inferred from stop coordinates.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (trip.stopTimesTruncated) {
            Text(
                "Stop times were truncated at the API bound.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        trip.stopTimes.forEach { stop ->
            val time = stop.departureTime ?: stop.arrivalTime ?: "—"
            val planned = stop.plannedDepartureAt ?: stop.plannedArrivalAt
            Text(
                if (planned.isNullOrBlank()) {
                    "${stop.stopSequence}. ${stop.name}  $time"
                } else {
                    "${stop.stopSequence}. ${stop.name}  $time · $planned"
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier =
                    Modifier
                        .padding(top = 8.dp)
                        .clickable { onOpenStop(stop.id, stop.name) },
            )
        }
        Text(
            "Schedule snapshot only — ${trip.freshness}. Live trip updates are not merged on this screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}
