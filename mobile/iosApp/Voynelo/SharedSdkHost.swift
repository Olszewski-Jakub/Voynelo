import Foundation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Single iOS entry for SharedSdk. Always starts with Room favourites persistence
/// (`favouritesDatabaseBuilder`) so Coverage/Journey/Favourites/Realtime share one Koin graph.
enum SharedSdkHost {
    static var apiBaseUrl: String {
        ProcessInfo.processInfo.environment["API_BASE_URL"] ?? "http://127.0.0.1:8080"
    }

    #if canImport(VoyneloShared) // pragma: allowlist secret
    static func favouritesFacade() -> FavouritesIosFacade {
        SharedSdkIos.shared.favouritesFacade(apiBaseUrl: apiBaseUrl)
    }

    static func coverageUseCase() -> GetCoverageUseCase {
        SharedSdkIos.shared.coverageUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func capabilitiesUseCase() -> GetCapabilitiesUseCase {
        SharedSdkIos.shared.capabilitiesUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func planJourneyUseCase() -> PlanJourneyUseCase {
        SharedSdkIos.shared.planJourneyUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func vehiclePositionsUseCase() -> GetVehiclePositionsUseCase {
        SharedSdkIos.shared.vehiclePositionsUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func serviceAlertsUseCase() -> GetServiceAlertsUseCase {
        SharedSdkIos.shared.serviceAlertsUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func viewportVehiclesUseCase() -> GetViewportVehiclesUseCase {
        SharedSdkIos.shared.viewportVehiclesUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func disruptionsUseCase() -> GetDisruptionsUseCase {
        SharedSdkIos.shared.disruptionsUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func nearbyStopsUseCase() -> GetNearbyStopsUseCase {
        SharedSdkIos.shared.nearbyStopsUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func stopDeparturesUseCase() -> GetStopDeparturesUseCase {
        SharedSdkIos.shared.stopDeparturesUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func routeDeparturesFetchUseCase() -> GetRouteDeparturesFetchUseCase {
        SharedSdkIos.shared.routeDeparturesFetchUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func routeDetailFetchUseCase() -> GetRouteDetailFetchUseCase {
        SharedSdkIos.shared.routeDetailFetchUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func tripDetailFetchUseCase() -> GetTripDetailFetchUseCase {
        SharedSdkIos.shared.tripDetailFetchUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func stopDetailFetchUseCase() -> GetStopDetailFetchUseCase {
        SharedSdkIos.shared.stopDetailFetchUseCase(apiBaseUrl: apiBaseUrl)
    }

    static func searchScheduleFetchUseCase() -> SearchScheduleFetchUseCase {
        SharedSdkIos.shared.searchScheduleFetchUseCase(apiBaseUrl: apiBaseUrl)
    }
    #endif
}
