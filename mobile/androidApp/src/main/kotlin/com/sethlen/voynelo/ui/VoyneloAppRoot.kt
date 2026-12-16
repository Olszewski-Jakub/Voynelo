package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sethlen.voynelo.ui.alerts.AlertsScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.departures.DeparturesScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.favourites.FavouritesScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.JourneyPlannerScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.SettingsScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.vehicles.VehiclesScreen // pragma: allowlist secret
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private enum class TopDest(
    val route: String,
    val label: String,
) {
    Nearby("nearby", "Nearby"),
    Favourites("favourites", "Favourites"),
    Search("search", "Search"),
    Journey("journey", "Plan"),
    Vehicles("vehicles", "Vehicles"),
    Alerts("alerts", "Alerts"),
    Coverage("coverage", "Coverage"),
}

@Composable
fun VoyneloAppRoot(modifier: Modifier = Modifier) { // pragma: allowlist secret
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = TopDest.entries.any { currentRoute == it.route }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopDest.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            // Placeholder glyph is decorative; the visible label is the accessible name.
                            icon = {
                                Text(
                                    dest.label.take(1),
                                    modifier = Modifier.clearAndSetSemantics {},
                                )
                            },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopDest.Nearby.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(TopDest.Nearby.route) {
                NearbyScreen(
                    onOpenStop = { stopId, stopName ->
                        navController.navigate(departuresRoute(stopId, stopName))
                    },
                    onOpenSearch = {
                        navController.navigate(TopDest.Search.route) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(TopDest.Favourites.route) {
                FavouritesScreen(
                    onOpenStop = { stopId, stopName ->
                        navController.navigate(departuresRoute(stopId, stopName))
                    },
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId))
                    },
                )
            }
            composable(TopDest.Search.route) {
                SearchScreen(
                    onOpenStop = { stopId, stopName ->
                        navController.navigate(departuresRoute(stopId, stopName))
                    },
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId))
                    },
                )
            }
            composable(TopDest.Journey.route) {
                JourneyPlannerScreen()
            }
            composable(TopDest.Vehicles.route) {
                VehiclesScreen()
            }
            composable(TopDest.Alerts.route) {
                AlertsScreen()
            }
            composable(TopDest.Coverage.route) {
                CoverageScreen(
                    onOpenVehicles = {
                        navController.navigate(TopDest.Vehicles.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAlerts = {
                        navController.navigate(TopDest.Alerts.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSettings = {
                        navController.navigate("settings")
                    },
                )
            }
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "departures/{stopId}?name={name}",
                arguments =
                    listOf(
                        navArgument("stopId") { type = NavType.StringType },
                        navArgument("name") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { entry ->
                val stopId = entry.arguments?.getString("stopId")?.decode() ?: return@composable
                val name = entry.arguments?.getString("name")?.decode()
                DeparturesScreen(
                    stopId = stopId,
                    stopName = name,
                    onBack = { navController.popBackStack() },
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId))
                    },
                )
            }
            composable(
                route = "route/{routeId}",
                arguments = listOf(navArgument("routeId") { type = NavType.StringType }),
            ) { entry ->
                val routeId = entry.arguments?.getString("routeId")?.decode() ?: return@composable
                RouteDetailScreen(
                    routeId = routeId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun departuresRoute(
    stopId: String,
    stopName: String,
): String = "departures/${stopId.encode()}?name=${stopName.encode()}"

private fun routeDetailRoute(routeId: String): String = "route/${routeId.encode()}"

private fun String.encode(): String = URLEncoder.encode(this, StandardCharsets.UTF_8)

private fun String.decode(): String = URLDecoder.decode(this, StandardCharsets.UTF_8)
