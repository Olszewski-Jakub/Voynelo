import Foundation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Loads coverage from the backend via the shared KMP module when linked.
enum CoverageService {
    static let shared = CoverageServiceBackend()
}

struct CoverageServiceBackend {
    func loadRegions() async throws -> [CoverageScreen.RegionRow] {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        // Room-backed SharedSdk (favouritesDatabaseBuilder) — same host as favourites/journey.
        let useCase = SharedSdkHost.coverageUseCase()
        // Kotlin suspend bridging uses async helpers generated for Framework consumers.
        return try await withCheckedThrowingContinuation { continuation in
            CoverageIosFacade().fetch(useCase: useCase) { regions, error in
                if let error {
                    // Kotlin Exception types are not always Swift Error-convertible on newer Xcode.
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 1,
                            userInfo: [NSLocalizedDescriptionKey: String(describing: error)]
                        )
                    )
                    return
                }
                let rows = (regions ?? []).map { region in
                    CoverageScreen.RegionRow(
                        id: region.id,
                        title: region.name,
                        subtitle: "\(region.countryCode) · \(region.timeZone)",
                        providers: region.providers.map { "• \($0.name) (feeds=\($0.feedCount))" }
                    )
                }
                continuation.resume(returning: rows)
            }
        }
        #else
        throw NSError(domain: "Voynelo", code: 1, userInfo: [ // pragma: allowlist secret
            NSLocalizedDescriptionKey: "VoyneloShared framework is not linked in this build configuration" // pragma: allowlist secret
        ])
        #endif
    }
}
