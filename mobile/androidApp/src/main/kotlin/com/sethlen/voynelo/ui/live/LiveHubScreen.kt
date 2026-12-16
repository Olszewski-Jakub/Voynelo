package com.sethlen.voynelo.ui.live // pragma: allowlist secret

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Transit-style Live hub: vehicles + alerts + coverage/settings entry points.
 * Keeps the bottom bar to five destinations (Material 3 guidance).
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
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Live",
                        modifier = Modifier.semantics { heading() },
                    )
                },
                actions = {
                    TextButton(onClick = onOpenSettings) {
                        Text("Settings")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            item {
                Text(
                    text =
                        "Synthetic / local GTFS-RT by default. Live NTA polling stays off " +
                            "until explicitly enabled with a key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            item {
                Text(
                    "Realtime",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { heading() },
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Live vehicles") },
                    supportingContent = {
                        Text("GPS positions only when the feed reports LIVE_OPERATOR coordinates")
                    },
                    leadingContent = {
                        Icon(Icons.Filled.DirectionsBus, contentDescription = null)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenVehicles)
                            .semantics {
                                contentDescription = "Open live vehicles"
                            },
                )
            }
            item { HorizontalDivider() }
            item {
                ListItem(
                    headlineContent = { Text("Service alerts") },
                    supportingContent = { Text("Operator disruptions from the alerts feed") },
                    leadingContent = {
                        Icon(Icons.Filled.Warning, contentDescription = null)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAlerts)
                            .semantics {
                                contentDescription = "Open service alerts"
                            },
                )
            }
            item {
                Text(
                    "Data",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { heading() },
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Coverage") },
                    supportingContent = { Text("Regions, modes, attribution, licence status") },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCoverage)
                            .semantics {
                                contentDescription = "Open coverage"
                            },
                )
            }
            item { HorizontalDivider() }
            item {
                ListItem(
                    headlineContent = { Text("Settings and attribution") },
                    supportingContent = { Text("Privacy note and source licences") },
                    leadingContent = {
                        Icon(Icons.Filled.Info, contentDescription = null)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSettings)
                            .semantics {
                                contentDescription = "Open settings"
                            },
                )
            }
        }
    }
}
