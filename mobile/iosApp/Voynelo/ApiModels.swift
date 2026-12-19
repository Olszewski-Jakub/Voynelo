import Foundation
#if canImport(Darwin)
import Darwin
#endif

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
    let platformCode: String?
    let timeZone: String?
    let nextDeparture: NearbyNextDeparture?
}

struct StopDetailResponse: Decodable, Sendable {
    let id: String
    let externalId: String
    let name: String
    let stopCode: String?
    let platformCode: String?
    let description: String?
    let lat: Double?
    let lon: Double?
    let locationType: Int
    let parentStation: String?
    let providerId: String
    let feedId: String
    let timeZone: String
    let routes: [StopRouteHit]
    let routesTruncated: Bool?
}

struct StopRouteHit: Decodable, Identifiable, Sendable {
    let id: String
    let shortName: String?
    let longName: String?
    let routeType: Int
    let mode: String?
}

struct NearbyNextDeparture: Decodable, Sendable, Hashable {
    let tripId: String
    let routeId: String
    let routeShortName: String?
    let routeLongName: String?
    let headsign: String?
    let departureTime: String
    let departureTimeSeconds: Int
    let freshness: String
    let serviceDate: String
    let timeZone: String
    let minutesUntil: Int
    let delaySeconds: Int?
    let provenance: String?
    let plannedDepartureAt: String?
    let estimatedDepartureAt: String?
    let mode: String?
}

func nearbyNextDepartureLabel(_ stop: NearbyStop) -> String {
    guard let next = stop.nextDeparture else {
        return "No remaining departure reported"
    }
    let shortName = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let route =
        shortName.isEmpty
            ? (next.routeId.split(separator: "/").last.map(String.init) ?? next.routeId)
            : shortName
    let publishedMode = next.mode?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let mode = publishedMode.isEmpty ? "" : " · \(publishedMode)"
    let head = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let headsign = head.isEmpty ? "" : " · \(head)"
    let countdown: String
    if next.minutesUntil <= 0 {
        countdown = "due"
    } else if next.minutesUntil == 1 {
        countdown = "in 1 min"
    } else {
        countdown = "in \(next.minutesUntil) min"
    }
    if next.freshness.uppercased() == "CANCELLED" {
        return "\(route)\(mode)\(headsign) · cancelled · \(next.departureTime) · CANCELLED"
    }
    let delay = departureDelayLabel(next.delaySeconds).map { " · \($0)" } ?? ""
    return "\(route)\(mode)\(headsign) · \(countdown) · \(next.departureTime)\(delay) · \(next.freshness)"
}

func departureDelayLabel(_ delaySeconds: Int?) -> String? {
    guard let delay = delaySeconds, delay != 0 else { return nil }
    let absDelay = abs(delay)
    let minutes = absDelay / 60
    let seconds = absDelay % 60
    let magnitude: String
    if minutes > 0 && seconds == 0 {
        magnitude = minutes == 1 ? "1 min" : "\(minutes) min"
    } else if minutes > 0 {
        magnitude = "\(minutes) min \(seconds)s"
    } else {
        magnitude = "\(seconds)s"
    }
    return delay > 0 ? "+\(magnitude)" : "-\(magnitude)"
}

func departureBoardTimeLabel(_ row: ScheduledDeparture) -> String {
    if row.freshness.uppercased() == "CANCELLED" {
        let scheduled = row.scheduledDepartureTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let time = scheduled.isEmpty ? row.departureTime : scheduled
        return "Cancelled · scheduled \(time)"
    }
    let scheduled = row.scheduledDepartureTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let delay = departureDelayLabel(row.delaySeconds)
    if !scheduled.isEmpty && scheduled != row.departureTime, let delay {
        return "\(row.departureTime) · scheduled \(scheduled) · \(delay)"
    }
    if !scheduled.isEmpty && scheduled != row.departureTime {
        return "\(row.departureTime) · scheduled \(scheduled)"
    }
    if let delay {
        return "\(row.departureTime) · \(delay)"
    }
    return row.departureTime
}

func nearbyPlatformLabel(_ stop: NearbyStop) -> String? {
    let platform = stop.platformCode?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return platform.isEmpty ? nil : "Platform \(platform)"
}

