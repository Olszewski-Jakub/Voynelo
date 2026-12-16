package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.local.favouritesDatabaseBuilder // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration

/**
 * iOS entry for SharedSdk that always attaches the Room favourites database.
 * Favourites stay in the app Documents directory; never synced to a server.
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

    fun planJourneyUseCase(apiBaseUrl: String): PlanJourneyUseCase =
        SharedSdk.planJourneyUseCase(start(apiBaseUrl))

    fun vehiclePositionsUseCase(apiBaseUrl: String): GetVehiclePositionsUseCase =
        SharedSdk.getVehiclePositionsUseCase(start(apiBaseUrl))

    fun serviceAlertsUseCase(apiBaseUrl: String): GetServiceAlertsUseCase =
        SharedSdk.getServiceAlertsUseCase(start(apiBaseUrl))
}
