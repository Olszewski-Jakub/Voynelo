package com.sethlen.voynelo.ui.journey // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.rememberLocationPermissionController // pragma: allowlist secret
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
    val form by viewModel.form.collectAsState()
    val search by viewModel.search.collectAsState()
    val disruptions by viewModel.disruptions.collectAsState()
    val destinationFavourite by viewModel.destinationFavourite.collectAsState()
    LaunchedEffect(form.toPin.stopId) {
        viewModel.refreshDestinationFavourite()
    }
    var picking by remember { mutableStateOf<EndpointTarget?>(null) }
    var stopQuery by remember { mutableStateOf("") }
    val (location, requestLocation) =
        rememberLocationPermissionController { pin, usingDevice ->
            if (usingDevice) {
                viewModel.setFrom(
                    PlannerEndpoint(
                        label = pin.label,
                        lat = pin.lat,
                        lon = pin.lon,
                        note = "One-shot device fix for this plan only. Not stored as travel history.",
                    ),
                )
            }
        }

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
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
        ) {
            Text(
                "Plans use POST /v1/journeys/plan against the OTP graph loaded by the local stack. " +
                    "The default graph is the synthetic Aurora demo, not Ireland or live NTA. " +
                    "A stop outside that graph returns no route. Itineraries are never fabricated client-side.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "From: ${form.fromPin.label}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(form.fromPin.note, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    stopQuery = ""
                    viewModel.searchStops("")
                    picking = EndpointTarget.FROM
                },
                modifier = Modifier.padding(top = 4.dp),
            ) { Text("Choose origin stop") }
            OutlinedButton(
                onClick = requestLocation,
                modifier = Modifier.padding(top = 4.dp),
            ) { Text("Use my location as origin") }
            if (location.state.failureMessage != null) {
                Text(location.state.failureMessage ?: "", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "To: ${form.toPin.label}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(form.toPin.note, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    stopQuery = ""
                    viewModel.searchStops("")
                    picking = EndpointTarget.TO
                },
                modifier = Modifier.padding(top = 4.dp),
            ) { Text("Choose destination stop") }
            if (!form.toPin.stopId.isNullOrBlank()) {
                OutlinedButton(
                    onClick = viewModel::toggleDestinationFavourite,
                    modifier =
                        Modifier
                            .padding(top = 4.dp)
                            .semantics {
                                contentDescription =
                                    if (destinationFavourite) {
                                        "Remove ${form.toPin.label} from destination favourites"
                                    } else {
                                        "Save ${form.toPin.label} as a destination favourite"
                                    }
                            },
                ) {
                    Text(if (destinationFavourite) "Remove destination favourite" else "Save destination")
                }
            }
            OutlinedButton(
                onClick = viewModel::swapEnds,
                modifier =
                    Modifier
                        .padding(top = 8.dp)
                        .semantics { contentDescription = "Swap origin and destination" },
            ) {
                Text("Swap")
            }
            PlanWhenChips(form.planWhen, viewModel::setPlanWhen)
            if (form.planWhen != PlanWhen.LEAVE_NOW) {
                OutlinedTextField(
                    value = form.clock,
                    onValueChange = viewModel::setClock,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text("Europe/Dublin time (HH:mm)") },
                    isError = form.clockError != null,
                    supportingText = {
                        Text(form.clockError ?: "Uses today's date in Europe/Dublin.")
                    },
                    singleLine = true,
                )
            }

            Button(
                onClick = viewModel::plan,
                modifier =
                    Modifier
                        .padding(top = 16.dp)
                        .semantics {
                            contentDescription =
                                "Plan journey from ${form.fromPin.label} to ${form.toPin.label}"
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
                    JourneyResult(
                        ui,
                        disruptions = disruptions,
                        modifier = Modifier.padding(top = 16.dp),
                    )
            }
        }
    }

    val target = picking
    if (target != null) {
        ModalBottomSheet(onDismissRequest = { picking = null }) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text(
                    if (target == EndpointTarget.FROM) "Choose origin stop" else "Choose destination stop",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                OutlinedTextField(
                    value = stopQuery,
                    onValueChange = {
                        stopQuery = it
                        viewModel.searchStops(it)
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text("Search published stops") },
                    singleLine = true,
                )
                when (val result = search) {
                    PlannerSearchState.Idle ->
                        Text(
                            "Type at least two characters.",
                            modifier = Modifier.padding(top = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    PlannerSearchState.Loading ->
                        Text("Searching…", modifier = Modifier.padding(top = 12.dp))
                    is PlannerSearchState.Empty ->
                        Text(
                            "No published stops matched “${result.query}”.",
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    is PlannerSearchState.Error ->
                        Text(result.message, modifier = Modifier.padding(top = 12.dp))
                    is PlannerSearchState.Results ->
                        LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
                            items(result.stops, key = { it.id }) { stop ->
                                val endpoint = stop.toEndpoint()
                                if (endpoint != null) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (target == EndpointTarget.FROM) {
                                                        viewModel.setFrom(endpoint)
                                                    } else {
                                                        viewModel.setTo(endpoint)
                                                    }
                                                    picking = null
                                                }
                                                .padding(vertical = 10.dp)
                                                .semantics {
                                                    contentDescription = "Use ${stop.name} as ${target.name.lowercase()}"
                                                },
                                    ) {
                                        Text(stop.name, style = MaterialTheme.typography.titleSmall)
                                        Text(endpoint.note, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}

private enum class EndpointTarget { FROM, TO }

@Composable
private fun JourneyResult(
    ui: JourneyUiState.Result,
    disruptions: PlannerDisruptionState,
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
                Column(
                    modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DisruptionBlock(disruptions)
                    ui.response.itineraries.forEachIndexed { index, itinerary ->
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
private fun DisruptionBlock(disruptions: PlannerDisruptionState) {
    when (disruptions) {
        PlannerDisruptionState.Idle -> Unit
        PlannerDisruptionState.Loading ->
            Text("Loading disruptions…", style = MaterialTheme.typography.bodySmall)
        is PlannerDisruptionState.Unavailable ->
            Text(disruptions.message, style = MaterialTheme.typography.bodySmall)
        is PlannerDisruptionState.Ready ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Disruptions", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${disruptions.feedNote} Freshness ${disruptions.freshness}.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (disruptions.matched.isEmpty()) {
                    Text(
                        if (disruptions.loadedCount == 0) {
                            "The loaded feed has no structured alerts. Absence is not claimed as all-clear."
                        } else {
                            "No loaded alerts matched this itinerary. Absence is not claimed as all-clear."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    disruptions.matched.forEach { alert ->
                        Text(
                            alert.headerText ?: alert.entityId,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        alert.effect?.let {
                            Text("Effect $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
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
        val transfers = itinerary.numberOfTransfers?.let { " · $it transfers" }.orEmpty()
        Text(
            "Option $index · ${formatDuration(itinerary.durationSeconds)}$transfers · ${itinerary.legs.size} legs",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        val window = listOfNotNull(formatClock(itinerary.startTime), formatClock(itinerary.endTime))
        if (window.size == 2) {
            Text(
                "${window[0]} – ${window[1]} Europe/Dublin",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val geometryPoints = itinerary.legs.sumOf { leg -> leg.geometry.count { it.lat.isFinite() && it.lon.isFinite() } }
        val drawableLegs = itinerary.legs.count { leg -> leg.geometry.count { it.lat.isFinite() && it.lon.isFinite() } >= 2 }
        if (drawableLegs > 0) {
            val mapsReady = MapStyleConfig.fromBuildConfig()?.mapsApiKeyPresent == true
            if (mapsReady) {
                JourneyItineraryMap(
                    itinerary = itinerary,
                    modifier = Modifier.fillMaxWidth().height(220.dp).padding(top = 8.dp),
                )
            } else {
                Text(
                    "OTP published geometry for $drawableLegs leg(s), $geometryPoints points. Google Maps key required to draw it; the leg list below still uses OTP modes and times.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (itinerary.legs.any { it.geometryTruncated }) {
                Text(
                    "Geometry is bounded at 2000 points per leg. Extra OTP points were omitted.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            Text(
                "OTP did not return drawable leg geometry. Walking and transit paths are not inferred from stop coordinates.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        itinerary.legs.forEach { leg ->
            val route = leg.routeShortName?.let { " $it" }.orEmpty()
            val times =
                listOfNotNull(formatClock(leg.startTime), formatClock(leg.endTime))
                    .takeIf { it.size == 2 }
                    ?.let { " · ${it[0]}–${it[1]}" }
                    .orEmpty()
            Text(
                "${leg.mode}$route: ${leg.fromName ?: "?"} → ${leg.toName ?: "?"} · ${formatDuration(leg.durationSeconds)}$times",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanWhenChips(
    selected: PlanWhen,
    onSelect: (PlanWhen) -> Unit,
) {
    FlowRow(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlanWhen.entries.forEach { option ->
            val label =
                when (option) {
                    PlanWhen.LEAVE_NOW -> "Leave now"
                    PlanWhen.DEPART_AT -> "Depart at"
                    PlanWhen.ARRIVE_BY -> "Arrive by"
                }
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(label) },
            )
        }
    }
}

private val dublinClock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val dublinZone: ZoneId = ZoneId.of("Europe/Dublin")

internal fun formatClock(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return try {
        dublinClock.format(Instant.parse(raw).atZone(dublinZone))
    } catch (_: Exception) {
        null
    }
}

internal fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    val rem = seconds % 60
    return when {
        minutes >= 60 -> "${minutes / 60} h ${minutes % 60} min"
        minutes > 0 && rem == 0L -> "$minutes min"
        minutes > 0 -> "$minutes min $rem s"
        else -> "$rem s"
    }
}