func departureInstantCaption(plannedDepartureAt: String?, estimatedDepartureAt: String?) -> String? {
    let planned = plannedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let estimated = estimatedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if !planned.isEmpty && !estimated.isEmpty {
        return "Planned \(planned) · estimated \(estimated)"
    }
    if !planned.isEmpty {
        return "Planned \(planned)"
    }
    if !estimated.isEmpty {
        return "Estimated \(estimated)"
    }
    return nil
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
    let delaySeconds: Int?
    let scheduledDepartureTime: String?
    let scheduledDepartureTimeSeconds: Int?
    let provenance: String?
    let plannedDepartureAt: String?
    let estimatedDepartureAt: String?
    let mode: String?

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
    let mode: String?
}

// MARK: - Route detail

struct RouteDetailResponse: Decodable, Sendable {
    let id: String
    let externalId: String
    let shortName: String?
    let longName: String?
    let description: String?
    let routeType: Int
    let mode: String?
    let color: String?
    let textColor: String?
    let agencyId: String?
    let providerId: String
    let feedId: String
    let snapshotId: String
    let directions: [RouteDirection]?
    let directionsTruncated: Bool?
}

struct RouteDirection: Decodable, Identifiable, Sendable {
    let directionId: Int?
    let headsign: String?
    let tripId: String
    let canonicalTripId: String?
    let shapeId: String?
    let stops: [RouteStopCall]?
    let shape: [RouteShapePoint]?
    let shapeTruncated: Bool?

    var id: String { tripId }
}

struct TripDetailResponse: Decodable, Sendable {
    let id: String
    let externalId: String
    let routeId: String
    let routeShortName: String?
    let routeLongName: String?
    let headsign: String?
    let tripShortName: String?
    let directionId: Int?
    let serviceId: String
    let shapeId: String?
    let providerId: String
    let feedId: String
    let snapshotId: String
    let timeZone: String
    let serviceDate: String?
    let routeType: Int?
    let mode: String?
    let freshness: String
    let stopTimes: [TripStopTime]?
    let stopTimesTruncated: Bool?
    let shape: [RouteShapePoint]?
    let shapeTruncated: Bool?
}

struct TripStopTime: Decodable, Identifiable, Sendable {
    let id: String
    let externalId: String
    let name: String
    let lat: Double?
    let lon: Double?
    let stopSequence: Int
    let arrivalTime: String?
    let arrivalTimeSeconds: Int?
    let departureTime: String?
    let departureTimeSeconds: Int?
    let plannedArrivalAt: String?
    let plannedDepartureAt: String?
}

struct RouteStopCall: Decodable, Identifiable, Sendable {
    let id: String
    let externalId: String
    let name: String
    let lat: Double?
    let lon: Double?
    let stopSequence: Int
}

struct RouteShapePoint: Decodable, Sendable {
    let lat: Double
    let lon: Double
    let sequence: Int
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
    let startTime: String?
    let endTime: String?
    let numberOfTransfers: Int?

    var id: String { "\(durationSeconds)-\(startTime ?? "")-\(legs.map(\.mode).joined(separator: "-"))" }
}

struct JourneyGeometryPoint: Decodable, Sendable {
    let lat: Double
    let lon: Double
}

struct JourneyLeg: Decodable, Identifiable, Sendable {
    let mode: String
    let fromName: String?
    let toName: String?
    let durationSeconds: Int64
    let routeShortName: String?
    let startTime: String?
    let endTime: String?
    let routeId: String?
    let fromStopId: String?
    let toStopId: String?
    let geometry: [JourneyGeometryPoint]?
    let geometryTruncated: Bool?

    var publishedGeometry: [JourneyGeometryPoint] { geometry ?? [] }

    var id: String { "\(mode)-\(routeShortName ?? "")-\(fromName ?? "")-\(toName ?? "")-\(startTime ?? "")-\(durationSeconds)" }
}

// MARK: - Vehicles (GPS-only; never invent coordinates)

struct VehiclePositionsResponse: Decodable, Sendable {
    let providerId: String
    let feedId: String
    let freshness: String
    let sourceTimestamp: String?
    let receivedAt: String?
    let vehicles: [VehiclePosition]
    let notes: [String]?
}

struct VehiclePosition: Decodable, Identifiable, Sendable {
    let entityId: String
    let tripId: String?
    let routeId: String?
    let vehicleId: String?
    let vehicleLabel: String?
    let lat: Double
    let lon: Double
    let bearing: Float?
    let currentStopSequence: Int?
    let stopId: String?
    let currentStatus: String?
    let freshness: String
    let sourceTimestamp: String?

    var id: String { entityId }

