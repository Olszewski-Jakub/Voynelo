package com.sethlen.voynelo.shared.di // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.ApiConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.CapabilitiesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.CoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.EpochClock // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.HttpClientFactory // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.JourneyRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorCapabilitiesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorCoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorJourneyRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorRealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.KtorScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesStore // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.FavouritesStoreAdapter // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.InMemoryScheduleCache // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.RoomFavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.RoomScheduleCache // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCache // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.ScheduleCachePolicy // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.local.VoyneloDatabase // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.platformEpochClock // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetTripDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetDisruptionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleFetchUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.SearchScheduleUseCase // pragma: allowlist secret
import org.koin.core.module.Module
import org.koin.dsl.module

fun sharedModule(apiConfig: ApiConfig): Module =
    module {
        single { apiConfig }
        single { HttpClientFactory.create(get()) }
        single<EpochClock> { platformEpochClock() }
        single { ScheduleCachePolicy() }
        single<CoverageRepository> { KtorCoverageRepository(get()) }
        single { GetCoverageUseCase(get()) }
        single<CapabilitiesRepository> { KtorCapabilitiesRepository(get()) }
        single { GetCapabilitiesUseCase(get()) }
        single<ScheduleCache> {
            val db = getOrNull<VoyneloDatabase>() // pragma: allowlist secret
            if (db != null) {
                RoomScheduleCache(db.scheduleCacheDao())
            } else {
                InMemoryScheduleCache()
            }
        }
        single<ScheduleRepository> { KtorScheduleRepository(get(), get(), get(), get()) }
        single { GetNearbyStopsUseCase(get()) }
        single { GetStopDeparturesUseCase(get()) }
        single { SearchScheduleUseCase(get()) }
        single { SearchScheduleFetchUseCase(get()) }
        single { GetRouteDetailUseCase(get()) }
        single { GetRouteDetailFetchUseCase(get()) }
        single { GetRouteDeparturesUseCase(get()) }
        single { GetRouteDeparturesFetchUseCase(get()) }
        single { GetTripDetailUseCase(get()) }
        single { GetTripDetailFetchUseCase(get()) }
        single { GetStopDetailUseCase(get()) }
        single { GetStopDetailFetchUseCase(get()) }
        single<JourneyRepository> { KtorJourneyRepository(get()) }
        single { PlanJourneyUseCase(get()) }
        single<RealtimeRepository> { KtorRealtimeRepository(get()) }
        single { GetVehiclePositionsUseCase(get()) }
        single { GetServiceAlertsUseCase(get()) }
        single { GetViewportVehiclesUseCase(get()) }
        single { GetDisruptionsUseCase(get()) }
        single<FavouritesRepository> {
            val db = getOrNull<VoyneloDatabase>() // pragma: allowlist secret
            if (db != null) {
                RoomFavouritesRepository(db.favouritesDao(), get())
            } else {
                InMemoryFavouritesRepository(get())
            }
        }
        single<FavouritesStore> { FavouritesStoreAdapter(get()) }
    }
