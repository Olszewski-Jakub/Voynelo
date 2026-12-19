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

    func resolvedVehiclePositions(bbox: String? = nil) async throws -> VehiclePositionsResponse {
        let queryBbox = bbox ?? ViewportBbox.around(
            lat: ApiEnvironment.demoOrigin.lat,
            lon: ApiEnvironment.demoOrigin.lon,
            radiusM: 4000
        )
        let viewport = try await vehiclePositionsInBbox(bbox: queryBbox)
        return viewport.asVehiclePositionsResponse()
    }

    func vehiclePositionsInBbox(
        bbox: String,
        routeId: String? = nil
    ) async throws -> BboxVehiclePositionsResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.viewportVehiclesUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            RealtimeIosFacade().vehiclePositionsInBbox(
                useCase: useCase,
                bbox: bbox,
                routeId: routeId ?? ""
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty bbox vehicles response"
                )
            }
        }
        return try decode(BboxVehiclePositionsResponse.self, from: jsonPayload)
        #else
        return try await VoyneloApiClient.shared.vehiclePositionsInBbox( // pragma: allowlist secret
            bbox: bbox,
            routeId: routeId
        )
        #endif
    }

    func disruptions(
        routeId: String? = nil,
        stopId: String? = nil
    ) async throws -> DisruptionsResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.disruptionsUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            RealtimeIosFacade().disruptions(
                useCase: useCase,
                routeId: routeId ?? "",
                stopId: stopId ?? ""
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty disruptions response"
                )
            }
        }
        return try decode(DisruptionsResponse.self, from: jsonPayload)
        #else
        return try await VoyneloApiClient.shared.disruptions( // pragma: allowlist secret
            routeId: routeId,
            stopId: stopId
        )
        #endif
    }

    func resolvedServiceAlerts() async throws -> ServiceAlertsResponse {
        let disruptions = try await disruptions()
        return disruptions.asServiceAlertsResponse()
    }

    func vehiclePositions(
        providerId: String = ApiEnvironment.demoRealtimeProviderId,
        feedId: String = ApiEnvironment.demoVehicleFeedId
    ) async throws -> VehiclePositionsResponse {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        // Room-backed SharedSdk (favouritesDatabaseBuilder) — same host as favourites/coverage/journey.
        let useCase = SharedSdkHost.vehiclePositionsUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            RealtimeIosFacade().vehiclePositions(
                useCase: useCase,
                providerId: providerId,
                feedId: feedId
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty vehicles response"
                )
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
        let useCase = SharedSdkHost.serviceAlertsUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            RealtimeIosFacade().serviceAlerts(
                useCase: useCase,
                providerId: providerId,
                feedId: feedId
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty alerts response"
                )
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

    /// Bridges Kotlin `Exception?` callbacks to Swift `Error` (KotlinException is not always Error).
    private static func resumeJSON(
        continuation: CheckedContinuation<String, Error>,
        payload: String?,
        error: Any?,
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

enum RealtimeFeedProbe {
    static func isUnloaded(freshness: String, sourceTimestamp: String?, notes: [String]?) -> Bool {
        let unknown = freshness.uppercased() == "UNKNOWN"
        let noSource = (sourceTimestamp ?? "").isEmpty
        let missing = (notes ?? []).contains { $0.hasPrefix("No GTFS-RT") }
        return unknown && noSource && missing
    }
}
