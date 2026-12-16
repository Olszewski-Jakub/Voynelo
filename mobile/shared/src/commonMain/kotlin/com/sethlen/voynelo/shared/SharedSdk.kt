package com.sethlen.voynelo.shared // pragma: allowlist secret

import at.florianschuster.control.Controller
import com.sethlen.voynelo.shared.data.ApiConfig // pragma: allowlist secret
import com.sethlen.voynelo.shared.di.sharedModule // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetRouteDetailUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.KoinAppDeclaration

object SharedSdk {
    private var started = false // pragma: allowlist secret
 // pragma: allowlist secret
    fun start(
        apiBaseUrl: String,
        appDeclaration: KoinAppDeclaration = {},
    ): Koin {
        if (started) {
            stopKoin()
        }
        val koin =
            startKoin {
                appDeclaration()
                modules(sharedModule(ApiConfig(apiBaseUrl)))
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

    fun getNearbyStopsUseCase(koin: Koin): GetNearbyStopsUseCase = koin.get()

    fun getStopDeparturesUseCase(koin: Koin): GetStopDeparturesUseCase = koin.get()

    fun searchScheduleUseCase(koin: Koin): SearchScheduleUseCase = koin.get()

    fun getRouteDetailUseCase(koin: Koin): GetRouteDetailUseCase = koin.get()

    fun planJourneyUseCase(koin: Koin): PlanJourneyUseCase = koin.get()

    fun getVehiclePositionsUseCase(koin: Koin): GetVehiclePositionsUseCase = koin.get()

    fun getServiceAlertsUseCase(koin: Koin): GetServiceAlertsUseCase = koin.get()
}
