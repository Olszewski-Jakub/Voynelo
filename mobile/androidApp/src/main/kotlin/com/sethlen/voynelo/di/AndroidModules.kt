package com.sethlen.voynelo.di // pragma: allowlist secret

import com.sethlen.voynelo.data.schedule.JourneyApi // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.KtorJourneyApi // pragma: allowlist secret
import com.sethlen.voynelo.ui.departures.DeparturesViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.JourneyPlannerViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchViewModel // pragma: allowlist secret
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Android-only DI. Schedule nearby/departures/search/route come from SharedSdk (T4-KMP).
 * Journey plan remains Android-local until a shared journey use case exists.
 */
val androidModule =
    module {
        single<JourneyApi> { KtorJourneyApi(get()) }
        viewModel { NearbyViewModel(get(), get()) }
        viewModel { SearchViewModel(get()) }
        viewModel { JourneyPlannerViewModel(get()) }
        viewModel { params ->
            DeparturesViewModel(
                getStopDepartures = get(),
                favouritesStore = get(),
                stopIdRaw = params.get(),
                stopNameHint = params.getOrNull(),
            )
        }
        viewModel { params ->
            RouteDetailViewModel(
                getRouteDetail = get(),
                routeIdRaw = params.get(),
            )
        }
    }
