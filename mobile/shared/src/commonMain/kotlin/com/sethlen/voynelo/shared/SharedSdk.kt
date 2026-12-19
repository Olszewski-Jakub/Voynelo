package com.sethlen.voynelo.shared // pragma: allowlist secret

import at.florianschuster.control.Controller
import com.sethlen.voynelo.shared.data.ApiConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCachePolicy // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.VoyneloDatabase // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.buildVoyneloDatabase // pragma: allowlist secret
import com.sethlen.voynelo.shared.di.sharedModule // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetDisruptionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.DeparturesAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.DeparturesUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.NearbyAction // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.NearbyUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.createCoverageController // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.createDeparturesController // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.createNearbyController // pragma: allowlist secret
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

object SharedSdk {
    private var started = false // pragma: allowlist secret

    /**
     * @param databaseBuilder optional Room builder from the platform host. When null,
     * favourites and schedule cache stay in-memory for the process (still local-only).
     */
    fun start(
        apiBaseUrl: String,
        databaseBuilder: RoomDatabase.Builder<VoyneloDatabase>? = null, // pragma: allowlist secret
        appDeclaration: KoinAppDeclaration = {},
    ): Koin {
        if (started) {
            stopKoin()
        }
        val persistence =
            module {
                if (databaseBuilder != null) {
                    single<VoyneloDatabase> { buildVoyneloDatabase(databaseBuilder) } // pragma: allowlist secret
                }
            }
        val koin =
            startKoin {
                appDeclaration()
                modules(persistence, sharedModule(ApiConfig(apiBaseUrl)))
            }.koin
        started = true
        return koin
    }

    fun coverageController(
        koin: Koin,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ): Controller<CoverageAction, CoverageUiState> =
        scope.createCoverageController(koin.get())

    fun nearbyController(
        koin: Koin,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ): Controller<NearbyAction, NearbyUiState> =
        scope.createNearbyController(koin.get())

    fun departuresController(
        koin: Koin,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    ): Controller<DeparturesAction, DeparturesUiState> =
        scope.createDeparturesController(koin.get())

    fun getCoverageUseCase(koin: Koin): GetCoverageUseCase = koin.get()

    fun getCapabilitiesUseCase(koin: Koin): GetCapabilitiesUseCase = koin.get()

    fun getNearbyStopsUseCase(koin: Koin): GetNearbyStopsUseCase = koin.get()

    fun getStopDeparturesUseCase(koin: Koin): GetStopDeparturesUseCase = koin.get()

    fun getRouteDeparturesFetchUseCase(koin: Koin): GetRouteDeparturesFetchUseCase = koin.get()

    fun searchScheduleUseCase(koin: Koin): SearchScheduleUseCase = koin.get()

    fun searchScheduleFetchUseCase(koin: Koin): SearchScheduleFetchUseCase = koin.get()

    fun getRouteDetailUseCase(koin: Koin): GetRouteDetailUseCase = koin.get()

    fun getRouteDetailFetchUseCase(koin: Koin): GetRouteDetailFetchUseCase = koin.get()

    fun getTripDetailUseCase(koin: Koin): GetTripDetailUseCase = koin.get()

    fun getTripDetailFetchUseCase(koin: Koin): GetTripDetailFetchUseCase = koin.get()

    fun getStopDetailFetchUseCase(koin: Koin): GetStopDetailFetchUseCase = koin.get()

    fun planJourneyUseCase(koin: Koin): PlanJourneyUseCase = koin.get()

    fun getVehiclePositionsUseCase(koin: Koin): GetVehiclePositionsUseCase = koin.get()

    fun getServiceAlertsUseCase(koin: Koin): GetServiceAlertsUseCase = koin.get()

    fun getViewportVehiclesUseCase(koin: Koin): GetViewportVehiclesUseCase = koin.get()

    fun getDisruptionsUseCase(koin: Koin): GetDisruptionsUseCase = koin.get()

    fun favouritesRepository(koin: Koin): FavouritesRepository = koin.get()

    fun scheduleCachePolicy(koin: Koin): ScheduleCachePolicy = koin.get()

    fun observeFavouriteStops(koin: Koin): Flow<List<FavouriteStop>> =
        favouritesRepository(koin).observeStops()

    fun observeFavouriteRoutes(koin: Koin): Flow<List<FavouriteRoute>> =
        favouritesRepository(koin).observeRoutes()

    suspend fun listFavouriteStops(koin: Koin): List<FavouriteStop> =
        favouritesRepository(koin).listStops()

    suspend fun listFavouriteRoutes(koin: Koin): List<FavouriteRoute> =
        favouritesRepository(koin).listRoutes()

    suspend fun addFavouriteStop(
        koin: Koin,
        stopId: String,
        name: String,
        providerId: String? = null,
        feedId: String? = null,
    ) {
        favouritesRepository(koin).addStop(stopId, name, providerId, feedId)
    }

    suspend fun removeFavouriteStop(
        koin: Koin,
        stopId: String,
    ) {
        favouritesRepository(koin).removeStop(stopId)
    }

    suspend fun addFavouriteRoute(
        koin: Koin,
        routeId: String,
        shortName: String? = null,
        longName: String? = null,
        providerId: String? = null,
        feedId: String? = null,
    ) {
        favouritesRepository(koin).addRoute(routeId, shortName, longName, providerId, feedId)
    }

    suspend fun removeFavouriteRoute(
        koin: Koin,
        routeId: String,
    ) {
        favouritesRepository(koin).removeRoute(routeId)
    }

    suspend fun reorderFavouriteStops(
        koin: Koin,
        orderedIds: List<String>,
    ) {
        favouritesRepository(koin).reorderStops(orderedIds)
    }

    suspend fun reorderFavouriteRoutes(
        koin: Koin,
        orderedIds: List<String>,
    ) {
        favouritesRepository(koin).reorderRoutes(orderedIds)
    }
}
