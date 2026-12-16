package com.sethlen.voynelo.ui.alerts // pragma: allowlist secret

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
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.userLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlert // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    modifier: Modifier = Modifier,
    viewModel: AlertsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Service alerts", modifier = Modifier.semantics { heading() }) },
                actions = {
                    TextButton(
                        onClick = viewModel::refresh,
                        modifier = Modifier.semantics { contentDescription = "Refresh alerts" },
                    ) {
                        Text("Refresh")
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            AlertsUiState.Loading ->
                LoadingView(
                    message = "Loading synthetic service alerts…",
                    modifier = Modifier.padding(padding),
                )
            is AlertsUiState.Empty ->
                EmptyView(
                    title = "No active disruptions",
                    body =
                        buildString {
                            append(ui.feedNote)
                            append(" Freshness: ${ui.freshness.userLabel()}.")
                            if (ui.notes.isNotEmpty()) {
                                append(' ')
                                append(ui.notes.joinToString(" "))
                            }
                        },
                    modifier = Modifier.padding(padding),
                )
            is AlertsUiState.Error ->
                ErrorView(
                    title = if (ui.offline) "Offline" else "Could not load alerts",
                    message = "${ui.feedLabel}: ${ui.error.toUserMessage()}",
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(padding),
                )
            is AlertsUiState.Content ->
                AlertsContent(
                    ui = ui,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun AlertsContent(
    ui: AlertsUiState.Content,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.showStaleBanner) {
            StaleBanner(
                message =
                    "Stale alert feed — disruption text may be outdated. " +
                        "Synthetic demo protobuf only; not live operator coverage.", // pragma: allowlist secret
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
        Text(
            text =
                "${ui.providerId}/${ui.feedId} · ${ui.freshness.userLabel()} · " +
                    "${ui.alerts.size} alerts",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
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
            items(ui.alerts, key = { it.entityId }) { alert ->
                AlertRow(alert)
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
private fun AlertRow(alert: ServiceAlert) {
    val freshness = parseFreshness(alert.freshness)
    val header =
        alert.headerText?.takeIf { it.isNotBlank() }
            ?: alert.effect?.takeIf { it.isNotBlank() }
            ?: alert.entityId
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription =
                        buildString {
                            append("Alert: $header. ${freshness.userLabel()}.")
                            alert.descriptionText?.takeIf { it.isNotBlank() }?.let { append(" $it") }
                            alert.effect?.let { append(" Effect $it.") }
                            if (alert.routeIds.isNotEmpty()) append(" Routes ${alert.routeIds.joinToString()}.")
                            if (alert.stopIds.isNotEmpty()) append(" Stops ${alert.stopIds.joinToString()}.")
                        }
                },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                header,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f, fill = false), // pragma: allowlist secret
            )
            FreshnessBadge(freshness)
        }
        alert.descriptionText?.takeIf { it.isNotBlank() }?.let { body ->
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
        val causeEffect =
            listOfNotNull(
                alert.cause?.let { "cause $it" },
                alert.effect?.let { "effect $it" },
            ).joinToString(" · ")
        if (causeEffect.isNotEmpty()) {
            Text(
                causeEffect,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (alert.routeIds.isNotEmpty() || alert.stopIds.isNotEmpty()) {
            Text(
                buildString {
                    if (alert.routeIds.isNotEmpty()) {
                        append("Routes: ${alert.routeIds.joinToString()}")
                    }
                    if (alert.stopIds.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append("Stops: ${alert.stopIds.joinToString()}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (alert.activeStart != null || alert.activeEnd != null) {
            Text(
                "Active ${alert.activeStart ?: "?"} → ${alert.activeEnd ?: "open"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
