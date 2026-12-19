package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.local.favouritesDatabaseBuilder // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetDisruptionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration

/**
 * iOS entry for SharedSdk that always attaches the Room favourites database.
 * Favourites stay in the app Documents directory; never synced to a server.
 * Schedule cache (nearby/departures) uses the same Room graph so CACHE/STALE
 * provenance is available to SwiftUI without inventing data.
 */
object SharedSdkIos { // pragma: allowlist secret
    fun start(
        apiBaseUrl: String,
        appDeclaration: KoinAppDeclaration = {},
    ): Koin =
        SharedSdk.start(
            apiBaseUrl = apiBaseUrl,
            databaseBuilder = favouritesDatabaseBuilder(),
            appDeclaration = appDeclaration,
        )

    fun favouritesFacade(apiBaseUrl: String): FavouritesIosFacade {
        val koin = start(apiBaseUrl)
        return FavouritesIosFacade(SharedSdk.favouritesRepository(koin))
    }

    fun coverageUseCase(apiBaseUrl: String): GetCoverageUseCase =
        SharedSdk.getCoverageUseCase(start(apiBaseUrl))

    fun capabilitiesUseCase(apiBaseUrl: String): GetCapabilitiesUseCase =
        SharedSdk.getCapabilitiesUseCase(start(apiBaseUrl))

    fun planJourneyUseCase(apiBaseUrl: String): PlanJourneyUseCase =
        SharedSdk.planJourneyUseCase(start(apiBaseUrl))

    fun vehiclePositionsUseCase(apiBaseUrl: String): GetVehiclePositionsUseCase =
        SharedSdk.getVehiclePositionsUseCase(start(apiBaseUrl))

    fun serviceAlertsUseCase(apiBaseUrl: String): GetServiceAlertsUseCase =
        SharedSdk.getServiceAlertsUseCase(start(apiBaseUrl))

    fun viewportVehiclesUseCase(apiBaseUrl: String): GetViewportVehiclesUseCase =
        SharedSdk.getViewportVehiclesUseCase(start(apiBaseUrl))

    fun disruptionsUseCase(apiBaseUrl: String): GetDisruptionsUseCase =
        SharedSdk.getDisruptionsUseCase(start(apiBaseUrl))

    fun nearbyStopsUseCase(apiBaseUrl: String): GetNearbyStopsUseCase =
        SharedSdk.getNearbyStopsUseCase(start(apiBaseUrl))

    fun stopDeparturesUseCase(apiBaseUrl: String): GetStopDeparturesUseCase =
        SharedSdk.getStopDeparturesUseCase(start(apiBaseUrl))

    fun routeDeparturesFetchUseCase(apiBaseUrl: String): GetRouteDeparturesFetchUseCase =
        SharedSdk.getRouteDeparturesFetchUseCase(start(apiBaseUrl))

    fun routeDetailFetchUseCase(apiBaseUrl: String): GetRouteDetailFetchUseCase =
        SharedSdk.getRouteDetailFetchUseCase(start(apiBaseUrl))

    fun tripDetailFetchUseCase(apiBaseUrl: String): GetTripDetailFetchUseCase =
        SharedSdk.getTripDetailFetchUseCase(start(apiBaseUrl))

    fun stopDetailFetchUseCase(apiBaseUrl: String): GetStopDetailFetchUseCase =
        SharedSdk.getStopDetailFetchUseCase(start(apiBaseUrl))

    fun searchScheduleFetchUseCase(apiBaseUrl: String): SearchScheduleFetchUseCase =
        SharedSdk.searchScheduleFetchUseCase(start(apiBaseUrl))
}
