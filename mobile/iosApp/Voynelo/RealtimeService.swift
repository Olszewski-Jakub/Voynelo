import Foundation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Loads vehicles + service alerts via SharedSdk use cases when the K/N framework is linked.
/// iOS verification is macOS CI-only for Kotlin/Native; Linux cannot link/run the framework.
enum RealtimeService {
    static let shared = RealtimeServiceBackend()
}

struct RealtimeServiceBackend {
    private let decoder: JSONDecoder = {
        let decoder = JSONDecoder()
        return decoder
    }()

    func vehiclePositions(
        providerId: String = ApiEnvironment.demoRealtimeProviderId,
        feedId: String = ApiEnvironment.demoVehicleFeedId
    ) async throws -> VehiclePositionsResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let baseUrl = ProcessInfo.processInfo.environment["API_BASE_URL"] ?? "http://127.0.0.1:8080"
        let koin = SharedSdk.shared.start(apiBaseUrl: baseUrl) { _ in } // pragma: allowlist secret
        let useCase = SharedSdk.shared.getVehiclePositionsUseCase(koin: koin)
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            RealtimeIosFacade().vehiclePositions(
                useCase: useCase,
                providerId: providerId,
                feedId: feedId
            ) { payload, error in
                Self.resumeJSON(continuation: continuation, payload: payload, error: error, emptyMessage: "Empty vehicles response")
            }
        }
        return try decode(VehiclePositionsResponse.self, from: jsonPayload)
        #else
        return try await VoyneloApiClient.shared.vehiclePositions( // pragma: allowlist secret
            providerId: providerId,
            feedId: feedId
        )
        #endif
    }

    func serviceAlerts(
        providerId: String = ApiEnvironment.demoRealtimeProviderId,
        feedId: String = ApiEnvironment.demoAlertsFeedId
    ) async throws -> ServiceAlertsResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let baseUrl = ProcessInfo.processInfo.environment["API_BASE_URL"] ?? "http://127.0.0.1:8080"
        let koin = SharedSdk.shared.start(apiBaseUrl: baseUrl) { _ in } // pragma: allowlist secret
        let useCase = SharedSdk.shared.getServiceAlertsUseCase(koin: koin)
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            RealtimeIosFacade().serviceAlerts(
                useCase: useCase,
                providerId: providerId,
                feedId: feedId
            ) { payload, error in
                Self.resumeJSON(continuation: continuation, payload: payload, error: error, emptyMessage: "Empty alerts response")
            }
        }
        return try decode(ServiceAlertsResponse.self, from: jsonPayload)
        #else
        return try await VoyneloApiClient.shared.serviceAlerts( // pragma: allowlist secret
            providerId: providerId,
            feedId: feedId
        )
        #endif
    }

    private func decode<T: Decodable>(_ type: T.Type, from jsonPayload: String) throws -> T {
        guard let data = jsonPayload.data(using: .utf8) else {
            throw NSError(
                domain: "VoyneloShared", // pragma: allowlist secret
                code: 3,
                userInfo: [NSLocalizedDescriptionKey: "Realtime payload was not UTF-8"]
            )
        }
        do {
            return try decoder.decode(type, from: data)
        } catch {
            throw ApiClientError.decoding(error)
        }
    }

    private static func resumeJSON(
        continuation: CheckedContinuation<String, Error>,
        payload: String?,
        error: Error?,
        emptyMessage: String
    ) {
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
                    userInfo: [NSLocalizedDescriptionKey: emptyMessage]
                )
            )
            return
        }
        continuation.resume(returning: payload)
    }
}