    /// Finite GPS required — non-finite rows are dropped before display.
    var hasGps: Bool { lat.isFinite && lon.isFinite }
}

// MARK: - Service alerts / disruptions

struct ServiceAlertsResponse: Decodable, Sendable {
    let providerId: String
    let feedId: String
    let freshness: String
    let sourceTimestamp: String?
    let receivedAt: String?
    let alerts: [ServiceAlert]
    let notes: [String]?
}

struct ServiceAlert: Decodable, Identifiable, Sendable {
    let entityId: String
    let cause: String?
    let effect: String?
    let headerText: String?
    let descriptionText: String?
    let routeIds: [String]?
    let stopIds: [String]?
    let activeStart: String?
    let activeEnd: String?
    let freshness: String

    var id: String { entityId }
}

struct RealtimeFeedSummary: Decodable, Sendable {
    let providerId: String
    let feedId: String
    let freshness: String
    let sourceTimestamp: String?
    let receivedAt: String?
}

struct BboxVehiclePositionsResponse: Decodable, Sendable {
    let bbox: String
    let freshness: String
    let vehicles: [BboxVehiclePosition]
    let feeds: [RealtimeFeedSummary]
    let truncated: Bool?
    let notes: [String]?

    func asVehiclePositionsResponse() -> VehiclePositionsResponse {
        let lead = feeds.first
        return VehiclePositionsResponse(
            providerId: lead?.providerId ?? "viewport",
            feedId: lead?.feedId ?? "vehicle-positions",
            freshness: freshness,
            sourceTimestamp: lead?.sourceTimestamp,
            receivedAt: lead?.receivedAt,
            vehicles: vehicles.map(\.asVehiclePosition),
            notes: notes
        )
    }
}

struct BboxVehiclePosition: Decodable, Sendable {
    let providerId: String
    let feedId: String
    let entityId: String
    let tripId: String?
    let routeId: String?
    let vehicleId: String?
    let vehicleLabel: String?
    let lat: Double
    let lon: Double
    let bearing: Float?
    let currentStopSequence: Int?
    let stopId: String?
    let currentStatus: String?
    let freshness: String
    let sourceTimestamp: String?

    var asVehiclePosition: VehiclePosition {
        VehiclePosition(
            entityId: entityId,
            tripId: tripId,
            routeId: routeId,
            vehicleId: vehicleId,
            vehicleLabel: vehicleLabel,
            lat: lat,
            lon: lon,
            bearing: bearing,
            currentStopSequence: currentStopSequence,
            stopId: stopId,
            currentStatus: currentStatus,
            freshness: freshness,
            sourceTimestamp: sourceTimestamp
        )
    }
}

struct DisruptionsResponse: Decodable, Sendable {
    let freshness: String
    let alerts: [DisruptionAlert]
    let feeds: [RealtimeFeedSummary]
    let truncated: Bool?
    let notes: [String]?

    func asServiceAlertsResponse(providerIds: [String]? = nil) -> ServiceAlertsResponse {
        let scopedAlerts: [DisruptionAlert]
        let scopedFeeds: [RealtimeFeedSummary]
        if let providerIds {
            let allowed = Set(providerIds)
            scopedAlerts = alerts.filter { allowed.contains($0.providerId) }
            scopedFeeds = feeds.filter { allowed.contains($0.providerId) }
        } else {
            scopedAlerts = alerts
            scopedFeeds = feeds
        }
        let lead = scopedFeeds.first
        return ServiceAlertsResponse(
            providerId: lead?.providerId ?? "disruptions",
            feedId: lead?.feedId ?? "service-alerts",
            freshness: freshness,
            sourceTimestamp: lead?.sourceTimestamp,
            receivedAt: lead?.receivedAt,
            alerts: scopedAlerts.map(\.asServiceAlert),
            notes: notes
        )
    }

    var isUnloaded: Bool {
        let unknown = freshness.uppercased() == "UNKNOWN"
        let missing = (notes ?? []).contains {
            $0.hasPrefix("No GTFS-RT") || $0.contains("unavailable, not all-clear")
        }
        return unknown && feeds.isEmpty && missing
    }
}

struct DisruptionAlert: Decodable, Sendable {
    let providerId: String
    let feedId: String
    let entityId: String
    let cause: String?
    let effect: String?
    let headerText: String?
    let descriptionText: String?
    let routeIds: [String]?
    let stopIds: [String]?
    let activeStart: String?
    let activeEnd: String?
    let freshness: String

