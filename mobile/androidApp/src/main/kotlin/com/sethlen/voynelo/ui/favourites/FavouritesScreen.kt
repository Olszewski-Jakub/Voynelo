package com.sethlen.voynelo.ui.favourites // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavouritesScreen(
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    onOpenDestination: (stopId: String, stopName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavouritesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text("Favourites", modifier = Modifier.semantics { heading() }) }) },
    ) { padding ->
        when (val ui = state) {
            FavouritesUiState.Loading ->
                LoadingView(
                    message = "Loading favourites…",
                    modifier = Modifier.padding(padding),
                )
            is FavouritesUiState.Empty ->
                EmptyView(
                    title = "No favourites yet",
                    body = ui.message,
                    modifier = Modifier.padding(padding),
                )
            is FavouritesUiState.Error ->
                ErrorView(
                    title = "Could not load favourites",
                    message = ui.message,
                    onRetry = null,
                    modifier = Modifier.padding(padding),
                )
            is FavouritesUiState.Content ->
                FavouritesContent(
                    ui = ui,
                    onOpenStop = onOpenStop,
                    onOpenRoute = onOpenRoute,
                    onOpenDestination = onOpenDestination,
                    onRemoveStop = viewModel::removeStop,
                    onRemoveRoute = viewModel::removeRoute,
                    onRemoveDestination = viewModel::removeDestination,
                    onMoveStop = viewModel::moveStop,
                    onMoveRoute = viewModel::moveRoute,
                    onMoveDestination = viewModel::moveDestination,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun FavouritesContent(
    ui: FavouritesUiState.Content,
    onOpenStop: (String, String) -> Unit,
    onOpenRoute: (String) -> Unit,
    onOpenDestination: (String, String) -> Unit,
    onRemoveStop: (String) -> Unit,
    onRemoveRoute: (String) -> Unit,
    onRemoveDestination: (String) -> Unit,
    onMoveStop: (String, Int) -> Unit,
    onMoveRoute: (String, Int) -> Unit,
    onMoveDestination: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = "Saved on this device only — never synced to a server.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Favourites are local only and never synced to a server"
                    },
            )
        }
        if (ui.stops.isNotEmpty()) {
            item {
                Text(
                    "Stops",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(ui.stops, key = { _, stop -> "s-${stop.stopId}" }) { index, stop ->
                FavouriteStopRow(
                    stop = stop,
                    canMoveUp = index > 0,
                    canMoveDown = index < ui.stops.lastIndex,
                    onOpen = { onOpenStop(stop.stopId, stop.name) },
                    onRemove = { onRemoveStop(stop.stopId) },
                    onMoveUp = { onMoveStop(stop.stopId, -1) },
                    onMoveDown = { onMoveStop(stop.stopId, 1) },
                )
            }
        }
        if (ui.routes.isNotEmpty()) {
            item {
                Text(
                    "Routes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(ui.routes, key = { _, route -> "r-${route.routeId}" }) { index, route ->
                FavouriteRouteRow(
                    route = route,
                    canMoveUp = index > 0,
                    canMoveDown = index < ui.routes.lastIndex,
                    onOpen = { onOpenRoute(route.routeId) },
                    onRemove = { onRemoveRoute(route.routeId) },
                    onMoveUp = { onMoveRoute(route.routeId, -1) },
                    onMoveDown = { onMoveRoute(route.routeId, 1) },
                )
            }
        }
        if (ui.destinations.isNotEmpty()) {
            item {
                Text(
                    "Destinations",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(ui.destinations, key = { _, destination -> "d-${destination.destinationId}" }) { index, destination ->
                FavouriteDestinationRow(
                    destination = destination,
                    canMoveUp = index > 0,
                    canMoveDown = index < ui.destinations.lastIndex,
                    onOpen = {
                        val stopId = destination.stopId
                        if (!stopId.isNullOrBlank()) {
                            onOpenDestination(stopId, destination.name)
                        }
                    },
                    onRemove = { onRemoveDestination(destination.destinationId) },
                    onMoveUp = { onMoveDestination(destination.destinationId, -1) },
                    onMoveDown = { onMoveDestination(destination.destinationId, 1) },
                )
            }
        }
    }
}

@Composable
private fun FavouriteStopRow(
    stop: FavouriteStop,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Favourite stop ${stop.name}"
                },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "open stop details", onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stop.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    stop.stopId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.semantics { contentDescription = "Move ${stop.name} up" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.semantics { contentDescription = "Move ${stop.name} down" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Remove ${stop.name} from favourites"
                    },
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favourite",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FavouriteDestinationRow(
    destination: FavouriteDestination,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Favourite destination ${destination.name}"
                },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "open destination stop", onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(destination.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    destination.stopId ?: destination.destinationId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.semantics { contentDescription = "Move destination ${destination.name} up" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.semantics { contentDescription = "Move destination ${destination.name} down" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Remove destination ${destination.name} from favourites"
                    },
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favourite",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FavouriteRouteRow(
    route: FavouriteRoute,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val label = route.shortName ?: route.longName ?: route.routeId
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Favourite route $label"
                },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "open route detail", onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                val subtitle =
                    listOfNotNull(route.longName?.takeIf { it != label }, route.routeId)
                        .joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.semantics { contentDescription = "Move route $label up" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.semantics { contentDescription = "Move route $label down" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Remove route $label from favourites"
                    },
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favourite",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
