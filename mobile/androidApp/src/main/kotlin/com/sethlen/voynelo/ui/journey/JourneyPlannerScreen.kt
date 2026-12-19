package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import com.sethlen.voynelo.shared.domain.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyPlannerScreen(
    modifier: Modifier = Modifier,
    viewModel: JourneyPlannerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text("Journey planner", modifier = Modifier.semantics { heading() }) })
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .fillMaxSize(),
        ) {
            Text(
                "Plans use POST /v1/journeys/plan against the synthetic Aurora OTP graph when the local stack has it loaded. " +
                    "This is demo routing, not Ireland or live NTA. Itineraries are never fabricated client-side.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "From: ${viewModel.fromPin.label}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(viewModel.fromPin.note, style = MaterialTheme.typography.bodySmall)
            Text(
                "To: ${viewModel.toPin.label}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(viewModel.toPin.note, style = MaterialTheme.typography.bodySmall)

            Button(
                onClick = viewModel::plan,
                modifier =
                    Modifier
                        .padding(top = 16.dp)
                        .semantics {
                            contentDescription =
                                "Plan journey from ${viewModel.fromPin.label} to ${viewModel.toPin.label}"
                        },
            ) {
                Text("Plan journey")
            }

            when (val ui = state) {
                JourneyUiState.Idle -> Unit
                JourneyUiState.Loading ->
                    LoadingView(
                        message = "Planning journey…",
                        modifier = Modifier.padding(top = 24.dp),
                    )
                is JourneyUiState.Error ->
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        if (ui.offline) OfflineBanner()
                        ErrorView(
                            title = if (ui.offline) "Offline" else "Journey plan failed",
                            message = ui.error.toUserMessage(),
                            onRetry = viewModel::plan,
                        )
                    }
                is JourneyUiState.Result ->
                    JourneyResult(ui, modifier = Modifier.padding(top = 16.dp).weight(1f))
            }
        }
    }
}

@Composable
private fun JourneyResult(
    ui: JourneyUiState.Result,
    modifier: Modifier = Modifier,
) {
    when (ui.response.status) {
        "NO_ROUTE" ->
            EmptyView(
                title = "No route",
                body = ui.response.reason ?: "OTP returned no itineraries for this OD/time.",
                modifier = modifier,
            )
        "UNAVAILABLE" ->
            ErrorView(
                title = "Routing unavailable",
                message = ui.response.reason ?: "OTP is disabled or unreachable.",
                onRetry = null,
                modifier = modifier,
            )
        "ITINERARIES" ->
            if (ui.response.itineraries.isEmpty()) {
                EmptyView(
                    title = "No itineraries",
                    body = "Server returned ITINERARIES with an empty list.",
                    modifier = modifier,
                )
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(ui.response.itineraries) { index, itinerary ->
                        ItineraryCard(index + 1, itinerary)
                    }
                }
            }
        else ->
            ErrorView(
                title = "Unexpected status",
                message = "status=${ui.response.status} reason=${ui.response.reason}",
                onRetry = null,
                modifier = modifier,
            )
    }
}

@Composable
private fun ItineraryCard(
    index: Int,
    itinerary: JourneyItinerary,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
    ) {
        Text(
            "Option $index · ${itinerary.durationSeconds / 60} min · ${itinerary.legs.size} legs",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        itinerary.legs.forEach { leg ->
            Text(
                "${leg.mode}: ${leg.fromName ?: "?"} → ${leg.toName ?: "?"} (${leg.durationSeconds}s)",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
