import Foundation
import Observation

/// In-memory favourites for Phase 5. Data never leaves the device.
/// Note: not persisted across process death; Room / AppStorage wiring follows T4-KMP.
@Observable
final class LocalFavouritesStore {
    static let shared = LocalFavouritesStore()

    private(set) var stopIds: [String] = []
    private var stopMeta: [String: FavouriteStop] = [:]

    struct FavouriteStop: Identifiable, Hashable, Sendable {
        let id: String
        let name: String
    }

    var stops: [FavouriteStop] {
        stopIds.compactMap { stopMeta[$0] }
    }

    func contains(_ id: String) -> Bool {
        stopMeta[id] != nil
    }

    func toggle(id: String, name: String) {
        if contains(id) {
            remove(id: id)
        } else {
            add(id: id, name: name)
        }
    }

    func add(id: String, name: String) {
        if stopMeta[id] == nil {
            stopIds.append(id)
        }
        stopMeta[id] = FavouriteStop(id: id, name: name)
    }

    func remove(id: String) {
        stopIds.removeAll { $0 == id }
        stopMeta.removeValue(forKey: id)
    }
}
