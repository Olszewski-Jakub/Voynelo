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

    private(set) var stops: [FavouriteStop] = []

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
        #endif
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
}
