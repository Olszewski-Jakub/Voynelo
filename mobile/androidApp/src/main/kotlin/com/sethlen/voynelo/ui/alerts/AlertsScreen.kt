package com.sethlen.voynelo.ui.alerts // pragma: allowlist secret

import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlert // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAlertCauseLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAlertEffectLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedProvenanceLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyName // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyLang // pragma: allowlist secret
import com.sethlen.voynelo.ui.scheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.FreshnessBadge // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.catalogLabel // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.RouteBadge // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.routeDisplayLabels // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.stopDisplayLabels // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.StaleBanner // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    modifier: Modifier = Modifier,
    viewModel: AlertsViewModel = koinViewModel(),
    onOpenRoute: (routeId: String) -> Unit = {},
    onOpenStop: (stopId: String, stopName: String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsState()
    val refreshDescription = stringResource(R.string.alerts_refresh)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.live_alerts), modifier = Modifier.semantics { heading() }) },
                actions = {
                    TextButton(
                        onClick = viewModel::refresh,
                        modifier = Modifier.semantics { contentDescription = refreshDescription },
                    ) {
                        Text(stringResource(R.string.action_refresh))
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            AlertsUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.loading_alerts),
                    modifier = Modifier.padding(padding),
                )
            is AlertsUiState.Empty -> {
                val localizedNotes = ui.notes.map { localizedKnownCopy(it) }
                val emptyBody =
                    buildString {
                        append(localizedKnownCopy(ui.feedNote))
                        append(" ")
                        append(stringResource(R.string.freshness_named, ui.freshness.catalogLabel()))
                        if (localizedNotes.isNotEmpty()) {
                            append(' ')
                            append(localizedNotes.joinToString(" "))
                        }
                    }
                EmptyView(
                    title = stringResource(R.string.alerts_none),
                    body = emptyBody,
                    modifier = Modifier.padding(padding),
                )
            }
            is AlertsUiState.Error ->
                ErrorView(
                    title = if (ui.offline) stringResource(R.string.state_offline_title) else stringResource(R.string.could_not_load_alerts),
                    message = "${localizedKnownCopy(ui.feedLabel)}: ${ui.error.toUserMessage()}",
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(padding),
                )
            is AlertsUiState.Content ->
                AlertsContent(
                    ui = ui,
                    onOpenRoute = onOpenRoute,
                    onOpenStop = onOpenStop,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun AlertsContent(
    ui: AlertsUiState.Content,
    onOpenRoute: (routeId: String) -> Unit,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedDescription = stringResource(R.string.synthetic_feed, localizedKnownCopy(ui.feedLabel))
    Column(modifier = modifier.fillMaxSize()) {
        if (ui.showStaleBanner) {
            StaleBanner(
                message =
                    stringResource(R.string.alerts_stale),
            )
        }
        Text(
            text = localizedKnownCopy(ui.feedLabel),
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = feedDescription },
        )
        Text(
            text = localizedKnownCopy(ui.feedNote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text =
                stringResource(
                    R.string.alerts_gps_summary,
                    ui.providerId,
                    ui.feedId,
                    ui.freshness.catalogLabel(),
                    ui.alerts.size,
                ),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        ui.sourceTimestamp?.let { ts ->
            Text(
                text = stringResource(
                    R.string.source_received,
                    ts,
                    ui.receivedAt ?: stringResource(R.string.freshness_unknown).lowercase(),
                ),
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
                AlertRow(alert, onOpenRoute, onOpenStop)
            }
            if (ui.notes.isNotEmpty()) {
                item {
                    Text(
                        text = ui.notes.map { localizedKnownCopy(it) }.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlertRow(
    alert: ServiceAlert,
    onOpenRoute: (routeId: String) -> Unit,
    onOpenStop: (stopId: String, stopName: String) -> Unit,
) {
    val freshness = parseFreshness(alert.freshness)
    val header =
        alert.headerText?.takeIf { it.isNotBlank() }
            ?: publishedAlertEffectLabel(alert.effect, scheduleCopy())
            ?: alert.entityId
    val alertA11y =
        buildString {
            append(stringResource(R.string.alert_a11y, header, freshness.catalogLabel()))
            alert.descriptionText?.takeIf { it.isNotBlank() }?.let { append(" $it") }
            publishedAlertCauseLabel(alert.cause, scheduleCopy())?.let {
                append(" ")
                append(stringResource(R.string.cause_named, it))
                append(".")
            }
            publishedAlertEffectLabel(alert.effect, scheduleCopy())?.let { append(" "); append(stringResource(R.string.plan_effect, it)); append(".") }
            val routeLabels = alert.routeDisplayLabels()
            val stopLabels = alert.stopDisplayLabels()
            if (routeLabels.isNotEmpty()) {
                append(" ")
                append(stringResource(R.string.routes_list, routeLabels.joinToString()))
                append(".")
            }
            alert.informedRoutes.mapNotNull { it.externalId?.trim()?.takeIf { id -> id.isNotEmpty() } }.distinct().forEach { externalId ->
                append(" ")
                append(stringResource(R.string.label_external_id_value, externalId))
                append(".")
            }
            alert.informedStops.mapNotNull { it.externalId?.trim()?.takeIf { id -> id.isNotEmpty() } }.distinct().forEach { externalId ->
                append(" ")
                append(stringResource(R.string.label_external_id_value, externalId))
                append(".")
            }
            if (stopLabels.isNotEmpty()) {
                append(" ")
                append(stringResource(R.string.stops_list, stopLabels.joinToString()))
                append(".")
            }
            if (alert.activeStart != null || alert.activeEnd != null) {
                append(" ")
                append(
                    stringResource(
                        R.string.active_window,
                        alert.activeStart ?: "?",
                        alert.activeEnd ?: stringResource(R.string.open_window),
                    ),
                )
            }
            alert.sourceTimestamp?.takeIf { it.isNotBlank() }?.let { source ->
                append(" ")
                append(
                    stringResource(
                        R.string.source_received,
                        source,
                        alert.receivedAt?.takeIf { it.isNotBlank() } ?: stringResource(R.string.freshness_unknown).lowercase(),
                    ),
                )
            }
            publishedProvenanceLabel(alert.provenance, scheduleCopy())?.let { append(" "); append(it) }
        }
    Column(modifier = Modifier.fillMaxWidth()) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = alertA11y },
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
                publishedAlertCauseLabel(alert.cause, scheduleCopy())?.let { stringResource(R.string.cause_named, it) },
                publishedAlertEffectLabel(alert.effect, scheduleCopy())?.let { stringResource(R.string.effect_named, it) },
            ).joinToString(" · ")
        if (causeEffect.isNotEmpty()) {
            Text(
                causeEffect,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val informedRoutes = alert.informedRoutes
        if (informedRoutes.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                informedRoutes.forEach { route ->
                    val shortName = route.shortName?.trim()?.takeIf { it.isNotEmpty() }
                    if (shortName != null) {
                        RouteBadge(label = shortName, color = route.color, textColor = route.textColor)
                    } else {
                        Text(route.id, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            informedRoutes.mapNotNull { it.longName?.trim()?.takeIf { name -> name.isNotEmpty() } }.distinct().forEach { longName ->
                Text(
                    longName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            informedRoutes.mapNotNull { publishedAgencyName(it.agencyName) }.distinct().forEach { agencyName ->
                Text(
                    agencyName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            informedRoutes.mapNotNull { publishedAgencyUrl(it.agencyUrl) }.distinct().forEach { agencyUrl ->
                Text(
                    stringResource(R.string.agency_url_value, agencyUrl),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            informedRoutes.mapNotNull { publishedAgencyLang(it.agencyLang) }.distinct().forEach { agencyLang ->
                Text(
                    stringResource(R.string.agency_lang_value, agencyLang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            informedRoutes.mapNotNull { it.externalId?.trim()?.takeIf { id -> id.isNotEmpty() } }.distinct().forEach { externalId ->
                Text(
                    stringResource(R.string.label_external_id_value, externalId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val routeLabels = alert.routeDisplayLabels()
        val stopLabels = alert.stopDisplayLabels()
        val routeStopCaption =
            buildString {
                if (informedRoutes.isEmpty() && routeLabels.isNotEmpty()) {
                    append(stringResource(R.string.routes_list, routeLabels.joinToString()))
                }
                if (stopLabels.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource(R.string.stops_list, stopLabels.joinToString()))
                }
            }
        if (routeStopCaption.isNotEmpty()) {
            Text(
                routeStopCaption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        alert.informedStops.mapNotNull { it.externalId?.trim()?.takeIf { id -> id.isNotEmpty() } }.distinct().forEach { externalId ->
            Text(
                stringResource(R.string.label_external_id_value, externalId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (alert.activeStart != null || alert.activeEnd != null) {
            Text(
                stringResource(
                    R.string.active_window,
                    alert.activeStart ?: "?",
                    alert.activeEnd ?: stringResource(R.string.open_window),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val source = alert.sourceTimestamp?.takeIf { it.isNotBlank() }
        if (source != null) {
            Text(
                stringResource(
                    R.string.source_received,
                    source,
                    alert.receivedAt?.takeIf { it.isNotBlank() } ?: stringResource(R.string.freshness_unknown).lowercase(),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        publishedProvenanceLabel(alert.provenance, scheduleCopy())?.let { provenance ->
            Text(
                provenance,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
        alert.informedRoutes.forEach { route ->
            val routeId = route.id.trim()
            if (routeId.isNotEmpty()) {
                TextButton(onClick = { onOpenRoute(routeId) }) {
                    Text(stringResource(R.string.alert_open_route, route.shortName?.trim()?.takeIf { it.isNotEmpty() } ?: routeId))
                }
            }
        }
        alert.informedStops.forEach { stop ->
            val stopId = stop.id.trim()
            if (stopId.isNotEmpty()) {
                val stopName = stop.name?.trim()?.takeIf { it.isNotEmpty() } ?: stopId
                TextButton(onClick = { onOpenStop(stopId, stopName) }) {
                    Text(stringResource(R.string.alert_open_stop, stopName))
                }
            }
        }
    }
}
