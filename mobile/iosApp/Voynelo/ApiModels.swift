import Foundation

// MARK: - Nearby

struct NearbyStopsResponse: Decodable, Sendable {
    let lat: Double
    let lon: Double
    let radiusM: Int
    let stops: [NearbyStop]
}

struct NearbyStop: Decodable, Identifiable, Sendable, Hashable {
    let id: String
    let externalId: String
    let name: String
    let lat: Double?
    let lon: Double?
    let distanceM: Double
    let providerId: String
    let feedId: String
}

// MARK: - Departures

struct StopDeparturesResponse: Decodable, Sendable {
    let stopId: String
    let stopName: String
    let serviceDate: String
    let timeZone: String
    let freshness: String
    let departures: [ScheduledDeparture]
}

struct ScheduledDeparture: Decodable, Identifiable, Sendable {
    let tripId: String
    let routeId: String
    let routeShortName: String?
    let routeLongName: String?
    let headsign: String?
    let departureTime: String
    let departureTimeSeconds: Int
    let arrivalTime: String?
    let arrivalTimeSeconds: Int?
    let stopSequence: Int
    let serviceId: String
    let freshness: String

    var id: String { "\(tripId)#\(stopSequence)#\(departureTimeSeconds)" }
}

// MARK: - Search

struct SearchResponse: Decodable, Sendable {
    let query: String
    let stops: [SearchStopHit]
    let routes: [SearchRouteHit]
}

struct SearchStopHit: Decodable, Identifiable, Sendable, Hashable {
    let id: String
    let name: String
    let lat: Double?
    let lon: Double?
    let providerId: String
    let feedId: String
}

struct SearchRouteHit: Decodable, Identifiable, Sendable, Hashable {
    let id: String
    let shortName: String?
    let longName: String?
    let routeType: Int
    let providerId: String
    let feedId: String
}

// MARK: - Route detail

struct RouteDetailResponse: Decodable, Sendable {
    let id: String
    let externalId: String
    let shortName: String?
    let longName: String?
    let description: String?
    let routeType: Int
    let color: String?
    let textColor: String?
    let agencyId: String?
    let providerId: String
    let feedId: String
    let snapshotId: String
}

// MARK: - Journey plan

struct JourneyPlanRequestBody: Encodable, Sendable {
    let fromLat: Double
    let fromLon: Double
    let toLat: Double
    let toLon: Double
    let departAt: String?
    let arriveBy: String?
}

struct JourneyPlanResponse: Decodable, Sendable {
    let status: String
    let itineraries: [JourneyItinerary]
    let reason: String?
}

struct JourneyItinerary: Decodable, Identifiable, Sendable {
    let durationSeconds: Int64
    let legs: [JourneyLeg]

    var id: String { "\(durationSeconds)-\(legs.map(\.mode).joined(separator: "-"))" }
}

struct JourneyLeg: Decodable, Identifiable, Sendable {
    let mode: String
    let fromName: String?
    let toName: String?
    let durationSeconds: Int64

    var id: String { "\(mode)-\(fromName ?? "")-\(toName ?? "")-\(durationSeconds)" }
}

// MARK: - Freshness

enum ObservationFreshness: String, Sendable {
    case scheduled = "SCHEDULED"
    case liveOperator = "LIVE_OPERATOR"
    case predicted = "PREDICTED"
    case stale = "STALE"
    case unknown = "UNKNOWN"
    case cancelled = "CANCELLED"

    init(raw: String) {
        self = ObservationFreshness(rawValue: raw.uppercased()) ?? .unknown
    }

    var isStaleOrCancelled: Bool {
        self == .stale || self == .cancelled
    }

    var accessibilityLabel: String {
        switch self {
        case .scheduled: return "Scheduled"
        case .liveOperator: return "Live operator"
        case .predicted: return "Predicted"
        case .stale: return "Stale"
        case .unknown: return "Unknown freshness"
        case .cancelled: return "Cancelled"
        }
    }
}

// MARK: - Canonical id helpers

enum CanonicalTransitId {
    /// Splits `providerId/feedId/externalId` (externalId may contain `/` is not expected; colons are).
    static func parts(of id: String) -> (providerId: String, feedId: String, externalId: String)? {
        let pieces = id.split(separator: "/", maxSplits: 2, omittingEmptySubsequences: false).map(String.init) // pragma: allowlist secret
        guard pieces.count == 3, !pieces[0].isEmpty, !pieces[1].isEmpty, !pieces[2].isEmpty else {
            return nil
        }
        return (pieces[0], pieces[1], pieces[2])
    }
}