    var asServiceAlert: ServiceAlert {
        ServiceAlert(
            entityId: entityId,
            cause: cause,
            effect: effect,
            headerText: headerText,
            descriptionText: descriptionText,
            routeIds: routeIds,
            stopIds: stopIds,
            activeStart: activeStart,
            activeEnd: activeEnd,
            freshness: freshness
        )
    }
}

enum ViewportBbox {
    static func around(lat: Double, lon: Double, radiusM: Int) -> String {
        let safeRadius = min(max(radiusM, 1), 50_000)
        let latDelta = Double(safeRadius) / 111_320.0
        let lonScale = max(cos(lat * .pi / 180.0), 0.01)
        let lonDelta = Double(safeRadius) / (111_320.0 * lonScale)
        let minLat = min(max(lat - latDelta, -90.0), 90.0)
        let maxLat = min(max(lat + latDelta, -90.0), 90.0)
        let minLon = min(max(lon - lonDelta, -180.0), 180.0)
        let maxLon = min(max(lon + lonDelta, -180.0), 180.0)
        return "\(minLat),\(minLon),\(maxLat),\(maxLon)"
    }

    static let maxSpanDegrees = 5.0

    /// Spec bbox from a visible map region. Nil when the region is invalid or too wide.
    static func fromVisibleRegion(
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double
    ) -> String? {
        guard minLat.isFinite, minLon.isFinite, maxLat.isFinite, maxLon.isFinite else { return nil }
        guard (-90.0 ... 90.0).contains(minLat), (-90.0 ... 90.0).contains(maxLat) else { return nil }
        guard (-180.0 ... 180.0).contains(minLon), (-180.0 ... 180.0).contains(maxLon) else { return nil }
        guard minLat <= maxLat, minLon <= maxLon else { return nil }
        guard maxLat - minLat <= maxSpanDegrees, maxLon - minLon <= maxSpanDegrees else { return nil }
        return "\(minLat),\(minLon),\(maxLat),\(maxLon)"
    }
}

// MARK: - Schedule provenance (SharedSdk ScheduleDataSource)

/// Offline schedule cache provenance from SharedSdk — distinct from board/row observation freshness.
enum ScheduleProvenance: String, Decodable, Sendable {
    case network = "NETWORK"
    case cache = "CACHE"
    case stale = "STALE"

    init(raw: String) {
        self = ScheduleProvenance(rawValue: raw.uppercased()) ?? .network
    }

    var isFromCache: Bool {
        self == .cache || self == .stale
    }
}

/// Visible timestamp for cached departure boards. A missing fetch time is never invented.
func cachedDeparturesTimestampLabel(fetchedAtEpochMs: Int64, timeZone: String?) -> String {
    guard fetchedAtEpochMs > 0 else {
        return "Cache timestamp unavailable"
    }
    let zoneName = {
        let trimmed = timeZone?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return trimmed.isEmpty ? "UTC" : trimmed
    }()
    let formatter = DateFormatter()
    formatter.locale = Locale(identifier: "en_US_POSIX")
    formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
    formatter.timeZone = TimeZone(identifier: zoneName) ?? TimeZone(secondsFromGMT: 0)
    let date = Date(timeIntervalSince1970: TimeInterval(fetchedAtEpochMs) / 1000)
    let zoneLabel = formatter.timeZone?.identifier ?? "UTC"
    return "Cached departures fetched at \(formatter.string(from: date)) \(zoneLabel)"
}

/// Envelope returned by `ScheduleService` / `ScheduleIosFacade` JSON.
/// `Payload` must be `Sendable` so this type stays Swift 6–safe under strict concurrency.
struct ScheduleFetchEnvelope<Payload: Decodable & Sendable>: Decodable, Sendable {
    let source: ScheduleProvenance
    let fetchedAtEpochMs: Int64
    let data: Payload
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

    /// Short visible badge text; matches Android `FreshnessKind.userLabel()`.
    var displayLabel: String {
        switch self {
        case .scheduled: return NSLocalizedString("freshness_scheduled", comment: "")
        case .liveOperator: return NSLocalizedString("freshness_live_operator", comment: "")
        case .predicted: return NSLocalizedString("freshness_predicted", comment: "")
        case .stale: return NSLocalizedString("freshness_stale", comment: "")
        case .unknown: return NSLocalizedString("freshness_unknown", comment: "")
        case .cancelled: return NSLocalizedString("freshness_cancelled", comment: "")
        }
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
