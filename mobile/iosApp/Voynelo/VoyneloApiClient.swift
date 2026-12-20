import Foundation

/// Thin URLSession client against the versioned OpenAPI surface.
///
/// Coverage / journey / vehicles / alerts / nearby / departures prefer SharedSdk when
/// VoyneloShared is linked (`CoverageService`, `JourneyService`, `RealtimeService`, // pragma: allowlist secret
/// `ScheduleService`). Search/route still use this client. Keep decoding models aligned
/// with `contracts/openapi` + Jackson DTOs.
actor VoyneloApiClient { // pragma: allowlist secret
    static let shared = VoyneloApiClient() // pragma: allowlist secret

    private let session: URLSession
    private let decoder: JSONDecoder
    private let encoder: JSONEncoder

    init(session: URLSession = .shared) {
        self.session = session
        self.decoder = JSONDecoder()
        self.encoder = JSONEncoder()
    }

    func nearbyStops(
        lat: Double,
        lon: Double,
        radiusM: Int = 2000,
        limit: Int = 50
    ) async throws -> NearbyStopsResponse {
        var components = URLComponents(url: apiURL("v1/stops/nearby"), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        components.queryItems = [
            URLQueryItem(name: "lat", value: String(lat)),
            URLQueryItem(name: "lon", value: String(lon)),
            URLQueryItem(name: "radiusM", value: String(radiusM)),
            URLQueryItem(name: "limit", value: String(limit)),
        ]
        return try await get(components.url!)
    }

    func stopDepartures(
        stopId: String,
        serviceDate: String? = nil,
        limit: Int = 200
    ) async throws -> StopDeparturesResponse {
        guard let parts = CanonicalTransitId.parts(of: stopId) else {
            throw ApiClientError.invalidCanonicalId(stopId)
        }
        let path = [
            "v1",
            "stops",
            encodePathSegment(parts.providerId),
            encodePathSegment(parts.feedId),
            encodePathSegment(parts.externalId),
            "departures",
        ].joined(separator: "/")
        let first = try await fetchDeparturePage(path: path, serviceDate: serviceDate, limit: limit, offset: 0)
        guard serviceDate != nil, first.departures.count == limit else { return first }
        var collected = first.departures
        var offset = first.departures.count
        var lastCount = first.departures.count
        while lastCount == limit && collected.count < 2000 {
            let page = try await fetchDeparturePage(path: path, serviceDate: serviceDate, limit: limit, offset: offset)
            if page.departures.isEmpty { break }
            collected.append(contentsOf: page.departures)
            lastCount = page.departures.count
            offset += page.departures.count
        }
        return StopDeparturesResponse(
            stopId: first.stopId,
            stopName: first.stopName,
            serviceDate: first.serviceDate,
            timeZone: first.timeZone,
            freshness: first.freshness,
            departures: Array(collected.prefix(2000)),
            sourceTimestamp: first.sourceTimestamp,
            receivedAt: first.receivedAt,
            platformCode: first.platformCode,
            stopCode: first.stopCode,
            translatedStopName: first.translatedStopName,
            externalId: first.externalId,
            snapshotId: first.snapshotId,
            providerId: first.providerId,
            feedId: first.feedId
        )
    }

    private func fetchDeparturePage(
        path: String,
        serviceDate: String?,
        limit: Int,
        offset: Int
    ) async throws -> StopDeparturesResponse {
        var components = URLComponents(url: apiURL(path), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        var items = [URLQueryItem(name: "limit", value: String(limit))]
        if let serviceDate {
            items.insert(URLQueryItem(name: "serviceDate", value: serviceDate), at: 0)
        }
        if offset > 0 {
            items.append(URLQueryItem(name: "offset", value: String(offset)))
        }
        components.queryItems = items
        return try await get(components.url!)
    }

    func search(
        query: String,
        limit: Int = 100,
        stopOffset: Int = 0,
        routeOffset: Int = 0
    ) async throws -> SearchResponse {
        var components = URLComponents(url: apiURL("v1/search"), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        components.queryItems = [
            URLQueryItem(name: "q", value: query),
            URLQueryItem(name: "limit", value: String(limit)),
            URLQueryItem(name: "stopOffset", value: String(stopOffset)),
            URLQueryItem(name: "routeOffset", value: String(routeOffset)),
        ]
        return try await get(components.url!)
    }

    func stopDetail(stopId: String, routeOffset: Int = 0) async throws -> StopDetailResponse {
        guard let parts = CanonicalTransitId.parts(of: stopId) else {
            throw ApiClientError.invalidCanonicalId(stopId)
        }
        let path = [
            "v1",
            "stops",
            encodePathSegment(parts.providerId),
            encodePathSegment(parts.feedId),
            encodePathSegment(parts.externalId),
        ].joined(separator: "/")
        var components = URLComponents(url: apiURL(path), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        if routeOffset > 0 {
            components.queryItems = [URLQueryItem(name: "routeOffset", value: String(routeOffset))]
        }
        return try await get(components.url!)
    }


    func routeDepartures(routeId: String, serviceDate: String? = nil, limit: Int = 200) async throws -> RouteDeparturesResponse {
        guard let parts = CanonicalTransitId.parts(of: routeId) else {
            throw ApiClientError.invalidCanonicalId(routeId)
        }
        let path = [
            "v1",
            "routes",
            encodePathSegment(parts.providerId),
            encodePathSegment(parts.feedId),
            encodePathSegment(parts.externalId),
            "departures",
        ].joined(separator: "/")
        let first = try await fetchRouteDeparturePage(path: path, serviceDate: serviceDate, limit: limit, offset: 0)
        guard first.departures.count == limit else { return first }
        var collected = first.departures
        var offset = first.departures.count
        var lastCount = first.departures.count
        while lastCount == limit && collected.count < 2000 {
            let page = try await fetchRouteDeparturePage(path: path, serviceDate: serviceDate, limit: limit, offset: offset)
            if page.departures.isEmpty { break }
            collected.append(contentsOf: page.departures)
            lastCount = page.departures.count
            offset += page.departures.count
        }
        return RouteDeparturesResponse(
            routeId: first.routeId,
            routeShortName: first.routeShortName,
            routeLongName: first.routeLongName,
            serviceDate: first.serviceDate,
            timeZone: first.timeZone,
            freshness: first.freshness,
            departures: Array(collected.prefix(2000)),
            sourceTimestamp: first.sourceTimestamp,
            receivedAt: first.receivedAt,
            externalId: first.externalId,
            snapshotId: first.snapshotId,
            providerId: first.providerId,
            feedId: first.feedId
        )
    }

    private func fetchRouteDeparturePage(
        path: String,
        serviceDate: String?,
        limit: Int,
        offset: Int
    ) async throws -> RouteDeparturesResponse {
        var components = URLComponents(url: apiURL(path), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        var items = [URLQueryItem(name: "limit", value: String(limit))]
        if let serviceDate, !serviceDate.isEmpty {
            items.insert(URLQueryItem(name: "serviceDate", value: serviceDate), at: 0)
        }
        if offset > 0 {
            items.append(URLQueryItem(name: "offset", value: String(offset)))
        }
        components.queryItems = items
        return try await get(components.url!)
    }

    func routeDetail(
        routeId: String,
        serviceDate: String? = nil,
        directionOffset: Int = 0,
        shapeOffset: Int = 0,
        stopOffset: Int = 0
    ) async throws -> RouteDetailResponse {
        guard let parts = CanonicalTransitId.parts(of: routeId) else {
            throw ApiClientError.invalidCanonicalId(routeId)
        }
        let path = [
            "v1",
            "routes",
            encodePathSegment(parts.providerId),
            encodePathSegment(parts.feedId),
            encodePathSegment(parts.externalId),
        ].joined(separator: "/")
        var components = URLComponents(url: apiURL(path), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        var items: [URLQueryItem] = []
        if let serviceDate, !serviceDate.isEmpty {
            items.append(URLQueryItem(name: "serviceDate", value: serviceDate))
        }
        if directionOffset > 0 {
            items.append(URLQueryItem(name: "directionOffset", value: String(directionOffset)))
        }
        if shapeOffset > 0 {
            items.append(URLQueryItem(name: "shapeOffset", value: String(shapeOffset)))
        }
        if stopOffset > 0 {
            items.append(URLQueryItem(name: "stopOffset", value: String(stopOffset)))
        }
        if !items.isEmpty {
            components.queryItems = items
        }
        return try await get(components.url!)
    }

    func tripDetail(tripId: String, serviceDate: String? = nil, stopOffset: Int = 0, shapeOffset: Int = 0) async throws -> TripDetailResponse {
        guard let parts = CanonicalTransitId.parts(of: tripId) else {
            throw ApiClientError.invalidCanonicalId(tripId)
        }
        let path = [
            "v1",
            "trips",
            encodePathSegment(parts.providerId),
            encodePathSegment(parts.feedId),
            encodePathSegment(parts.externalId),
        ].joined(separator: "/")
        var components = URLComponents(url: apiURL(path), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        var items: [URLQueryItem] = []
        if let serviceDate, !serviceDate.isEmpty {
            items.append(URLQueryItem(name: "serviceDate", value: serviceDate))
        }
        if stopOffset > 0 {
            items.append(URLQueryItem(name: "stopOffset", value: String(stopOffset)))
        }
        if shapeOffset > 0 {
            items.append(URLQueryItem(name: "shapeOffset", value: String(shapeOffset)))
        }
        if !items.isEmpty {
            components.queryItems = items
        }
        return try await get(components.url!)
    }

    func vehiclePositions(
        providerId: String,
        feedId: String
    ) async throws -> VehiclePositionsResponse {
        let path = [
            "v1",
            "vehicles",
            encodePathSegment(providerId),
            encodePathSegment(feedId),
        ].joined(separator: "/")
        return try await get(apiURL(path))
    }

    func serviceAlerts(
        providerId: String,
        feedId: String
    ) async throws -> ServiceAlertsResponse {
        let path = [
            "v1",
            "alerts",
            encodePathSegment(providerId),
            encodePathSegment(feedId),
        ].joined(separator: "/")
        return try await get(apiURL(path))
    }

    func vehiclePositionsInBbox(
        bbox: String,
        routeId: String? = nil
    ) async throws -> BboxVehiclePositionsResponse {
        var components = URLComponents(url: apiURL("v1/vehicles"), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        var items = [URLQueryItem(name: "bbox", value: bbox)]
        if let routeId, !routeId.isEmpty {
            items.append(URLQueryItem(name: "routeId", value: routeId))
        }
        components.queryItems = items
        return try await get(components.url!)
    }

    func disruptions(
        routeId: String? = nil,
        stopId: String? = nil
    ) async throws -> DisruptionsResponse {
        var components = URLComponents(url: apiURL("v1/disruptions"), resolvingAgainstBaseURL: false)! // pragma: allowlist secret
        var items: [URLQueryItem] = []
        if let routeId, !routeId.isEmpty {
            items.append(URLQueryItem(name: "routeId", value: routeId))
        }
        if let stopId, !stopId.isEmpty {
            items.append(URLQueryItem(name: "stopId", value: stopId))
        }
        if !items.isEmpty {
            components.queryItems = items
        }
        return try await get(components.url!)
    }

    func planJourney(_ body: JourneyPlanRequestBody) async throws -> JourneyPlanResponse {
        var request = URLRequest(url: apiURL("v1/journeys/plan"))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.httpBody = try encoder.encode(body)

        let (data, response) = try await session.data(for: request)
        guard let http = response as? HTTPURLResponse else {
            throw ApiClientError.invalidResponse
        }
        // 200 ITINERARIES / NO_ROUTE; 503 UNAVAILABLE with body — decode either.
        if (200 ..< 300).contains(http.statusCode) || http.statusCode == 503 {
            do {
                return try decoder.decode(JourneyPlanResponse.self, from: data)
            } catch {
                throw ApiClientError.decoding(error)
            }
        }
        throw ApiClientError.httpStatus(http.statusCode, message: String(data: data, encoding: .utf8))
    }

    private func apiURL(_ path: String) -> URL {
        let root = ApiEnvironment.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        let trimmedPath = path.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        return URL(string: "\(root)/\(trimmedPath)")!
    }

    private func encodePathSegment(_ raw: String) -> String {
        raw.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? raw
    }

    private func get<T: Decodable>(_ url: URL) async throws -> T {
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("application/json", forHTTPHeaderField: "Accept")

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await session.data(for: request)
        } catch {
            throw ApiClientError.transport(error)
        }

        guard let http = response as? HTTPURLResponse else {
            throw ApiClientError.invalidResponse
        }
        guard (200 ..< 300).contains(http.statusCode) else {
            throw ApiClientError.httpStatus(http.statusCode, message: String(data: data, encoding: .utf8))
        }
        do {
            return try decoder.decode(T.self, from: data)
        } catch {
            throw ApiClientError.decoding(error)
        }
    }
}

enum ApiClientError: LocalizedError {
    case invalidCanonicalId(String)
    case invalidResponse
    case httpStatus(Int, message: String?)
    case decoding(Error)
    case transport(Error)

    var errorDescription: String? {
        switch self {
        case .invalidCanonicalId(let id):
            return L10n.format("invalid_canonical_id", id)
        case .invalidResponse:
            return L10n.t("error_invalid_response")
        case .httpStatus(let code, let message):
            if let message, !message.isEmpty {
                return L10n.format("error_http", code, displayHttpDetail(message))
            }
            return L10n.format("error_http", code, L10n.t("error_detail_server"))
        case .decoding:
            return L10n.format("error_parse", L10n.t("error_detail_parse"))
        case .transport(let error):
            return L10n.format("error_offline_unreachable", displayNetworkDetail(error.localizedDescription))
        }
    }

    var isOffline: Bool {
        if case .transport(let error) = self, let urlError = error as? URLError {
            switch urlError.code {
            case .notConnectedToInternet, .networkConnectionLost, .timedOut, .cannotConnectToHost, .cannotFindHost:
                return true
            default:
                return false // pragma: allowlist secret
            }
        }
        return false // pragma: allowlist secret
    }
}

/// Shared load phase for list / detail screens.
enum LoadPhase<Content> {
    case loading
    case empty(title: String, detail: String)
    case offline(String)
    case error(String)
    case content(Content)
}
