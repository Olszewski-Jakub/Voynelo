package com.sethlen.voynelo.ui // pragma: allowlist secret

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun VoyneloAppRoot(modifier: Modifier = Modifier) { // pragma: allowlist secret
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "coverage",
        modifier = modifier,
    ) {
        composable("coverage") {
            CoverageScreen(onOpenNearby = { navController.navigate("nearby") })
        }
        composable("nearby") {
            NearbyScreen(onBack = { navController.popBackStack() })
        }
    }
}
