package com.sethlen.voynelo.di // pragma: allowlist secret

import com.sethlen.voynelo.ui.alerts.AlertsViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.departures.DeparturesViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.favourites.FavouritesViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.JourneyPlannerViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.NearbyViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.route.RouteDetailViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.trip.TripDetailViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.stop.StopDetailViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.search.SearchViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.settings.SettingsViewModel // pragma: allowlist secret
import com.sethlen.voynelo.ui.vehicles.VehiclesViewModel // pragma: allowlist secret
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Android-only DI. Schedule + journey + realtime use cases come from SharedSdk.
 */
val androidModule =
    module {
        viewModel { NearbyViewModel(get(), get(), get()) }
        viewModel { FavouritesViewModel(get(), get(), get(), get()) }
        viewModel { SearchViewModel(get(), get(), get()) }
        viewModel { JourneyPlannerViewModel(get(), get(), get(), get(), get()) }
        viewModel { VehiclesViewModel(get()) }
        viewModel { AlertsViewModel(get()) }
        viewModel { SettingsViewModel(get(), get()) }
        viewModel { params ->
            DeparturesViewModel(
                getStopDepartures = get(),
                favouritesRepository = get(),
                stopIdRaw = params.get(),
                stopNameHint = params.getOrNull(),
                initialServiceDate = params.getOrNull(),
            )
        }
        viewModel { params ->
            StopDetailViewModel(
                getStopDetail = get(),
                favouritesRepository = get(),
                stopIdRaw = params.get(),
                getStopDepartures = get(),
                initialServiceDate = params.getOrNull(),
            )
        }
        viewModel { params ->
            RouteDetailViewModel(
                getRouteDetail = get(),
                getRouteDepartures = get(),
                routeIdRaw = params.get(),
                initialServiceDate = params.getOrNull(),
            )
        }
        viewModel { params ->
            TripDetailViewModel(
                getTripDetail = get(),
                tripIdRaw = params.get(),
                serviceDateRaw = params.getOrNull(),
            )
        }
    }
