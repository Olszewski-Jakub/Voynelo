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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethlen.voynelo.ui.components.EmptyView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.ErrorView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.LoadingView // pragma: allowlist secret
import com.sethlen.voynelo.ui.components.OfflineBanner // pragma: allowlist secret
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

    Scaffold(
        modifier =
            modifier
                .fillMaxSize()
                .semantics { paneTitle = "Settings and attribution" },
        topBar = {
            TopAppBar(
                title = { Text("Settings & attribution", modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = "Back to coverage" },
                    ) {
                        Text("Back")
                    }
                },
            )
        },
    ) { padding ->
        when (val ui = state) {
            SettingsUiState.Loading ->
                LoadingView(
                    message = "Loading attribution…",
                    modifier = Modifier.padding(padding),
                )
            is SettingsUiState.Empty ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    PrivacySection(ui.privacyNote)
                    EmptyView(
                        title = "No attribution available",
                        body = ui.message,
                    )
                }
            is SettingsUiState.Error ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    PrivacySection(ui.privacyNote)
                    if (ui.offline) {
                        OfflineBanner(
                            message =
                                "Offline — cannot refresh coverage or capabilities. " +
                                    "Privacy notes remain available locally.",
                        )
                    }
                    ErrorView(
                        title = "Could not load attribution",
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
                title = "Preferences",
                body =
                    "Distances and walking use metric units (metres). " +
                        "Copy is English and ready for additional languages. " +
                        "TalkBack labels, large text, and system dark mode are supported.",
            )
        }
        if (ui.offline) {
            item {
                OfflineBanner()
            }
        }
        item {
            SectionHeading(
                title = "About this build",
                body =
                    "Attribution and licence status come from coverage and capabilities APIs. " +
                        "Live NTA polling is not enabled in this client.",
            )
        }
        if (ui.coverageNotes.isNotEmpty()) {
            item {
                SectionHeading(title = "Coverage notes", body = null)
                ui.coverageNotes.forEach { note ->
                    Text(
                        "• $note",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier =
                            Modifier
                                .padding(top = 4.dp)
                                .semantics { contentDescription = "Coverage note: $note" },
                    )
                }
            }
        }
        items(ui.regions, key = { it.regionId }) { region ->
            RegionAttributionCard(region)
        }
        if (ui.capabilityErrors.isNotEmpty()) {
            item {
                SectionHeading(title = "Capabilities warnings", body = null)
                ui.capabilityErrors.forEach { warning ->
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier =
                            Modifier
                                .padding(top = 4.dp)
                                .semantics { contentDescription = warning },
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
        Text("Privacy", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(
            note,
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
        Text(
            region.name,
            style = MaterialTheme.typography.titleSmall,
            modifier =
                Modifier.semantics {
                    contentDescription =
                        "Region ${region.name}" +
                            if (region.syntheticLabelled) ", synthetic" else ""
                    heading()
                },
        )
        Text(
            "${region.regionId} · ${region.countryCode} · policy ${region.coveragePolicy}",
            style = MaterialTheme.typography.bodySmall,
        )
        if (region.syntheticLabelled) {
            Text(
                "SYNTHETIC — not live operator coverage.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
                modifier =
                    Modifier
                        .padding(top = 6.dp)
                        .semantics {
                            contentDescription =
                                "Synthetic disclaimer for region ${region.regionId}"
                        },
            )
        }
        if (region.attributions.isNotEmpty()) {
            Text(
                "Attributions",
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
            Text(
                buildString {
                    append("• ${provider.name} (${provider.providerId})")
                    provider.licenseStatus?.let { append(" — licence: $it") }
                    append(" — live verified: ${provider.liveFeedsVerified}")
                },
                style = MaterialTheme.typography.bodySmall,
                modifier =
                    Modifier
                        .padding(top = 4.dp)
                        .semantics {
                            contentDescription =
                                "Provider ${provider.name}, licence ${provider.licenseStatus ?: "unknown"}"
                        },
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
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Capabilities for region ${caps.regionId}" },
    ) {
        Text(
            "Capabilities · ${caps.regionId}",
            style = MaterialTheme.typography.titleSmall,
        )
        if (caps.implemented.isNotEmpty()) {
            Text(
                "Implemented: ${caps.implemented.joinToString()}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (caps.planned.isNotEmpty()) {
            Text(
                "Planned (not claimed live): ${caps.planned.joinToString()}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        caps.licenseStatuses.forEach { row ->
            Text(
                "• ${row.providerId}: ${row.licenseStatus} (liveFeedsVerified=${row.liveFeedsVerified})",
                style = MaterialTheme.typography.bodySmall,
                modifier =
                    Modifier
                        .padding(top = 4.dp)
                        .semantics {
                            contentDescription =
                                "Licence status for ${row.providerId}: ${row.licenseStatus}"
                        },
            )
        }
        caps.notes.forEach { note ->
            Text(
                "• $note",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
