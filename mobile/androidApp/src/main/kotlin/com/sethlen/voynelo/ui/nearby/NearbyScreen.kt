package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyScreen(
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NearbyViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Nearby stops", modifier = Modifier.semantics { heading() }) },
                actions = {
                    val showingMap = (state as? NearbyUiState.Content)?.mode == NearbyViewMode.MAP_PLACEHOLDER
                    TextButton(
                        onClick = viewModel::toggleMode,
                        modifier =
                            Modifier.semantics {
                                contentDescription = if (showingMap) "Show stop list" else "Show map placeholder"
                            },
                    ) {
                        Text(if (showingMap) "List" else "Map")
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            NearbyUiState.Loading ->
                LoadingView(
                    message = "Loading nearby stops…",
                    modifier = Modifier.padding(padding),
                )
            is NearbyUiState.Empty ->
                EmptyView(
                    title = "No stops nearby",
                    body = "No published stops within range of ${ui.pinLabel}.",
                    modifier = Modifier.padding(padding),
                )
            is NearbyUiState.Error ->
                ErrorView(
                    title = if (ui.offline) "Offline" else "Could not load nearby stops",
                    message = ui.error.toUserMessage(),
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(padding),
                )
            is NearbyUiState.Content ->
                NearbyContent(
                    ui = ui,
                    onOpenStop = onOpenStop,
                    onToggleFavourite = { stop -> viewModel.toggleFavourite(stop.id, stop.name) },
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun NearbyContent(
    ui: NearbyUiState.Content,
    onOpenStop: (String, String) -> Unit,
    onToggleFavourite: (NearbyStop) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.stale) {
            OfflineBanner(
                message = "Nearby schedule cache is stale — reconnect for a fresh snapshot.",
            )
        } else if (ui.fromCache) {
            OfflineBanner(
                message = "Showing last-fetched nearby cache — reconnect for a fresh schedule snapshot.",
            )
        }
        Text(
            text = ui.pinLabel,
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Demo pin ${ui.pinLabel}" },
        )
        Text(
            text = ui.pinNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text = "Radius ${ui.radiusM} m · schedule data only",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Text(
            text = if (ui.mode == NearbyViewMode.LIST) "View: List" else "View: Map placeholder",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        when (ui.mode) {
            NearbyViewMode.LIST ->
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(ui.stops, key = { it.id }) { stop ->
                        NearbyStopRow(
                            stop = stop,
                            isFavourite = stop.id in ui.favouriteIds,
                            onOpen = { onOpenStop(stop.id, stop.name) },
                            onToggleFavourite = { onToggleFavourite(stop) },
                        )
                    }
                }
            NearbyViewMode.MAP_PLACEHOLDER ->
                MapPlaceholder(
                    stopCount = ui.stops.size,
                    pinLabel = ui.pinLabel,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
        }
    }
}

@Composable
private fun NearbyStopRow(
    stop: NearbyStop,
    isFavourite: Boolean,
    onOpen: () -> Unit,
    onToggleFavourite: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "open departures", onClick = onOpen)
                .padding(vertical = 8.dp)
                .semantics {
                    contentDescription = "${stop.name}, ${stop.distanceM.toInt()} metres away"
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stop.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${stop.distanceM.toInt()} m · ${stop.providerId}/${stop.feedId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(
            onClick = onToggleFavourite,
            modifier =
                Modifier.semantics {
                    contentDescription =
                        if (isFavourite) {
                            "Remove ${stop.name} from favourites"
                        } else {
                            "Add ${stop.name} to favourites"
                        }
                },
        ) {
            Text(if (isFavourite) "★" else "☆", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun MapPlaceholder(
    stopCount: Int,
    pinLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier.semantics {
                contentDescription =
                    "Map placeholder. MapLibre is not wired yet. Showing $stopCount stops near $pinLabel without live GPS."
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Map placeholder", style = MaterialTheme.typography.headlineSmall)
        Text(
            "MapLibre is not wired in this build. " +
                "$stopCount published stops are available in list mode around $pinLabel. " +
                "No live vehicle GPS is shown or invented.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
