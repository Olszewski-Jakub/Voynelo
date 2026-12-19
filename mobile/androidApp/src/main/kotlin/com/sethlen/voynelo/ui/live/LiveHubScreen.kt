package com.sethlen.voynelo.ui.live // pragma: allowlist secret

import com.sethlen.voynelo.R // pragma: allowlist secret

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Transit-style Live hub: vehicles + alerts + coverage/settings entry points.
 * Keeps the bottom bar to five destinations (Material 3 guidance).
 * Surfaces use tonal elevation — not heavy cards — for a Citymapper/Transit glance feel // pragma: allowlist secret
 * with Voynelo teal branding from the Material 3 theme. // pragma: allowlist secret
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveHubScreen(
    onOpenVehicles: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenCoverage: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settingsDescription = stringResource(R.string.open_settings)
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.tab_live),
                        modifier = Modifier.semantics { heading() },
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.semantics { contentDescription = settingsDescription },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text =
                        stringResource(R.string.live_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            item {
                LiveHubSection(title = stringResource(R.string.live_section_realtime)) {
                    LiveHubRow(
                        title = stringResource(R.string.live_vehicles),
                        subtitle = stringResource(R.string.live_vehicles_subtitle),
                        icon = Icons.Filled.DirectionsBus,
                        contentDescription = stringResource(R.string.open_live_vehicles),
                        onClick = onOpenVehicles,
                    )
                    LiveHubRow(
                        title = stringResource(R.string.live_alerts),
                        subtitle = stringResource(R.string.live_alerts_subtitle),
                        icon = Icons.Filled.Campaign,
                        contentDescription = stringResource(R.string.open_service_alerts),
                        onClick = onOpenAlerts,
                    )
                }
            }
            item {
                LiveHubSection(title = stringResource(R.string.live_section_data)) {
                    LiveHubRow(
                        title = stringResource(R.string.live_coverage),
                        subtitle = stringResource(R.string.live_coverage_subtitle),
                        icon = Icons.Filled.Public,
                        contentDescription = stringResource(R.string.open_coverage),
                        onClick = onOpenCoverage,
                    )
                    LiveHubRow(
                        title = stringResource(R.string.settings_pane_title),
                        subtitle = stringResource(R.string.live_settings_subtitle),
                        icon = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.open_settings),
                        onClick = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveHubSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier
                    .padding(bottom = 8.dp)
                    .semantics { heading() },
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun LiveHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    ListItem(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { this.contentDescription = contentDescription },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        supportingContent = { Text(subtitle) },
        colors =
            ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
    ) {
        Text(title)
    }
}
