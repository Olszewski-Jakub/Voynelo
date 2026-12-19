package com.sethlen.voynelo.ui.vehicles // pragma: allowlist secret

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.userLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePosition // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.filterVehiclePositions // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(
    modifier: Modifier = Modifier,
    viewModel: VehiclesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Live vehicles", modifier = Modifier.semantics { heading() }) },
                actions = {
                    TextButton(
                        onClick = viewModel::refresh,
                        modifier = Modifier.semantics { contentDescription = "Refresh vehicles" },
                    ) {
                        Text("Refresh")
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            VehiclesUiState.Loading ->
                LoadingView(
                    message = "Loading vehicle positions…",
                    modifier = Modifier.padding(padding),
                )
            is VehiclesUiState.Empty ->
                EmptyView(
                    title = "No GPS vehicles",
                    body =
                        buildString {
                            append(ui.feedNote)
                            append(" Freshness: ${ui.freshness.userLabel()}.")
                            if (ui.notes.isNotEmpty()) {
                                append(' ')
                                append(ui.notes.joinToString(" "))
                            }
                            append(
                                " GPS markers with LIVE_OPERATOR coordinates appear on the " +
                                    "Nearby Google Maps surface when a Maps key is configured. " +
                                    "This screen stays list-only.",
                            )
                        },
                    modifier = Modifier.padding(padding),
                )
            is VehiclesUiState.Error ->
                ErrorView(
                    title = if (ui.offline) "Offline" else "Could not load vehicles",
                    message = "${ui.feedLabel}: ${ui.error.toUserMessage()}",
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(padding),
                )
            is VehiclesUiState.Content ->
                VehiclesContent(
                    ui = ui,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun VehiclesContent(
    ui: VehiclesUiState.Content,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.showStaleBanner) {
            StaleBanner(
                message =
                    "Stale vehicle observations — positions may be outdated. " +
                        "No invented GPS or live ETAs.",
            )
        }
        Text(
            text = ui.feedLabel,
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Synthetic feed ${ui.feedLabel}" },
        )
        Text(
            text = ui.feedNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        val routeIds =
            ui.vehicles.mapNotNull { it.routeId?.trim()?.takeIf(String::isNotEmpty) }.distinct()
        var selectedRouteId by remember(ui.vehicles) { mutableStateOf<String?>(null) }
        val visibleVehicles = filterVehiclePositions(ui.vehicles, selectedRouteId)
        Text(
            text =
                "${ui.providerId}/${ui.feedId} · ${ui.freshness.userLabel()} · " +
                    "${visibleVehicles.size} GPS markers · list view (map on Nearby)",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (routeIds.isNotEmpty()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedRouteId == null,
                    onClick = { selectedRouteId = null },
                    label = { Text("All routes") },
                )
                routeIds.forEach { routeId ->
                    val label = routeId.substringAfterLast('/').substringAfterLast(':').ifBlank { routeId }
                    FilterChip(
                        selected = selectedRouteId == routeId,
                        onClick = { selectedRouteId = if (selectedRouteId == routeId) null else routeId },
                        label = { Text(label) },
                    )
                }
            }
        }
        ui.sourceTimestamp?.let { ts ->
            Text(
                text = "Source $ts · received ${ui.receivedAt ?: "unknown"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(visibleVehicles, key = { it.entityId }) { vehicle ->
                VehicleRow(vehicle)
            }
            if (ui.notes.isNotEmpty()) {
                item {
                    Text(
                        text = ui.notes.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleRow(vehicle: VehiclePosition) {
    val freshness = parseFreshness(vehicle.freshness)
    val title =
        vehicle.vehicleLabel?.takeIf { it.isNotBlank() }
            ?: vehicle.vehicleId?.takeIf { it.isNotBlank() }
            ?: vehicle.entityId
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription =
                        buildString {
                            append("Vehicle $title at latitude ${vehicle.lat}, longitude ${vehicle.lon}")
                            vehicle.routeId?.let { append(", route $it") }
                            vehicle.currentStatus?.let { append(", $it") }
                            append(", ${freshness.userLabel()}. Coordinates from feed only.")
                        }
                },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            FreshnessBadge(freshness)
        }
        Text(
            "lat ${vehicle.lat} · lon ${vehicle.lon}",
            style = MaterialTheme.typography.bodyMedium,
        )
        val details =
            listOfNotNull(
                vehicle.bearing?.let { "bearing $it°" },
                vehicle.currentStatus,
                vehicle.routeId?.let { "route $it" },
            ).joinToString(" · ")
        if (details.isNotEmpty()) {
            Text(
                details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        vehicle.sourceTimestamp?.let { ts ->
            Text(
                "Observed $ts",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
