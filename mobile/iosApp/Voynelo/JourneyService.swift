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
    func plan(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ) async throws -> JourneyPlanResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let baseUrl = ProcessInfo.processInfo.environment["API_BASE_URL"] ?? "http://127.0.0.1:8080"
        let koin = SharedSdk.shared.start(apiBaseUrl: baseUrl) { _ in } // pragma: allowlist secret
        let useCase = SharedSdk.shared.planJourneyUseCase(koin: koin)
        return try await withCheckedThrowingContinuation { continuation in
            JourneyIosFacade().plan(
                useCase: useCase,
                fromLat: fromLat,
                fromLon: fromLon,
                toLat: toLat,
                toLon: toLon,
                departAt: nil as String?,
                arriveBy: nil as String?
            ) { sharedResponse, error in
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
                guard let sharedResponse else {
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 2,
                            userInfo: [NSLocalizedDescriptionKey: "Empty journey response"]
                        )
                    )
                    return
                }
                continuation.resume(returning: Self.map(sharedResponse))
            }
        }
        #else
        // Fallback when VoyneloShared is not linked (local Swift-only builds). // pragma: allowlist secret
        let body = JourneyPlanRequestBody(
            fromLat: fromLat,
            fromLon: fromLon,
            toLat: toLat,
            toLon: toLon,
            departAt: nil,
            arriveBy: nil
        )
        return try await VoyneloApiClient.shared.planJourney(body) // pragma: allowlist secret
        #endif
    }

    #if canImport(VoyneloShared) // pragma: allowlist secret
    private static func map(_ shared: VoyneloShared.JourneyPlanResponse) -> JourneyPlanResponse { // pragma: allowlist secret
        let itineraries: [JourneyItinerary] = shared.itineraries.map { itinerary in
            JourneyItinerary(
                durationSeconds: itinerary.durationSeconds,
                legs: itinerary.legs.map { leg in
                    JourneyLeg(
                        mode: leg.mode,
                        fromName: leg.fromName,
                        toName: leg.toName,
                        durationSeconds: leg.durationSeconds
                    )
                }
            )
        }
        return JourneyPlanResponse(
            status: shared.status,
            itineraries: itineraries,
            reason: shared.reason
        )
    }
    #endif
}
