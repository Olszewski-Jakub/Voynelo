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
        toLon: Double
    ) async throws -> JourneyPlanResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let baseUrl = ProcessInfo.processInfo.environment["API_BASE_URL"] ?? "http://127.0.0.1:8080"
        let koin = SharedSdk.shared.start(apiBaseUrl: baseUrl) { _ in } // pragma: allowlist secret
        let useCase = SharedSdk.shared.planJourneyUseCase(koin: koin)
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            JourneyIosFacade().plan(
                useCase: useCase,
                fromLat: fromLat,
                fromLon: fromLon,
                toLat: toLat,
                toLon: toLon,
                departAt: nil as String?,
                arriveBy: nil as String?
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
            departAt: nil,
            arriveBy: nil
        )
        return try await VoyneloApiClient.shared.planJourney(body) // pragma: allowlist secret
        #endif
    }
}
