package com.sethlen.voynelo.ui.route // pragma: allowlist secret

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
                            .verticalScroll(rememberScrollState())
                            .semantics {
                                contentDescription =
                                    "Route ${route.shortName ?: route.externalId}, ${route.longName ?: ""}"
                            },
                ) {
                    Text(
                        listOfNotNull(route.shortName, route.longName).joinToString(" — "),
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
                    Text("Route type: ${route.routeType}", modifier = Modifier.padding(top = 12.dp))
                    Text("Agency: ${route.agencyId ?: "—"}")
                    Text("Snapshot: ${route.snapshotId}")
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
