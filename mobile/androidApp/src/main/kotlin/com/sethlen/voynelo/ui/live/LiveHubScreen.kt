package com.sethlen.voynelo.ui.live // pragma: allowlist secret

import androidx.compose.foundation.clickable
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
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Live",
                        modifier = Modifier.semantics { heading() },
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.semantics { contentDescription = "Open settings" },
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
                        "Synthetic / local GTFS-RT by default. Live NTA polling stays off " +
                            "until explicitly enabled with a key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            item {
                LiveHubSection(title = "Realtime") {
                    LiveHubRow(
                        title = "Live vehicles",
                        subtitle = "GPS positions only when the feed reports LIVE_OPERATOR coordinates",
                        icon = Icons.Filled.DirectionsBus,
                        contentDescription = "Open live vehicles",
                        onClick = onOpenVehicles,
                    )
                    LiveHubRow(
                        title = "Service alerts",
                        subtitle = "Operator disruptions from the alerts feed",
                        icon = Icons.Filled.Campaign,
                        contentDescription = "Open service alerts",
                        onClick = onOpenAlerts,
                    )
                }
            }
            item {
                LiveHubSection(title = "Data") {
                    LiveHubRow(
                        title = "Coverage",
                        subtitle = "Regions, modes, attribution, licence status",
                        icon = Icons.Filled.Public,
                        contentDescription = "Open coverage",
                        onClick = onOpenCoverage,
                    )
                    LiveHubRow(
                        title = "Settings and attribution",
                        subtitle = "Privacy note and source licences",
                        icon = Icons.Filled.Settings,
                        contentDescription = "Open settings",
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
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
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
        colors =
            ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .semantics { this.contentDescription = contentDescription },
    )
}
