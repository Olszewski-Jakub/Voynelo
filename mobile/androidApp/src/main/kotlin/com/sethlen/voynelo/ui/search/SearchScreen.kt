package com.sethlen.voynelo.ui.search // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    onOpenRoute: (routeId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsState()
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text("Search", modifier = Modifier.semantics { heading() }) }) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search stops and routes") },
                placeholder = { Text("e.g. Harbour, B1") },
                singleLine = true,
            )
            when (val ui = state) {
                SearchUiState.Idle ->
                    Text(
                        "Search published schedule stops and routes.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                SearchUiState.Loading ->
                    LoadingView(message = "Searching…", modifier = Modifier.padding(top = 24.dp))
                is SearchUiState.Empty ->
                    EmptyView(
                        title = "No matches",
                        body = "Nothing matched “${ui.query}” in the published schedule snapshot.",
                        modifier = Modifier.padding(top = 24.dp),
                    )
                is SearchUiState.Error ->
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        if (ui.offline) OfflineBanner()
                        ErrorView(
                            title = if (ui.offline) "Offline" else "Search failed",
                            message = ui.error.toUserMessage(),
                            onRetry = { viewModel.onQueryChange(query) },
                        )
                    }
                is SearchUiState.Content ->
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val providerIds =
                            ui.result.stops.map { it.providerId } + ui.result.routes.map { it.providerId }
                        ScheduleHonesty.scheduleSourceNote(providerIds)?.let { note ->
                            item {
                                Text(
                                    note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ui.result.stops.isNotEmpty()) {
                            item {
                                Text("Stops", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            }
                            items(ui.result.stops, key = { "s-${it.id}" }) { stop ->
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(onClickLabel = "open stop details") { onOpenStop(stop.id, stop.name) }
                                            .semantics { contentDescription = "Stop ${stop.name}" },
                                ) {
                                    Text(stop.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        stop.id,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (ui.result.routes.isNotEmpty()) {
                            item {
                                Text("Routes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            }
                            items(ui.result.routes, key = { "r-${it.id}" }) { route ->
                                val label =
                                    listOfNotNull(route.shortName, route.longName)
                                        .joinToString(" — ")
                                        .ifBlank { route.id }
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(onClickLabel = "open route detail") { onOpenRoute(route.id) }
                                            .semantics { contentDescription = "Route $label" },
                                ) {
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${route.mode ?: "mode unknown"} · ${route.id}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }
}
