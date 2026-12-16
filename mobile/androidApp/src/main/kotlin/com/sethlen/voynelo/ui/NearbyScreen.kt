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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.SharedSdk // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleDataSource // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.NearbyAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.NearbyUiState // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import org.koin.compose.koinInject
import org.koin.core.Koin

/**
 * Thin compile/wiring screen that exercises shared nearby use cases.
 * Uses fixed SYNTHETIC demo coordinates (Aurora College Green canvas) — not device GPS.
 * Full map/location polish is owned by T5-AND.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val koin: Koin = koinInject()
    val scope = rememberCoroutineScope()
    val controller = remember(koin) { SharedSdk.nearbyController(koin, scope) }
    val state by controller.state.collectAsState()

    LaunchedEffect(controller) {
        controller.dispatch(NearbyAction.Refresh(DEMO_NEARBY_QUERY))
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Nearby (demo)") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
            )
        },
    ) { padding ->
        when (val ui = state) {
            NearbyUiState.Loading -> LoadingView(modifier = Modifier.padding(padding))
            NearbyUiState.Empty -> EmptyView(modifier = Modifier.padding(padding))
            is NearbyUiState.Error ->
                ErrorView(
                    message = ui.error.toUserMessage(),
                    onRetry = { controller.dispatch(NearbyAction.Refresh(DEMO_NEARBY_QUERY)) },
                    modifier = Modifier.padding(padding),
                )
            is NearbyUiState.Content ->
                NearbyContent(ui, modifier = Modifier.padding(padding))
        }
    }
}

@Composable
private fun NearbyContent(
    state: NearbyUiState.Content,
    modifier: Modifier = Modifier,
) {
    val sourceLabel =
        when (state.fetch.source) {
            ScheduleDataSource.NETWORK -> "network"
            ScheduleDataSource.CACHE -> "offline cache"
            ScheduleDataSource.STALE -> "stale cache"
        }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Nearby stops", style = MaterialTheme.typography.headlineSmall)
            Text(
                "SYNTHETIC demo query near Aurora College Green. Source: $sourceLabel.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
        }
        items(state.fetch.data.stops, key = { it.id }) { stop ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                Text(stop.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${stop.providerId}/${stop.feedId} · ${"%.0f".format(stop.distanceM)} m",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

internal fun AppError.toUserMessage(): String =
    when (this) {
        is AppError.Network -> message
        is AppError.Http -> "HTTP $status: $message"
        is AppError.Serialization -> message
        is AppError.NotFound -> message
        is AppError.Offline -> message
        is AppError.Unknown -> message
    }

/** Fixed synthetic coordinates matching scripts/smoke.sh Aurora canvas — not live GPS. */
internal val DEMO_NEARBY_QUERY =
    NearbyQuery(lat = 53.34440, lon = -6.25970, radiusM = 1500, limit = 50)
