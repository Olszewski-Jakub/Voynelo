package com.sethlen.voynelo.ui // pragma: allowlist secret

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.SharedSdk // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import org.koin.compose.koinInject
import org.koin.core.Koin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverageScreen(
    onOpenNearby: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val koin: Koin = koinInject()
    val scope = rememberCoroutineScope()
    val controller = remember(koin) { SharedSdk.coverageController(koin, scope) }
    val state by controller.state.collectAsState()

    LaunchedEffect(controller) {
        controller.dispatch(CoverageAction.Refresh)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Voynelo") }, // pragma: allowlist secret
                actions = {
                    TextButton(onClick = onOpenNearby) {
                        Text("Nearby", color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
            )
        },
    ) { padding ->
        when (val ui = state) {
            CoverageUiState.Loading -> LoadingView(modifier = Modifier.padding(padding))
            CoverageUiState.Empty -> EmptyView(modifier = Modifier.padding(padding))
            is CoverageUiState.Error ->
                ErrorView(
                    message = ui.error.toMessage(),
                    onRetry = { controller.dispatch(CoverageAction.Refresh) },
                    modifier = Modifier.padding(padding),
                )
            is CoverageUiState.Content ->
                CoverageContent(ui, modifier = Modifier.padding(padding))
        }
    }
}

@Composable
private fun CoverageContent(
    state: CoverageUiState.Content,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Transport coverage", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Configured regions and providers. Live polling is off in fixture mode.", // pragma: allowlist secret
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
        }
        items(state.coverage.regions, key = { it.id }) { region ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                Text(region.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${region.countryCode} · ${region.timeZone} · ${region.providers.size} providers",
                    style = MaterialTheme.typography.bodyMedium,
                )
                region.providers.forEach { provider ->
                    Text(
                        "• ${provider.name} (${provider.id}) — feeds=${provider.feedCount} liveEnabled=${provider.livePollingEnabledFeeds}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

private fun AppError.toMessage(): String =
    when (this) {
        is AppError.Network -> message
        is AppError.Http -> "HTTP $status: $message"
        is AppError.Serialization -> message
        is AppError.NotFound -> message
        is AppError.Offline -> message
        is AppError.Unknown -> message
    }
