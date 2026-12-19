import Foundation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Loads nearby stops + stop departures via SharedSdk when the K/N framework is linked.
/// Returns schedule provenance (NETWORK / CACHE / STALE) from SharedSdk — never invents it.
/// iOS verification is macOS CI-only for Kotlin/Native; Linux cannot link/run the framework.
enum ScheduleService {
    static let shared = ScheduleServiceBackend()
}

struct ScheduleServiceBackend {
    private let decoder: JSONDecoder = {
        let decoder = JSONDecoder()
        return decoder
    }()

    func nearbyStops(
        lat: Double,
        lon: Double,
        radiusM: Int = 2000,
        limit: Int = 50
    ) async throws -> ScheduleFetchEnvelope<NearbyStopsResponse> {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.nearbyStopsUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().nearbyStops(
                useCase: useCase,
                lat: lat,
                lon: lon,
                radiusM: Int32(radiusM),
                limit: Int32(limit)
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty nearby schedule response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<NearbyStopsResponse>.self, from: jsonPayload)
        #else
        let response = try await VoyneloApiClient.shared.nearbyStops( // pragma: allowlist secret
            lat: lat,
            lon: lon,
            radiusM: radiusM,
            limit: limit
        )
        // Direct URLSession path has no Room cache — provenance is NETWORK only.
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: response)
        #endif
    }

    func stopDepartures(
        stopId: String,
        serviceDate: String? = nil,
        limit: Int = 200
    ) async throws -> ScheduleFetchEnvelope<StopDeparturesResponse> {
        guard let parts = CanonicalTransitId.parts(of: stopId) else {
            throw ApiClientError.invalidCanonicalId(stopId)
        }
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.stopDeparturesUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().stopDepartures(
                useCase: useCase,
                providerId: parts.providerId,
                feedId: parts.feedId,
                externalId: parts.externalId,
                serviceDate: serviceDate,
                limit: Int32(limit)
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty departures schedule response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<StopDeparturesResponse>.self, from: jsonPayload)
        #else
        let board = try await VoyneloApiClient.shared.stopDepartures( // pragma: allowlist secret
            stopId: stopId,
            serviceDate: serviceDate,
            limit: limit
        )
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: board)
        #endif
    }

    func tripDetail(
        tripId: String,
        serviceDate: String? = nil,
        stopOffset: Int = 0,
        shapeOffset: Int = 0
    ) async throws -> ScheduleFetchEnvelope<TripDetailResponse> {
        guard let parts = CanonicalTransitId.parts(of: tripId) else {
            throw ApiClientError.invalidCanonicalId(tripId)
        }
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.tripDetailFetchUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().tripDetail(
                useCase: useCase,
                providerId: parts.providerId,
                feedId: parts.feedId,
                externalId: parts.externalId,
                serviceDate: serviceDate,
                stopOffset: Int32(stopOffset),
                shapeOffset: Int32(shapeOffset)
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty trip detail response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<TripDetailResponse>.self, from: jsonPayload)
        #else
        let trip = try await VoyneloApiClient.shared.tripDetail( // pragma: allowlist secret
            tripId: tripId,
            serviceDate: serviceDate,
            stopOffset: stopOffset,
            shapeOffset: shapeOffset
        )
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: trip)
        #endif
    }

    func stopDetail(
        stopId: String,
        routeOffset: Int = 0
    ) async throws -> ScheduleFetchEnvelope<StopDetailResponse> {
        guard let parts = CanonicalTransitId.parts(of: stopId) else {
            throw ApiClientError.invalidCanonicalId(stopId)
        }
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.stopDetailFetchUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().stopDetail(
                useCase: useCase,
                providerId: parts.providerId,
                feedId: parts.feedId,
                externalId: parts.externalId,
                routeOffset: Int32(routeOffset)
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty stop detail response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<StopDetailResponse>.self, from: jsonPayload)
        #else
        let stop = try await VoyneloApiClient.shared.stopDetail( // pragma: allowlist secret
            stopId: stopId,
            routeOffset: routeOffset
        )
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: stop)
        #endif
    }

    func search(
        query: String,
        limit: Int = 100,
        stopOffset: Int = 0,
        routeOffset: Int = 0
    ) async throws -> ScheduleFetchEnvelope<SearchResponse> {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.searchScheduleFetchUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().search(
                useCase: useCase,
                q: query,
                limit: Int32(limit),
                stopOffset: Int32(stopOffset),
                routeOffset: Int32(routeOffset)
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty search response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<SearchResponse>.self, from: jsonPayload)
        #else
        let response = try await VoyneloApiClient.shared.search( // pragma: allowlist secret
            query: query,
            limit: limit,
            stopOffset: stopOffset,
            routeOffset: routeOffset
        )
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: response)
        #endif
    }

    func routeDetail(
        routeId: String,
        serviceDate: String? = nil,
        directionOffset: Int = 0,
        shapeOffset: Int = 0,
        stopOffset: Int = 0
    ) async throws -> ScheduleFetchEnvelope<RouteDetailResponse> {
        guard let parts = CanonicalTransitId.parts(of: routeId) else {
            throw ApiClientError.invalidCanonicalId(routeId)
        }
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.routeDetailFetchUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().routeDetail(
                useCase: useCase,
                providerId: parts.providerId,
                feedId: parts.feedId,
                externalId: parts.externalId,
                serviceDate: serviceDate,
                directionOffset: Int32(directionOffset),
                shapeOffset: Int32(shapeOffset),
                stopOffset: Int32(stopOffset)
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty route detail response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<RouteDetailResponse>.self, from: jsonPayload)
        #else
        let route = try await VoyneloApiClient.shared.routeDetail( // pragma: allowlist secret
            routeId: routeId,
            serviceDate: serviceDate,
            directionOffset: directionOffset,
            shapeOffset: shapeOffset,
            stopOffset: stopOffset
        )
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: route)
        #endif
    }

    func routeDepartures(
        routeId: String,
        serviceDate: String? = nil
    ) async throws -> ScheduleFetchEnvelope<RouteDeparturesResponse> {
        guard let parts = CanonicalTransitId.parts(of: routeId) else {
            throw ApiClientError.invalidCanonicalId(routeId)
        }
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.routeDeparturesFetchUseCase()
        let jsonPayload: String = try await withCheckedThrowingContinuation { continuation in
            ScheduleIosFacade().routeDepartures(
                useCase: useCase,
                providerId: parts.providerId,
                feedId: parts.feedId,
                externalId: parts.externalId,
                serviceDate: serviceDate
            ) { payload, error in
                Self.resumeJSON(
                    continuation: continuation,
                    payload: payload,
                    error: error,
                    emptyMessage: "Empty route timetable response"
                )
            }
        }
        return try decode(ScheduleFetchEnvelope<RouteDeparturesResponse>.self, from: jsonPayload)
        #else
        let board = try await VoyneloApiClient.shared.routeDepartures( // pragma: allowlist secret
            routeId: routeId,
            serviceDate: serviceDate
        )
        return ScheduleFetchEnvelope(source: .network, fetchedAtEpochMs: 0, data: board)
        #endif
    }

    private func decode<T: Decodable>(_ type: T.Type, from jsonPayload: String) throws -> T {
        guard let data = jsonPayload.data(using: .utf8) else {
            throw NSError(
                domain: "VoyneloShared", // pragma: allowlist secret
                code: 3,
                userInfo: [NSLocalizedDescriptionKey: "Schedule payload was not UTF-8"]
            )
        }
        do {
            return try decoder.decode(type, from: data)
        } catch {
            throw ApiClientError.decoding(error)
        }
    }

    /// Bridges Kotlin `Exception?` callbacks to Swift `Error`.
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
