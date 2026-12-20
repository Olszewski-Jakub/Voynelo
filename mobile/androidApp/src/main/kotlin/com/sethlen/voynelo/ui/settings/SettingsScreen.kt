package com.sethlen.voynelo.ui.settings // pragma: allowlist secret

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
import com.sethlen.voynelo.BuildConfig // pragma: allowlist secret
import com.sethlen.voynelo.data.map.MapStyleConfig // pragma: allowlist secret
import com.sethlen.voynelo.R // pragma: allowlist secret
import com.sethlen.voynelo.ui.localizedKnownCopy // pragma: allowlist secret
import com.sethlen.voynelo.ui.toUserMessage // pragma: allowlist secret
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val paneTitle = stringResource(R.string.settings_pane_title)
    val backDescription = stringResource(R.string.settings_back)

    Scaffold(
        modifier =
            modifier
                .fillMaxSize()
                .semantics { this.paneTitle = paneTitle },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = backDescription },
                    ) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            SettingsUiState.Loading ->
                LoadingView(
                    message = stringResource(R.string.settings_loading),
                    modifier = Modifier.padding(padding),
                )
            is SettingsUiState.Empty ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    PrivacySection(ui.privacyNote)
                    EmptyView(
                        title = stringResource(R.string.settings_empty_title),
                        body = localizedKnownCopy(ui.message),
                    )
                }
            is SettingsUiState.Error ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    PrivacySection(ui.privacyNote)
                    if (ui.offline) {
                        OfflineBanner(
                            message = stringResource(R.string.settings_offline),
                        )
                    }
                    ErrorView(
                        title = stringResource(R.string.settings_error_title),
                        message = ui.error.toUserMessage(),
                        onRetry = viewModel::refresh,
                    )
                }
            is SettingsUiState.Content ->
                SettingsContent(
                    ui = ui,
                    modifier = Modifier.padding(padding),
                )
        }
    }
}

