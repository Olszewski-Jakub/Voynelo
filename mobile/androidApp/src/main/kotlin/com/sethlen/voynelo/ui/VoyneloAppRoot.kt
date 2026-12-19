package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.sethlen.voynelo.R // pragma: allowlist secret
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
import com.sethlen.voynelo.ui.live.LiveHubScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.trip.TripDetailScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.stop.StopDetailScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.SettingsScreen // pragma: allowlist secret
import com.sethlen.voynelo.ui.vehicles.VehiclesScreen // pragma: allowlist secret
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Five primary destinations — Material 3 bottom-nav guidance (3–5). */
private enum class TopDest(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Nearby("nearby", R.string.tab_nearby, Icons.Filled.Place),
    Favourites("favourites", R.string.tab_favourites, Icons.Filled.Star),
    Search("search", R.string.tab_search, Icons.Filled.Search),
    Journey("journey", R.string.tab_plan, Icons.Filled.SwapCalls),
    Live("live", R.string.tab_live, Icons.Filled.DirectionsBus),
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
                            icon = {
                                Icon(dest.icon, contentDescription = null)
                            },
                            label = { Text(stringResource(dest.labelRes)) },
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
                        navController.navigate(stopDetailRoute(stopId, stopName))
                    },
                    onOpenSearch = {
                        navController.navigate(TopDest.Search.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenTrip = { tripId, serviceDate ->
                        navController.navigate(tripDetailRoute(tripId, serviceDate))
                    },
                    onOpenRoute = { routeId, serviceDate ->
                        navController.navigate(routeDetailRoute(routeId, serviceDate))
                    },
                )
            }
            composable(TopDest.Favourites.route) {
                FavouritesScreen(
                    onOpenStop = { stopId, stopName ->
                        navController.navigate(stopDetailRoute(stopId, stopName))
                    },
                    onOpenRoute = { routeId, serviceDate ->
                        navController.navigate(routeDetailRoute(routeId, serviceDate))
                    },
                    onOpenTrip = { tripId, serviceDate ->
                        navController.navigate(tripDetailRoute(tripId, serviceDate))
                    },
                    onOpenDestination = { stopId, stopName ->
                        navController.navigate(stopDetailRoute(stopId, stopName))
                    },
                )
            }
            composable(TopDest.Search.route) {
                SearchScreen(
                    onOpenStop = { stopId, stopName ->
                        navController.navigate(stopDetailRoute(stopId, stopName))
                    },
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId))
                    },
                )
            }
            composable(TopDest.Journey.route) {
                JourneyPlannerScreen(
                    onOpenTrip = { tripId, serviceDate ->
                        navController.navigate(tripDetailRoute(tripId, serviceDate))
                    },
                    onOpenStop = { stopId, stopName, serviceDate ->
                        navController.navigate(stopDetailRoute(stopId, stopName, serviceDate))
                    },
                    onOpenRoute = { routeId, serviceDate ->
                        navController.navigate(routeDetailRoute(routeId, serviceDate))
                    },
                )
            }
            composable(TopDest.Live.route) {
                LiveHubScreen(
                    onOpenVehicles = { navController.navigate("vehicles") },
                    onOpenAlerts = { navController.navigate("alerts") },
                    onOpenCoverage = { navController.navigate("coverage") },
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("vehicles") {
                VehiclesScreen(
                    onOpenTrip = { tripId ->
                        navController.navigate(tripDetailRoute(tripId))
                    },
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId))
                    },
                )
            }
            composable("alerts") {
                AlertsScreen(
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId))
                    },
                    onOpenStop = { stopId, stopName ->
                        navController.navigate(stopDetailRoute(stopId, stopName))
                    },
                )
            }
            composable("coverage") {
                CoverageScreen(
                    onOpenVehicles = {
                        navController.navigate("vehicles") {
                            launchSingleTop = true
                        }
                    },
                    onOpenAlerts = {
                        navController.navigate("alerts") {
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
                route = "stop/{stopId}?name={name}&serviceDate={serviceDate}",
                arguments =
                    listOf(
                        navArgument("stopId") { type = NavType.StringType },
                        navArgument("name") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("serviceDate") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { entry ->
                val stopId = entry.arguments?.getString("stopId")?.decode() ?: return@composable
                val name = entry.arguments?.getString("name")?.decode()
                val serviceDate = entry.arguments?.getString("serviceDate")?.decode()
                StopDetailScreen(
                    stopId = stopId,
                    stopName = name,
                    serviceDate = serviceDate,
                    onBack = { navController.popBackStack() },
                    onOpenDepartures = { id, stopName ->
                        navController.navigate(departuresRoute(id, stopName, serviceDate))
                    },
                    onOpenRoute = { routeId ->
                        navController.navigate(routeDetailRoute(routeId, serviceDate))
                    },
                )
            }
            composable(
                route = "departures/{stopId}?name={name}&serviceDate={serviceDate}",
                arguments =
                    listOf(
                        navArgument("stopId") { type = NavType.StringType },
                        navArgument("name") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("serviceDate") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { entry ->
                val stopId = entry.arguments?.getString("stopId")?.decode() ?: return@composable
                val name = entry.arguments?.getString("name")?.decode()
                val serviceDate = entry.arguments?.getString("serviceDate")?.decode()
                DeparturesScreen(
                    stopId = stopId,
                    stopName = name,
                    serviceDate = serviceDate,
                    onBack = { navController.popBackStack() },
                    onOpenRoute = { routeId, routeDate ->
                        navController.navigate(routeDetailRoute(routeId, routeDate))
                    },
                    onOpenTrip = { tripId, serviceDate ->
                        navController.navigate(tripDetailRoute(tripId, serviceDate))
                    },
                )
            }
            composable(
                route = "route/{routeId}?serviceDate={serviceDate}",
                arguments =
                    listOf(
                        navArgument("routeId") { type = NavType.StringType },
                        navArgument("serviceDate") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { entry ->
                val routeId = entry.arguments?.getString("routeId")?.decode() ?: return@composable
                val serviceDate = entry.arguments?.getString("serviceDate")?.decode()
                RouteDetailScreen(
                    routeId = routeId,
                    serviceDate = serviceDate,
                    onBack = { navController.popBackStack() },
                    onOpenTrip = { tripId, serviceDate ->
                        navController.navigate(tripDetailRoute(tripId, serviceDate))
                    },
                    onOpenStop = { stopId, stopName, stopDate ->
                        navController.navigate(stopDetailRoute(stopId, stopName, stopDate))
                    },
                )
            }
            composable(
                route = "trip/{tripId}?serviceDate={serviceDate}",
                arguments =
                    listOf(
                        navArgument("tripId") { type = NavType.StringType },
                        navArgument("serviceDate") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { entry ->
                val tripId = entry.arguments?.getString("tripId")?.decode() ?: return@composable
                val serviceDate = entry.arguments?.getString("serviceDate")?.decode()
                TripDetailScreen(
                    tripId = tripId,
                    serviceDate = serviceDate,
                    onBack = { navController.popBackStack() },
                    onOpenStop = { stopId, stopName, stopDate ->
                        navController.navigate(stopDetailRoute(stopId, stopName, stopDate))
                    },
                    onOpenRoute = { routeId, routeDate ->
                        navController.navigate(routeDetailRoute(routeId, routeDate))
                    },
                )
            }
        }
    }
}

private fun stopDetailRoute(
    stopId: String,
    stopName: String,
    serviceDate: String? = null,
): String {
    val base = "stop/${stopId.encode()}?name=${stopName.encode()}"
    return if (serviceDate.isNullOrBlank()) base else "$base&serviceDate=${serviceDate.encode()}"
}

private fun departuresRoute(
    stopId: String,
    stopName: String,
    serviceDate: String? = null,
): String {
    val base = "departures/${stopId.encode()}?name=${stopName.encode()}"
    return if (serviceDate.isNullOrBlank()) base else "$base&serviceDate=${serviceDate.encode()}"
}

private fun routeDetailRoute(
    routeId: String,
    serviceDate: String? = null,
): String =
    if (serviceDate.isNullOrBlank()) {
        "route/${routeId.encode()}"
    } else {
        "route/${routeId.encode()}?serviceDate=${serviceDate.encode()}"
    }

private fun tripDetailRoute(
    tripId: String,
    serviceDate: String? = null,
): String =
    if (serviceDate.isNullOrBlank()) {
        "trip/${tripId.encode()}"
    } else {
        "trip/${tripId.encode()}?serviceDate=${serviceDate.encode()}"
    }

private fun String.encode(): String = URLEncoder.encode(this, StandardCharsets.UTF_8)

private fun String.decode(): String = URLDecoder.decode(this, StandardCharsets.UTF_8)
