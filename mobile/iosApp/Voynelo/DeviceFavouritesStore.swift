import Foundation
import Observation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Local favourites backed by SharedSdk Room (`FavouritesIosFacade`).
/// Data never leaves this phone / no server sync. Survives process death when
/// VoyneloShared is linked (macOS CI builds). // pragma: allowlist secret
@Observable
final class DeviceFavouritesStore { // pragma: allowlist secret
    static let shared = DeviceFavouritesStore()

    struct FavouriteStop: Identifiable, Hashable, Sendable {
        let id: String
        let name: String
    }

    struct FavouriteDestination: Identifiable, Hashable, Sendable {
        let id: String
        let name: String
        let stopId: String?
        let lat: Double?
        let lon: Double?
    }

    struct FavouriteRoute: Identifiable, Hashable, Sendable {
        let id: String
        let shortName: String?
        let longName: String?

        var displayName: String {
            if let shortName, !shortName.isEmpty {
                if let longName, !longName.isEmpty {
                    return "\(shortName) — \(longName)"
                }
                return shortName
            }
            return longName ?? id
        }
    }

    private(set) var stops: [FavouriteStop] = []
    private(set) var routes: [FavouriteRoute] = []
    private(set) var destinations: [FavouriteDestination] = []

    #if canImport(VoyneloShared) // pragma: allowlist secret
    private var facade: FavouritesIosFacade?
    #endif

    private init() {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let facade = SharedSdkHost.favouritesFacade()
        self.facade = facade
        facade.observeStops { [weak self] list in
            let mapped = list.map { FavouriteStop(id: $0.stopId, name: $0.name) }
            DispatchQueue.main.async {
                self?.stops = mapped
            }
        }
        facade.observeRoutes { [weak self] list in
            let mapped = list.map {
                FavouriteRoute(id: $0.routeId, shortName: $0.shortName, longName: $0.longName)
            }
            DispatchQueue.main.async {
                self?.routes = mapped
            }
        }
        facade.observeDestinations { [weak self] list in
            let mapped = list.map {
                FavouriteDestination(
                    id: $0.destinationId,
                    name: $0.name,
                    stopId: $0.stopId,
                    lat: $0.lat?.doubleValue,
                    lon: $0.lon?.doubleValue
                )
            }
            DispatchQueue.main.async {
                self?.destinations = mapped
            }
        }
        #endif
    }

    var isEmpty: Bool {
        stops.isEmpty && routes.isEmpty && destinations.isEmpty
    }

    func contains(_ id: String) -> Bool {
        stops.contains { $0.id == id }
    }

    func toggle(id: String, name: String) {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.toggleStop(
            stopId: id,
            name: name,
            providerId: nil as String?,
            feedId: nil as String?
        ) { _ in }
        #endif
    }

    func remove(id: String) {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.removeStop(stopId: id) { _ in }
        #endif
    }

    func add(id: String, name: String) {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.addStop(
            stopId: id,
            name: name,
            providerId: nil as String?,
            feedId: nil as String?
        ) { _ in }
        #endif
    }

    func removeRoute(id: String) {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.removeRoute(routeId: id) { _ in }
        #endif
    }

    func moveStop(id: String, delta: Int) {
        var ids = stops.map(\.id)
        guard let index = ids.firstIndex(of: id) else { return }
        let target = index + delta
        guard ids.indices.contains(target) else { return }
        ids.swapAt(index, target)
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.reorderStops(orderedIds: ids) { _ in }
        #endif
        // Optimistic local reorder until Room observation arrives.
        stops.swapAt(index, target)
    }

    func containsDestination(_ id: String) -> Bool {
        destinations.contains { $0.id == id }
    }

    func toggleDestination(id: String, name: String, stopId: String?, lat: Double?, lon: Double?) {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        if containsDestination(id) {
            facade?.removeDestination(destinationId: id) { _ in }
        } else {
            facade?.addDestination(
                destinationId: id,
                name: name,
                stopId: stopId,
                lat: lat.map { KotlinDouble(value: $0) },
                lon: lon.map { KotlinDouble(value: $0) },
                callback: { _ in }
            )
        }
        #endif
    }

    func removeDestination(id: String) {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.removeDestination(destinationId: id) { _ in }
        #endif
    }

    func moveDestination(id: String, delta: Int) {
        var ids = destinations.map(\.id)
        guard let index = ids.firstIndex(of: id) else { return }
        let target = index + delta
        guard ids.indices.contains(target) else { return }
        ids.swapAt(index, target)
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.reorderDestinations(orderedIds: ids) { _ in }
        #endif
        destinations.swapAt(index, target)
    }

    func moveRoute(id: String, delta: Int) {
        var ids = routes.map(\.id)
        guard let index = ids.firstIndex(of: id) else { return }
        let target = index + delta
        guard ids.indices.contains(target) else { return }
        ids.swapAt(index, target)
        #if canImport(VoyneloShared) // pragma: allowlist secret
        facade?.reorderRoutes(orderedIds: ids) { _ in }
        #endif
        routes.swapAt(index, target)
    }
}
