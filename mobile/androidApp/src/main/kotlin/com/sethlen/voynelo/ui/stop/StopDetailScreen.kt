package com.sethlen.voynelo.ui.stop // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.sethlen.voynelo.shared.domain.StopDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopRouteHit // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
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
    onBack: () -> Unit,
    onOpenDepartures: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StopDetailViewModel = koinViewModel(parameters = { parametersOf(stopId) }),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (val ui = state) {
                            is StopDetailUiState.Content -> ui.stop.name
                            else -> stopName ?: "Stop"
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
            StopDetailUiState.Loading ->
                LoadingView(
                    message = "Loading stop…",
                    modifier = Modifier.padding(padding),
                )
            is StopDetailUiState.Error ->
                Column(modifier = Modifier.padding(padding)) {
                    if (ui.offline) OfflineBanner()
                    ErrorView(
                        title = if (ui.offline) "Offline" else "Could not load stop",
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is StopDetailUiState.Content ->
                StopDetailContent(
                    stop = ui.stop,
                    destinationFavourite = ui.destinationFavourite,
                    onOpenDepartures = onOpenDepartures,
                    onOpenRoute = onOpenRoute,
                    onToggleDestination = viewModel::toggleDestination,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun StopDetailContent(
    stop: StopDetail,
    destinationFavourite: Boolean,
    onOpenDepartures: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    onToggleDestination: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        Text(stop.name, style = MaterialTheme.typography.headlineSmall)
        Text(
            stop.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        stop.stopCode?.takeIf { it.isNotBlank() }?.let {
            Text("Stop code: $it", modifier = Modifier.padding(top = 12.dp))
        }
        stop.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
        }
        Text("Location type: ${locationTypeLabel(stop.locationType)}", modifier = Modifier.padding(top = 12.dp))
        stop.parentStation?.takeIf { it.isNotBlank() }?.let {
            Text("Parent station: $it")
        }
        if (stop.lat != null && stop.lon != null) {
            Text("Coordinates: ${stop.lat}, ${stop.lon}")
        } else {
            Text("Coordinates unpublished for this stop.")
        }
        Text("Timezone: ${stop.timeZone}")
        val platform = stop.platformCode?.trim().orEmpty()
        if (platform.isNotEmpty()) {
            Text("Platform: $platform")
        } else {
            Text("Platform is not published by this schedule snapshot.")
        }
        if (stop.lat != null && stop.lon != null) {
            TextButton(
                onClick = onToggleDestination,
                modifier =
                    Modifier.semantics {
                        contentDescription =
                            if (destinationFavourite) {
                                "Remove ${stop.name} from destination favourites"
                            } else {
                                "Save ${stop.name} as a destination favourite"
                            }
                    },
            ) {
                Text(if (destinationFavourite) "Remove destination favourite" else "Save destination")
            }
        }
        TextButton(
            onClick = { onOpenDepartures(stop.id, stop.name) },
            modifier =
                Modifier
                    .padding(top = 8.dp)
                    .semantics { contentDescription = "Open departure board for ${stop.name}" },
        ) {
            Text("Departure board")
        }
        Text(
            "Routes serving this stop",
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() },
        )
        if (stop.routes.isEmpty()) {
            Text(
                "No published routes call at this stop.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            stop.routes.forEach { route ->
                RouteRow(route = route, onOpenRoute = onOpenRoute)
            }
        }
        if (stop.routesTruncated) {
            Text(
                "Serving routes were truncated at the API bound.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Text(
            "Schedule snapshot only — no invented live vehicle tracking.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun RouteRow(
    route: StopRouteHit,
    onOpenRoute: (routeId: String) -> Unit,
) {
    val title =
        listOfNotNull(route.shortName, route.longName)
            .joinToString(" — ")
            .ifBlank { route.id }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "open route") { onOpenRoute(route.id) }
                .padding(vertical = 8.dp)
                .semantics { contentDescription = "Route $title, ${route.mode ?: "mode unknown"}" },
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
            route.mode ?: "Mode unknown",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            route.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun locationTypeLabel(locationType: Int): String =
    when (locationType) {
        0 -> "Stop"
        1 -> "Station"
        2 -> "Entrance"
        3 -> "Generic node"
        4 -> "Boarding area"
        else -> "Type $locationType"
    }
