package com.sethlen.voynelo.ui.route // pragma: allowlist secret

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
import com.sethlen.voynelo.shared.domain.RouteDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RouteDirection // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(
    routeId: String,
    onBack: () -> Unit,
    onOpenTrip: (tripId: String) -> Unit,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RouteDetailViewModel = koinViewModel(parameters = { parametersOf(routeId) }),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is RouteDetailUiState.Content ->
                                ui.route.shortName ?: ui.route.longName ?: "Route"
                            else -> "Route"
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
            RouteDetailUiState.Loading ->
                LoadingView(
                    message = "Loading route…",
                    modifier = Modifier.padding(padding),
                )
            is RouteDetailUiState.Error ->
                Column(modifier = Modifier.padding(padding)) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) "Offline" else "Could not load route",
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is RouteDetailUiState.Content -> {
                val route = ui.route
                Column(
                    modifier =
                        Modifier
                            .padding(padding)
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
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
                    route.description?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
                    }
                    Text(
                        route.mode?.let { "Mode $it · GTFS route type ${route.routeType}" }
                            ?: "Mode unknown · GTFS route type ${route.routeType}",
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text("Agency: ${route.agencyId ?: "—"}")
                    Text("Snapshot: ${route.snapshotId}")
                    RoutePatterns(route, onOpenTrip, onOpenStop)
                    Text(
                        "Schedule snapshot only — no invented live vehicle tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutePatterns(
    route: RouteDetail,
    onOpenTrip: (tripId: String) -> Unit,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
) {
    if (route.directions.isEmpty()) {
        Text(
            "No published trip stop sequence is available for this route.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        return
    }
    if (route.directionsTruncated) {
        Text(
            "Showing a bounded set of published trip patterns for this route.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    val mapConfig = MapStyleConfig.fromBuildConfig()
    route.directions.forEach { direction ->
        RouteDirectionBlock(direction, mapConfig?.mapsApiKeyPresent == true, onOpenTrip, onOpenStop)
    }
}

@Composable
private fun RouteDirectionBlock(
    direction: RouteDirection,
    mapsReady: Boolean,
    onOpenTrip: (tripId: String) -> Unit,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
) {
    val title = direction.headsign ?: "Direction ${direction.directionId ?: "—"}"
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 20.dp).semantics { heading() },
    )
    Text(
        "Published stop sequence for trip ${direction.tripId}.",
        style = MaterialTheme.typography.bodySmall,
    )
    val canonicalTripId = direction.canonicalTripId
    if (!canonicalTripId.isNullOrBlank()) {
        TextButton(onClick = { onOpenTrip(canonicalTripId) }) {
            Text("Open trip timetable")
        }
    }
    if (direction.shape.size >= 2) {
        if (mapsReady) {
            RouteShapeMap(
                shape = direction.shape,
                stops = direction.stops,
                modifier = Modifier.fillMaxWidth().height(220.dp).padding(top = 8.dp),
            )
        } else {
            Text(
                "Published shape has ${direction.shape.size} points. Google Maps key required to draw it; the stop list below still uses published coordinates.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (direction.shapeTruncated) {
            Text(
                "Shape points were truncated at the API bound.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    } else {
        Text(
            "No published GTFS shape for this trip. Geometry is not inferred from stop coordinates.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    direction.stops.forEach { stop ->
        Text(
            "${stop.stopSequence}. ${stop.name}",
            style = MaterialTheme.typography.bodyMedium,
            modifier =
                Modifier
                    .padding(top = 6.dp)
                    .clickable(onClickLabel = "open stop details") { onOpenStop(stop.id, stop.name) }
                    .semantics { contentDescription = "Stop ${stop.name}" },
        )
    }
}