@Composable
private fun SettingsContent(
    ui: SettingsUiState.Content,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PrivacySection(ui.privacyNote)
        }
        item {
            SectionHeading(
                title = stringResource(R.string.settings_preferences),
                body = stringResource(R.string.settings_preferences_body),
            )
            Text(
                stringResource(R.string.settings_units) + ": " + stringResource(R.string.settings_units_metric),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                stringResource(R.string.settings_appearance) + ": " + stringResource(R.string.settings_appearance_system),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        item {
            val mapConfig = MapStyleConfig.fromBuildConfig()
            SectionHeading(title = stringResource(R.string.settings_map), body = null)
            Text(
                stringResource(R.string.settings_renderer) + ": " + stringResource(R.string.settings_renderer_google),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            mapConfig?.attribution?.let { attribution ->
                Text(
                    attribution,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (mapConfig?.mapsApiKeyPresent != true) {
                Text(
                    stringResource(R.string.google_maps_key_required),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Text(
                stringResource(R.string.settings_map_body),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (ui.offline) {
            item {
                OfflineBanner()
            }
        }
        item {
            SectionHeading(
                title = stringResource(R.string.settings_about_title),
                body = stringResource(R.string.settings_about_body),
            )
            Text(
                stringResource(R.string.settings_product) + ": " + stringResource(R.string.app_name),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                stringResource(R.string.settings_developer) + ": Sethlen",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                stringResource(R.string.settings_version) + ": " + BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                stringResource(R.string.settings_tagline),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                stringResource(R.string.settings_independence),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                stringResource(R.string.settings_demo_data),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 12.dp).semantics { heading() },
            )
            Text(
                stringResource(R.string.settings_demo_body),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                stringResource(R.string.settings_api_base) + ": " + BuildConfig.API_BASE_URL,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (ui.publishedSchedules.isNotEmpty()) {
            item {
                SectionHeading(
                    title = stringResource(R.string.settings_published_schedules),
                    body = stringResource(R.string.settings_published_schedules_body),
                )
                ui.publishedSchedules.forEach { feed ->
                    Text(
                        stringResource(
                            R.string.settings_published_schedule_line,
                            feed.publisherName,
                            feed.providerId,
                            feed.feedId,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp),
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
        if (ui.coverageNotes.isNotEmpty()) {
            item {
                SectionHeading(title = stringResource(R.string.settings_coverage_notes), body = null)
                ui.coverageNotes.forEach { note ->
                    val localizedNote = localizedKnownCopy(note)
                    val coverageNoteA11y = stringResource(R.string.settings_coverage_note, localizedNote)
                    Text(
                        "• $localizedNote",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier =
                            Modifier
                                .padding(top = 4.dp)
                                .semantics { contentDescription = coverageNoteA11y },
                    )
                }
            }
        }
        items(ui.regions, key = { it.regionId }) { region ->
            RegionAttributionCard(region)
        }
        if (ui.capabilityErrors.isNotEmpty()) {
            item {
                SectionHeading(title = stringResource(R.string.settings_capabilities_warnings), body = null)
                ui.capabilityErrors.forEach { warning ->
                    val localizedWarning = localizedKnownCopy(warning)
                    Text(
                        localizedWarning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier =
                            Modifier
                                .padding(top = 4.dp)
                                .semantics { contentDescription = localizedWarning },
                    )
                }
            }
        }
        items(ui.capabilityLoads, key = { "caps-${it.regionId}" }) { caps ->
            CapabilitiesCard(caps)
        }
    }
}

@Composable
private fun PrivacySection(note: String) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
    ) {
        Text(stringResource(R.string.settings_privacy), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(
            stringResource(R.string.settings_privacy_no_account),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            stringResource(R.string.settings_privacy_local),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            localizedKnownCopy(note),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            stringResource(R.string.settings_privacy_location),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SectionHeading(
    title: String,
    body: String?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        if (body != null) {
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun RegionAttributionCard(region: SettingsRegionSection) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val regionA11y =
            stringResource(R.string.region_named, region.name) +
                if (region.syntheticLabelled) ", synthetic" else ""
        Text(
            region.name,
            style = MaterialTheme.typography.titleSmall,
            modifier =
                Modifier.semantics {
                    contentDescription = regionA11y
                    heading()
                },
        )
        Text(
            stringResource(R.string.settings_region_meta, region.regionId, region.countryCode, region.coveragePolicy),
            style = MaterialTheme.typography.bodySmall,
        )
        if (region.syntheticLabelled) {
            val syntheticA11y = stringResource(R.string.settings_synthetic_a11y, region.regionId)
            Text(
                stringResource(R.string.settings_synthetic),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
                modifier =
                    Modifier
                        .padding(top = 6.dp)
                        .semantics { contentDescription = syntheticA11y },
            )
        }
        if (region.attributions.isNotEmpty()) {
            Text(
                stringResource(R.string.settings_attributions),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
            region.attributions.forEach { attribution ->
                Text(
                    "• $attribution",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        region.providers.forEach { provider ->
            val providerLine =
                buildString {
                    append(stringResource(R.string.settings_provider_line, provider.name, provider.providerId))
                    provider.licenseStatus?.let {
                        append(stringResource(R.string.settings_provider_licence_line, it))
                    }
                    append(
                        stringResource(
                            R.string.settings_provider_live_line,
                            if (provider.liveFeedsVerified) {
                                stringResource(R.string.value_yes)
                            } else {
                                stringResource(R.string.value_no)
                            },
                        ),
                    )
                }
            val providerA11y =
                listOfNotNull(
                    providerLine,
                    provider.attribution?.takeIf { it.isNotBlank() },
                ).joinToString(". ")
            Text(
                providerLine,
                style = MaterialTheme.typography.bodySmall,
                modifier =
                    Modifier
                        .padding(top = 4.dp)
                        .semantics { contentDescription = providerA11y },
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

@Composable
private fun CapabilitiesCard(caps: SettingsCapabilitiesSection) {
    val capsA11y =
        buildList {
            add(stringResource(R.string.settings_capabilities_a11y, caps.regionId))
            if (caps.implemented.isNotEmpty()) {
                add(stringResource(R.string.settings_implemented, caps.implemented.map { capabilityCatalogLabel(it) }.joinToString()))
            }
            if (caps.planned.isNotEmpty()) {
                add(stringResource(R.string.settings_planned, caps.planned.map { capabilityCatalogLabel(it) }.joinToString()))
            }
            caps.licenseStatuses.forEach { row ->
                val liveVerified =
                    if (row.liveFeedsVerified) {
                        stringResource(R.string.value_yes)
                    } else {
                        stringResource(R.string.value_no)
                    }
                add(stringResource(R.string.settings_licence_a11y, row.providerId, row.licenseStatus, liveVerified))
            }
            caps.notes.forEach { note ->
                add(localizedKnownCopy(note))
            }
        }.joinToString(". ")
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = capsA11y },
    ) {
        Text(
            stringResource(R.string.settings_capabilities_region, caps.regionId),
            style = MaterialTheme.typography.titleSmall,
        )
        if (caps.implemented.isNotEmpty()) {
            val implementedLabels = caps.implemented.map { capabilityCatalogLabel(it) }.joinToString()
            Text(
                stringResource(R.string.settings_implemented, implementedLabels),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (caps.planned.isNotEmpty()) {
            val plannedLabels = caps.planned.map { capabilityCatalogLabel(it) }.joinToString()
            Text(
                stringResource(R.string.settings_planned, plannedLabels),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        caps.licenseStatuses.forEach { row ->
            val liveVerified =
                if (row.liveFeedsVerified) {
                    stringResource(R.string.value_yes)
                } else {
                    stringResource(R.string.value_no)
                }
            val licenceA11y =
                stringResource(
                    R.string.settings_licence_a11y,
                    row.providerId,
                    row.licenseStatus,
                    liveVerified,
                )
            Text(
                stringResource(R.string.settings_licence_line, row.providerId, row.licenseStatus) +
                    stringResource(R.string.settings_provider_live_line, liveVerified),
                style = MaterialTheme.typography.bodySmall,
                modifier =
                    Modifier
                        .padding(top = 4.dp)
                        .semantics { contentDescription = licenceA11y },
            )
        }
        caps.notes.forEach { note ->
            val localizedNote = localizedKnownCopy(note)
            Text(
                "• $localizedNote",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun capabilityCatalogLabel(token: String): String {
    val trimmed = token.trim()
    return when (trimmed) {
        "coverage" -> stringResource(R.string.coverage_title)
        "favourites_local" -> stringResource(R.string.favourites_title)
        "nearby_stops" -> stringResource(R.string.nearby_title)
        "search" -> stringResource(R.string.search_title)
        "departures" -> stringResource(R.string.departures_title)
        "journey_planning" -> stringResource(R.string.plan_title)
        "live_vehicles" -> stringResource(R.string.live_vehicles)
        "disruptions" -> stringResource(R.string.live_alerts)
        else -> trimmed
    }
}
