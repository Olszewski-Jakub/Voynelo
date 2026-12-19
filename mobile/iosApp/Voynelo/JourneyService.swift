import Foundation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Plans journeys via SharedSdk PlanJourneyUseCase when the K/N framework is linked.
/// iOS verification is macOS CI-only for Kotlin/Native; Linux cannot link/run the framework.
enum JourneyService {
    static let shared = JourneyServiceBackend()
}

struct JourneyServiceBackend {
    private let decoder: JSONDecoder = {
        let decoder = JSONDecoder()
        return decoder
    }()

    func plan(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
        departAt: String? = nil,
        arriveBy: String? = nil
    ) async throws -> JourneyPlanResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        // Room-backed SharedSdk (favouritesDatabaseBuilder) — same host as favourites/coverage.
        let useCase = SharedSdkHost.planJourneyUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            JourneyIosFacade().plan(
                useCase: useCase,
                fromLat: fromLat,
                fromLon: fromLon,
                toLat: toLat,
                toLon: toLon,
                departAt: departAt,
                arriveBy: arriveBy
            ) { payload, error in
                if let error {
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 1,
                            userInfo: [NSLocalizedDescriptionKey: String(describing: error)]
                        )
                    )
                    return
                }
                guard let payload else {
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 2,
                            userInfo: [NSLocalizedDescriptionKey: "Empty journey response"]
                        )
                    )
                    return
                }
                continuation.resume(returning: payload)
            }
        }
        guard let data = jsonPayload.data(using: .utf8) else {
            throw NSError(
                domain: "VoyneloShared", // pragma: allowlist secret
                code: 3,
                userInfo: [NSLocalizedDescriptionKey: "Journey payload was not UTF-8"]
            )
        }
        do {
            return try decoder.decode(JourneyPlanResponse.self, from: data)
        } catch {
            throw ApiClientError.decoding(error)
        }
        #else
        // Fallback when VoyneloShared is not linked (local Swift-only builds). // pragma: allowlist secret
        let body = JourneyPlanRequestBody(
            fromLat: fromLat,
            fromLon: fromLon,
            toLat: toLat,
            toLon: toLon,
            departAt: departAt,
            arriveBy: arriveBy
        )
        return try await VoyneloApiClient.shared.planJourney(body) // pragma: allowlist secret
        #endif
    }
}
