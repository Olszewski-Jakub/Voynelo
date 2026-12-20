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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.shared.SharedSdk // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.publishedAgencyUrl // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageUiState // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import org.koin.compose.koinInject
import org.koin.core.Koin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverageScreen(
    onOpenVehicles: (() -> Unit)? = null,
    onOpenAlerts: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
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
                title = { Text(stringResource(R.string.live_coverage), modifier = Modifier.semantics { heading() }) },
                actions = {
                    if (onOpenSettings != null) {
                        val settingsA11y = stringResource(R.string.coverage_open_settings)
                        TextButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.semantics { contentDescription = settingsA11y },
                        ) {
                            Text(
                                stringResource(R.string.coverage_about),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
            )
        },
    ) { padding ->
        when (val ui = state) {
            CoverageUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.coverage_loading),
                    modifier = Modifier.padding(padding),
                )
            CoverageUiState.Empty ->
                EmptyView(
                    title = stringResource(R.string.coverage_empty_title),
                    body = stringResource(R.string.coverage_empty_body),
                    modifier = Modifier.padding(padding),
                )
            is CoverageUiState.Error ->
                ErrorView(
                    title = stringResource(R.string.coverage_error_title),
                    message = ui.error.toUserMessage(),
                    onRetry = { controller.dispatch(CoverageAction.Refresh) },
                    modifier = Modifier.padding(padding),
                )
            is CoverageUiState.Content ->
                CoverageContent(
                    state = ui,
                    onOpenVehicles = onOpenVehicles,
                    onOpenAlerts = onOpenAlerts,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun CoverageContent(
    state: CoverageUiState.Content,
    onOpenVehicles: (() -> Unit)?,
    onOpenAlerts: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                stringResource(R.string.coverage_heading),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.coverage_intro),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            if (onOpenVehicles != null || onOpenAlerts != null) {
                Text(
                    stringResource(R.string.coverage_realtime),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
                if (onOpenVehicles != null) {
                    val vehiclesA11y = stringResource(R.string.coverage_open_vehicles)
                    TextButton(
                        onClick = onOpenVehicles,
                        modifier = Modifier.semantics { contentDescription = vehiclesA11y },
                    ) {
                        Text(stringResource(R.string.live_vehicles))
                    }
                }
                if (onOpenAlerts != null) {
                    val alertsA11y = stringResource(R.string.coverage_open_alerts)
                    TextButton(
                        onClick = onOpenAlerts,
                        modifier = Modifier.semantics { contentDescription = alertsA11y },
                    ) {
                        Text(stringResource(R.string.live_alerts))
                    }
                }
            }
        }
        items(state.coverage.regions, key = { it.id }) { region ->
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
            ) {
                val regionA11y = stringResource(R.string.region_named, region.name)
                Text(
                    region.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier =
                        Modifier.semantics {
                            contentDescription = regionA11y
                            heading()
                        },
                )
                Text(
                    stringResource(
                        R.string.coverage_region_meta,
                        region.countryCode,
                        region.timeZone,
                        region.providers.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                region.providers.forEach { provider ->
                    val verifiedLabel =
                        if (provider.liveFeedsVerified) {
                            stringResource(R.string.settings_verified)
                        } else {
                            stringResource(R.string.settings_not_verified)
                        }
                    val providerLine =
                        buildString {
                            append(stringResource(R.string.settings_provider_line, provider.name, provider.id))
                            provider.licenseStatus?.trim()?.takeIf { it.isNotEmpty() }?.let { licence ->
                                append(stringResource(R.string.settings_provider_licence_line, licence))
                            }
                            append(stringResource(R.string.coverage_provider_feeds, provider.feedCount))
                            append(stringResource(R.string.coverage_provider_live_polling, provider.livePollingEnabledFeeds))
                            append(stringResource(R.string.coverage_provider_verified_line, verifiedLabel))
                        }
                    Text(
                        providerLine,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    provider.attribution?.takeIf { it.isNotBlank() }?.let { attribution ->
                        Text(
                            attribution,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                        )
                    }
                }
            }
        }
        val published =
            state.coverage.publishedSchedules.mapNotNull { feed ->
                val name = feed.publisherName.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                feed.copy(
                    publisherName = name,
                    publisherUrl = publishedAgencyUrl(feed.publisherUrl),
                    feedVersion = feed.feedVersion?.trim()?.takeIf { it.isNotEmpty() },
                    feedLang = feed.feedLang?.trim()?.takeIf { it.isNotEmpty() },
                    feedStartDate = feed.feedStartDate?.trim()?.takeIf { it.isNotEmpty() },
                    feedEndDate = feed.feedEndDate?.trim()?.takeIf { it.isNotEmpty() },
                )
            }
        if (published.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.settings_published_schedules),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
                Text(
                    stringResource(R.string.settings_published_schedules_body),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
                published.forEach { feed ->
                    Text(
                        stringResource(
                            R.string.settings_published_schedule_line,
                            feed.publisherName,
                            feed.providerId,
                            feed.feedId,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    feed.publisherUrl?.let { url ->
                        Text(
                            stringResource(R.string.agency_url_value, url),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    feed.feedVersion?.let { version ->
                        Text(
                            stringResource(R.string.settings_published_feed_version, version),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    feed.feedLang?.let { lang ->
                        Text(
                            stringResource(R.string.settings_published_feed_lang, lang),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (feed.feedStartDate != null || feed.feedEndDate != null) {
                        Text(
                            stringResource(
                                R.string.settings_published_feed_dates,
                                feed.feedStartDate ?: stringResource(R.string.freshness_unknown),
                                feed.feedEndDate ?: stringResource(R.string.freshness_unknown),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
