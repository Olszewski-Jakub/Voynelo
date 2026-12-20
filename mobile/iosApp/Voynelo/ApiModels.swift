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
    var stopCode: String? = nil
    var translatedStopName: String? = nil
    let timeZone: String?
    var snapshotId: String? = nil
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
    let timeZone: String?
    var translatedStopName: String? = nil
    var snapshotId: String? = nil
    let routes: [StopRouteHit]
    let routesTruncated: Bool?
}

struct StopRouteHit: Decodable, Identifiable, Sendable {
    let id: String
    var externalId: String? = nil
    let shortName: String?
    let longName: String?
    let routeType: Int
    let mode: String?
    var timeZone: String? = nil
    var color: String? = nil
    var textColor: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var providerId: String? = nil
    var feedId: String? = nil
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
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var platformCode: String? = nil
    var color: String? = nil
    var textColor: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var tripShortName: String? = nil
    var pickupType: Int? = nil
    var dropOffType: Int? = nil
    var stopHeadsign: String? = nil
    var directionId: Int? = nil
    var blockId: String? = nil
    var timepoint: Int? = nil
    var wheelchairAccessible: Int? = nil
    var bikesAllowed: Int? = nil
    var serviceException: Int? = nil
    var serviceDays: [String]? = nil
    var serviceStartDate: String? = nil
    var serviceEndDate: String? = nil
    var addedServiceDates: [String]? = nil
    var removedServiceDates: [String]? = nil
    var serviceExceptionsTruncated: Bool? = nil
    var arrivalTime: String? = nil
    var arrivalTimeSeconds: Int? = nil
}

func nearbyNextDepartureLabel(_ stop: NearbyStop) -> String {
    guard let next = stop.nextDeparture else {
        return L10n.t("nearby_no_remaining")
    }
    let shortName = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let route =
        shortName.isEmpty
            ? (next.routeId.split(separator: "/").last.map(String.init) ?? next.routeId)
            : shortName
    let publishedMode = publishedModeLabel(next.mode) ?? ""
    let mode = publishedMode.isEmpty ? "" : " · \(publishedMode)"
    let publishedHead = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let publishedStopHead = next.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let head = publishedHead.isEmpty ? publishedStopHead : publishedHead
    let headsign = head.isEmpty ? "" : " · \(head)"
    if next.freshness.uppercased() == "CANCELLED" {
        return "\(route)\(mode)\(headsign) · \(L10n.t("nearby_cancelled_word")) · \(next.departureTime) · \(ObservationFreshness(raw: next.freshness).displayLabel)"
    }
    let countdown = nearbyCountdownLabel(next).map { " · \($0)" } ?? ""
    let delay = departureDelayLabel(next.delaySeconds).map { " · \($0)" } ?? ""
    return "\(route)\(mode)\(headsign)\(countdown) · \(next.departureTime)\(delay) · \(ObservationFreshness(raw: next.freshness).displayLabel)"
}

func nearbyCountdownLabel(_ next: NearbyNextDeparture, now: Date = Date()) -> String? {
    let estimated = next.estimatedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let planned = next.plannedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let minutes: Int?
    if !estimated.isEmpty || !planned.isEmpty {
        if next.freshness.uppercased() == "CANCELLED" {
            minutes = nil
        } else {
            let raw = !estimated.isEmpty ? estimated : planned
            if let instant = parsePublishedInstant(raw) {
                let delta = instant.timeIntervalSince(now)
                if delta < 0 {
                    minutes = nil
                } else {
                    let value = Int(delta / 60)
                    minutes = value > 90 ? nil : value
                }
            } else {
                minutes = nil
            }
        }
    } else if next.minutesUntil > 90 {
        minutes = nil
    } else {
        minutes = max(next.minutesUntil, 0)
    }
    guard let minutes else { return nil }
    if minutes <= 0 { return L10n.t("nearby_due") }
    if minutes == 1 { return L10n.t("nearby_in_one_min") }
    return L10n.format("nearby_in_minutes", minutes)
}

func departureDelayLabel(_ delaySeconds: Int?) -> String? {
    guard let delay = delaySeconds, delay != 0 else { return nil }
    let absDelay = abs(delay)
    let minutes = absDelay / 60
    let seconds = absDelay % 60
    let magnitude: String
    if minutes > 0 && seconds == 0 {
        magnitude = minutes == 1 ? L10n.t("delay_one_minute") : L10n.format("delay_minutes", minutes)
    } else if minutes > 0 {
        magnitude = L10n.format("delay_minutes_seconds", minutes, seconds)
    } else {
        magnitude = L10n.format("delay_seconds", seconds)
    }
    return delay > 0 ? "+\(magnitude)" : "-\(magnitude)"
}

func departureBoardTimeLabel(_ row: ScheduledDeparture) -> String {
    if row.freshness.uppercased() == "CANCELLED" {
        let scheduled = row.scheduledDepartureTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let time = scheduled.isEmpty ? row.departureTime : scheduled
        return L10n.format("departure_cancelled_scheduled", time)
    }
    let scheduled = row.scheduledDepartureTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let delay = departureDelayLabel(row.delaySeconds)
    if !scheduled.isEmpty && scheduled != row.departureTime, let delay {
        return "\(row.departureTime) · \(L10n.format("departure_scheduled", scheduled)) · \(delay)"
    }
    if !scheduled.isEmpty && scheduled != row.departureTime {
        return "\(row.departureTime) · \(L10n.format("departure_scheduled", scheduled))"
    }
    if let delay {
        return "\(row.departureTime) · \(delay)"
    }
    return row.departureTime
}

/// Minutes until the official estimated instant, or the planned instant when no estimate exists.
/// Cancelled, missing, past, and more-than-90-minute departures stay unmarked.
func plannerIntermediateCountdownMinutes(_ stop: JourneyIntermediateStop, now: Date = Date()) -> Int? {
    let freshness = (stop.freshness ?? "SCHEDULED").uppercased()
    if freshness == "CANCELLED" { return nil }
    let estimatedDeparture = stop.estimatedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines)
    let estimatedArrival = stop.estimatedArrivalAt?.trimmingCharacters(in: .whitespacesAndNewlines)
    let plannedDeparture = stop.plannedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines)
    let plannedArrival = stop.plannedArrivalAt?.trimmingCharacters(in: .whitespacesAndNewlines)
    let raw = [estimatedDeparture, estimatedArrival, plannedDeparture, plannedArrival]
        .compactMap { $0 }
        .first { !$0.isEmpty }
    guard let raw, let instant = parsePublishedInstant(raw) else { return nil }
    let delta = instant.timeIntervalSince(now)
    if delta < 0 { return nil }
    let minutes = Int(delta / 60)
    if minutes > 90 { return nil }
    return minutes
}

func plannerIntermediateCountdownLabel(_ stop: JourneyIntermediateStop, now: Date = Date()) -> String? {
    guard let minutes = plannerIntermediateCountdownMinutes(stop, now: now) else { return nil }
    if minutes == 0 { return L10n.t("nearby_due") }
    if minutes == 1 { return L10n.t("nearby_in_one_min") }
    return L10n.format("nearby_in_minutes", minutes)
}

func plannerLegCountdownMinutes(_ leg: JourneyLeg, now: Date = Date()) -> Int? {
    let mode = leg.mode.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
    if mode.isEmpty || mode == "WALK" { return nil }
    let freshness = (leg.freshness ?? "SCHEDULED").uppercased()
    if freshness == "CANCELLED" { return nil }
    let estimated = leg.estimatedStartTime?.trimmingCharacters(in: .whitespacesAndNewlines)
    let planned = leg.fromPlannedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines)
    let start = leg.startTime?.trimmingCharacters(in: .whitespacesAndNewlines)
    let raw = [estimated, planned, start].compactMap { $0 }.first { !$0.isEmpty }
    guard let raw, let instant = parsePublishedInstant(raw) else { return nil }
    let delta = instant.timeIntervalSince(now)
    if delta < 0 { return nil }
    let minutes = Int(delta / 60)
    if minutes > 90 { return nil }
    return minutes
}

func plannerLegCountdownLabel(_ leg: JourneyLeg, now: Date = Date()) -> String? {
    guard let minutes = plannerLegCountdownMinutes(leg, now: now) else { return nil }
    if minutes == 0 { return L10n.t("nearby_due") }
    if minutes == 1 { return L10n.t("nearby_in_one_min") }
    return L10n.format("nearby_in_minutes", minutes)
}

/** Catalog alert cause. A missing cause stays absent. An unrecognized published token stays as published. */
func publishedAlertCauseLabel(_ raw: String?) -> String? {
    let token = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if token.isEmpty { return nil }
    switch token.uppercased() {
    case "UNKNOWN_CAUSE": return L10n.t("cause_unknown")
    case "OTHER_CAUSE": return L10n.t("cause_other")
    case "TECHNICAL_PROBLEM": return L10n.t("cause_technical")
    case "STRIKE": return L10n.t("cause_strike")
    case "DEMONSTRATION": return L10n.t("cause_demonstration")
    case "ACCIDENT": return L10n.t("cause_accident")
    case "HOLIDAY": return L10n.t("cause_holiday")
    case "WEATHER": return L10n.t("cause_weather")
    case "MAINTENANCE": return L10n.t("cause_maintenance")
    case "CONSTRUCTION": return L10n.t("cause_construction")
    case "POLICE_ACTIVITY": return L10n.t("cause_police")
    case "MEDICAL_EMERGENCY": return L10n.t("cause_medical")
    default: return token
    }
}

/** Catalog alert effect. A missing effect stays absent. An unrecognized published token stays as published. */
func publishedAlertEffectLabel(_ raw: String?) -> String? {
    let token = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if token.isEmpty { return nil }
    switch token.uppercased() {
    case "NO_SERVICE": return L10n.t("effect_no_service")
    case "REDUCED_SERVICE": return L10n.t("effect_reduced")
    case "SIGNIFICANT_DELAYS": return L10n.t("effect_delays")
    case "DETOUR": return L10n.t("effect_detour")
    case "ADDITIONAL_SERVICE": return L10n.t("effect_additional")
    case "MODIFIED_SERVICE": return L10n.t("effect_modified")
    case "OTHER_EFFECT": return L10n.t("effect_other")
    case "UNKNOWN_EFFECT": return L10n.t("effect_unknown")
    case "STOP_MOVED": return L10n.t("effect_stop_moved")
    case "NO_EFFECT": return L10n.t("effect_none")
    case "ACCESSIBILITY_ISSUE": return L10n.t("effect_accessibility")
    default: return token
    }
}

/** Catalog vehicle stop status. A missing status stays absent. An unrecognized published token stays as published. */
func publishedVehicleStatusLabel(_ raw: String?) -> String? {
    let token = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if token.isEmpty { return nil }
    switch token.uppercased() {
    case "INCOMING_AT": return L10n.t("status_incoming")
    case "STOPPED_AT": return L10n.t("status_stopped")
    case "IN_TRANSIT_TO": return L10n.t("status_in_transit")
    default: return token
    }
}

/** Catalog mode label. A missing mode stays absent. An unrecognized published token stays as published. */
func publishedModeLabel(_ raw: String?) -> String? {
    let token = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if token.isEmpty { return nil }
    switch token.uppercased() {
    case "TRAM": return L10n.t("mode_tram")
    case "SUBWAY": return L10n.t("mode_subway")
    case "RAIL": return L10n.t("mode_rail")
    case "BUS": return L10n.t("mode_bus")
    case "FERRY": return L10n.t("mode_ferry")
    case "CABLE_TRAM": return L10n.t("mode_cable_tram")
    case "AERIAL_LIFT": return L10n.t("mode_aerial_lift")
    case "FUNICULAR": return L10n.t("mode_funicular")
    case "TROLLEYBUS": return L10n.t("mode_trolleybus")
    case "MONORAIL": return L10n.t("mode_monorail")
    case "COACH": return L10n.t("mode_coach")
    case "WALK": return L10n.t("mode_walk")
    default: return token
    }
}

func departureCountdownMinutes(_ row: ScheduledDeparture, now: Date = Date()) -> Int? {
    if row.freshness.uppercased() == "CANCELLED" { return nil }
    let raw = [row.estimatedDepartureAt, row.plannedDepartureAt]
        .compactMap { $0?.trimmingCharacters(in: .whitespacesAndNewlines) }
        .first { !$0.isEmpty }
    guard let raw, let instant = parsePublishedInstant(raw) else { return nil }
    let delta = instant.timeIntervalSince(now)
    if delta < 0 { return nil }
    let minutes = Int(delta / 60)
    if minutes > 90 { return nil }
    return minutes
}

func departureCountdownLabel(_ row: ScheduledDeparture, now: Date = Date()) -> String? {
    guard let minutes = departureCountdownMinutes(row, now: now) else { return nil }
    if minutes == 0 { return L10n.t("nearby_due") }
    if minutes == 1 { return L10n.t("nearby_in_one_min") }
    return L10n.format("nearby_in_minutes", minutes)
}

func departureCountdownLabel(_ stop: TripStopTime, tripFreshness: String, now: Date = Date()) -> String? {
    if stop.freshness?.uppercased() == "CANCELLED" || tripFreshness.uppercased() == "CANCELLED" {
        return nil
    }
    let estimated = (stop.estimatedDepartureAt ?? stop.estimatedArrivalAt)?.trimmingCharacters(in: .whitespacesAndNewlines)
    let planned = (stop.plannedDepartureAt ?? stop.plannedArrivalAt)?.trimmingCharacters(in: .whitespacesAndNewlines)
    let raw = [estimated, planned].compactMap { $0 }.first { !$0.isEmpty }
    guard let raw, let instant = parsePublishedInstant(raw) else { return nil }
    let delta = instant.timeIntervalSince(now)
    if delta < 0 { return nil }
    let minutes = Int(delta / 60)
    if minutes > 90 { return nil }
    if minutes == 0 { return L10n.t("nearby_due") }
    if minutes == 1 { return L10n.t("nearby_in_one_min") }
    return L10n.format("nearby_in_minutes", minutes)
}

func departureCountdownLabel(_ stop: RouteStopCall, now: Date = Date()) -> String? {
    if stop.freshness?.uppercased() == "CANCELLED" {
        return nil
    }
    let estimated = (stop.estimatedDepartureAt ?? stop.estimatedArrivalAt)?.trimmingCharacters(in: .whitespacesAndNewlines)
    let planned = (stop.plannedDepartureAt ?? stop.plannedArrivalAt)?.trimmingCharacters(in: .whitespacesAndNewlines)
    let raw = [estimated, planned].compactMap { $0 }.first { !$0.isEmpty }
    guard let raw, let instant = parsePublishedInstant(raw) else { return nil }
    let delta = instant.timeIntervalSince(now)
    if delta < 0 { return nil }
    let minutes = Int(delta / 60)
    if minutes > 90 { return nil }
    if minutes == 0 { return L10n.t("nearby_due") }
    if minutes == 1 { return L10n.t("nearby_in_one_min") }
    return L10n.format("nearby_in_minutes", minutes)
}

func favouriteDepartureTimeLabel(_ next: ScheduledDeparture) -> String {
    let clock = departureBoardTimeLabel(next)
    guard let countdown = departureCountdownLabel(next) else { return clock }
    return "\(countdown) · \(clock)"
}

func parsePublishedInstant(_ raw: String) -> Date? {
    let formatter = ISO8601DateFormatter()
    formatter.formatOptions = [.withInternetDateTime]
    if let date = formatter.date(from: raw) { return date }
    formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
    return formatter.date(from: raw)
}

func nearbyPlatformLabel(_ stop: NearbyStop) -> String? {
    publishedPlatformLabel(stop.nextDeparture?.platformCode ?? stop.platformCode)
}

func nearbyTimeZoneLabel(_ stop: NearbyStop) -> String? {
    let zone = (stop.timeZone ?? stop.nextDeparture?.timeZone)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return zone.isEmpty ? nil : L10n.format("timezone_value", zone)
}

func publishedRouteLongName(_ name: String?) -> String? {
    let trimmed = name?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return trimmed.isEmpty ? nil : trimmed
}

func nearbyRouteLongNameLabel(_ stop: NearbyStop) -> String? {
    publishedRouteLongName(stop.nextDeparture?.routeLongName)
}

func nearbyAgencyNameLabel(_ stop: NearbyStop) -> String? {
    publishedAgencyName(stop.nextDeparture?.agencyName)
}

func nearbyAgencyUrlLabel(_ stop: NearbyStop) -> String? {
    publishedAgencyUrl(stop.nextDeparture?.agencyUrl)
}

func nearbyAgencyLangLabel(_ stop: NearbyStop) -> String? {
    publishedAgencyLang(stop.nextDeparture?.agencyLang)
}

func nearbyTripShortNameLabel(_ stop: NearbyStop) -> String? {
    publishedTripShortName(stop.nextDeparture?.tripShortName)
}

func favouriteTimeZoneLabel(_ timeZone: String?) -> String? {
    let zone = timeZone?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return zone.isEmpty ? nil : L10n.format("timezone_value", zone)
}

func publishedTripShortName(_ raw: String?) -> String? {
    let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return trimmed.isEmpty ? nil : trimmed
}

func publishedBlockId(_ raw: String?) -> String? {
    let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return trimmed.isEmpty ? nil : trimmed
}

func publishedBlockIdLabel(_ raw: String?) -> String? {
    guard let block = publishedBlockId(raw) else { return nil }
    return L10n.format("block_id_value", block)
}


func publishedWheelchairLabel(_ value: Int?) -> String? {
    switch value {
    case 1: return L10n.t("wheelchair_accessible")
    case 2: return L10n.t("wheelchair_not_accessible")
    default: return nil
    }
}

func publishedBikesLabel(_ value: Int?) -> String? {
    switch value {
    case 1: return L10n.t("bikes_allowed")
    case 2: return L10n.t("bikes_not_allowed")
    default: return nil
    }
}

func publishedServiceExceptionLabel(_ value: Int?) -> String? {
    switch value {
    case 1: return L10n.t("service_added")
    case 2: return L10n.t("service_removed")
    default: return nil
    }
}

func publishedDistinctArrival(_ arrivalTime: String?, _ departureTime: String?) -> String? {
    let arrival = arrivalTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let departure = departureTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    guard !arrival.isEmpty, !departure.isEmpty, arrival != departure else { return nil }
    return arrival
}

func publishedStopCoordinate(_ lat: Double?, _ lon: Double?) -> (Double, Double)? {
    guard let lat, let lon, lat.isFinite, lon.isFinite,
          (-90.0 ... 90.0).contains(lat), (-180.0 ... 180.0).contains(lon)
    else {
        return nil
    }
    return (lat, lon)
}

func publishedOvernightPlanned(_ clock: String?, _ plannedAt: String?) -> String? {
    let published = clock?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let planned = plannedAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    guard !published.isEmpty, !planned.isEmpty else { return nil }
    let hourText = published.split(separator: ":").first.map(String.init) ?? ""
    guard let hour = Int(hourText), hour >= 24 else { return nil }
    return planned
}

func publishedDistinctPlanned(_ plannedAt: String?, _ itineraryTime: String?) -> String? {
    let planned = plannedAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let itinerary = itineraryTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    guard !planned.isEmpty else { return nil }
    if !itinerary.isEmpty, planned == itinerary { return nil }
    return planned
}

func publishedServiceDayNames(_ days: [String]?) -> String? {
    let labels = [
        ("monday", "Monday"),
        ("tuesday", "Tuesday"),
        ("wednesday", "Wednesday"),
        ("thursday", "Thursday"),
        ("friday", "Friday"),
        ("saturday", "Saturday"),
        ("sunday", "Sunday"),
    ]
    let present = Set((days ?? []).map { $0.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() })
    let names = labels.compactMap { token, label in present.contains(token) ? label : nil }
    return names.isEmpty ? nil : names.joined(separator: ", ")
}

func publishedServiceDatesLabel(_ start: String?, _ end: String?) -> String? {
    let from = start?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let to = end?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    guard !from.isEmpty, !to.isEmpty else { return nil }
    return L10n.format("service_dates", from, to)
}

func publishedServiceDaysLabel(_ days: [String]?) -> String? {
    guard let names = publishedServiceDayNames(days) else { return nil }
    return L10n.format("service_days", names)
}

func publishedServiceDateList(_ dates: [String]?) -> String? {
    let values = (dates ?? []).map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
    return values.isEmpty ? nil : values.joined(separator: ", ")
}

func nearbyWheelchairLabel(_ stop: NearbyStop) -> String? {
    publishedWheelchairLabel(stop.nextDeparture?.wheelchairAccessible)
}

func nearbyBikesLabel(_ stop: NearbyStop) -> String? {
    publishedBikesLabel(stop.nextDeparture?.bikesAllowed)
}

func publishedApproximateTimepointLabel(_ timepoint: Int?) -> String? {
    timepoint == 0 ? L10n.t("timepoint_approximate") : nil
}

func nearbyBlockIdLabel(_ stop: NearbyStop) -> String? {
    publishedBlockIdLabel(stop.nextDeparture?.blockId)
}

func nearbyApproximateTimepointLabel(_ stop: NearbyStop) -> String? {
    publishedApproximateTimepointLabel(stop.nextDeparture?.timepoint)
}

func publishedAgencyName(_ raw: String?) -> String? {
    let name = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return name.isEmpty ? nil : name
}

func publishedAgencyLang(_ raw: String?) -> String? {
    let value = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if value.isEmpty || value.contains(where: { $0.isWhitespace }) {
        return nil
    }
    return value
}

func publishedAgencyUrl(_ raw: String?) -> String? {
    let value = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if value.isEmpty || value.contains(where: { $0.isWhitespace }) {
        return nil
    }
    let scheme = value.split(separator: ":", maxSplits: 1, omittingEmptySubsequences: false).first?.lowercased() ?? "" // pragma: allowlist secret
    guard scheme == "http" || scheme == "https", value.contains("://") else {
        return nil
    }
    return value
}

func publishedTranslatedStopName(_ publishedName: String?, _ translated: String?) -> String? {
    let value = translated?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if value.isEmpty { return nil }
    let published = publishedName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if value == published { return nil }
    return value
}

func publishedTranslatedStopNameLabel(_ publishedName: String?, _ translated: String?) -> String? {
    guard let value = publishedTranslatedStopName(publishedName, translated) else { return nil }
    return L10n.format("translated_stop_name", value)
}

func publishedStopCodeLabel(_ stopCode: String?) -> String? {
    let code = stopCode?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return code.isEmpty ? nil : L10n.format("stop_code_value", code)
}

func publishedPlatformLabel(_ platformCode: String?) -> String? {
    let platform = platformCode?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return platform.isEmpty ? nil : L10n.format("platform_named", platform)
}

func publishedStopHeadsignLabel(_ stopHeadsign: String?) -> String? {
    let value = stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return value.isEmpty ? nil : L10n.format("stop_headsign_value", value)
}

func publishedPickupLabel(_ pickupType: Int?) -> String? {
    switch pickupType {
    case 1: return L10n.t("pickup_none")
    case 2: return L10n.t("pickup_phone")
    case 3: return L10n.t("pickup_coordinate")
    default: return nil
    }
}

func publishedDropOffLabel(_ dropOffType: Int?) -> String? {
    switch dropOffType {
    case 1: return L10n.t("drop_off_none")
    case 2: return L10n.t("drop_off_phone")
    case 3: return L10n.t("drop_off_coordinate")
    default: return nil
    }
}

func publishedProvenanceLabel(_ provenance: String?) -> String? {
    let token = provenance?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return token.isEmpty ? nil : L10n.format("provenance_named", token)
}

/// Current-day boards hide departures already past in the agency timezone.
/// A board for another service date stays a full-day timetable.
func remainingDeparturesBoard(_ board: StopDeparturesResponse, now: Date = Date()) -> StopDeparturesResponse {
    let boardZone = board.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if boardZone.isEmpty {
        let remaining = board.departures.filter { row in
            let zoneName = row.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            guard let zone = TimeZone(identifier: zoneName) else { return true }
            var calendar = Calendar(identifier: .gregorian)
            calendar.timeZone = zone
            let parts = calendar.dateComponents([.year, .month, .day, .hour, .minute, .second], from: now)
            let currentServiceDate = String(format: "%04d-%02d-%02d", parts.year ?? 0, parts.month ?? 0, parts.day ?? 0)
            let afterSeconds = (parts.hour ?? 0) * 3600 + (parts.minute ?? 0) * 60 + (parts.second ?? 0)
            let rowDate = row.serviceDate ?? board.serviceDate
            if rowDate == currentServiceDate { return row.departureTimeSeconds >= afterSeconds }
            let previous = calendar.date(byAdding: .day, value: -1, to: calendar.date(from: parts) ?? now)
            let previousParts = previous.map { calendar.dateComponents([.year, .month, .day], from: $0) }
            let previousServiceDate = previousParts.map { String(format: "%04d-%02d-%02d", $0.year ?? 0, $0.month ?? 0, $0.day ?? 0) }
            if rowDate == previousServiceDate { return row.departureTimeSeconds >= 86_400 + afterSeconds }
            return false // pragma: allowlist secret
        }
        return StopDeparturesResponse(
            stopId: board.stopId,
            stopName: board.stopName,
            serviceDate: board.serviceDate,
            timeZone: board.timeZone,
            freshness: remainingBoardFreshness(sourceFreshness: board.freshness, remaining: remaining),
            departures: remaining,
            sourceTimestamp: board.sourceTimestamp,
            receivedAt: board.receivedAt,
            platformCode: board.platformCode,
            stopCode: board.stopCode,
            translatedStopName: board.translatedStopName,
            externalId: board.externalId,
            snapshotId: board.snapshotId,
            providerId: board.providerId,
            feedId: board.feedId
        )
    }
    let zone = TimeZone(identifier: boardZone) ?? TimeZone(secondsFromGMT: 0)!
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = zone
    let parts = calendar.dateComponents([.year, .month, .day, .hour, .minute, .second], from: now)
    let currentServiceDate = String(
        format: "%04d-%02d-%02d",
        parts.year ?? 0,
        parts.month ?? 0,
        parts.day ?? 0
    )
    guard board.serviceDate == currentServiceDate else { return board }
    let afterSeconds = (parts.hour ?? 0) * 3600 + (parts.minute ?? 0) * 60 + (parts.second ?? 0)
    let previousServiceDate = calendar.date(byAdding: .day, value: -1, to: calendar.date(from: parts) ?? now)
        .map { previous -> String in
            let previousParts = calendar.dateComponents([.year, .month, .day], from: previous)
            return String(
                format: "%04d-%02d-%02d",
                previousParts.year ?? 0,
                previousParts.month ?? 0,
                previousParts.day ?? 0
            )
        }
    let remaining = board.departures.filter { row in
        let rowDate = row.serviceDate ?? board.serviceDate
        if rowDate == currentServiceDate {
            return row.departureTimeSeconds >= afterSeconds
        }
        if rowDate == previousServiceDate {
            return row.departureTimeSeconds >= 86_400 + afterSeconds
        }
        return true
    }
    return StopDeparturesResponse(
        stopId: board.stopId,
        stopName: board.stopName,
        serviceDate: board.serviceDate,
        timeZone: board.timeZone,
        freshness: remainingBoardFreshness(sourceFreshness: board.freshness, remaining: remaining),
        departures: remaining,
        sourceTimestamp: board.sourceTimestamp,
        receivedAt: board.receivedAt,
        platformCode: board.platformCode,
        stopCode: board.stopCode,
        translatedStopName: board.translatedStopName,
        externalId: board.externalId,
        snapshotId: board.snapshotId,
        providerId: board.providerId,
        feedId: board.feedId
    )
}

/// Current-day route timetables hide departures already past in the agency timezone.
func remainingRouteDepartures(_ board: RouteDeparturesResponse, now: Date = Date()) -> [ScheduledDeparture] {
    let zone = TimeZone(identifier: board.timeZone) ?? TimeZone(secondsFromGMT: 0)!
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = zone
    let parts = calendar.dateComponents([.year, .month, .day, .hour, .minute, .second], from: now)
    let currentServiceDate = String(
        format: "%04d-%02d-%02d",
        parts.year ?? 0,
        parts.month ?? 0,
        parts.day ?? 0
    )
    guard board.serviceDate == currentServiceDate else { return board.departures }
    let afterSeconds = (parts.hour ?? 0) * 3600 + (parts.minute ?? 0) * 60 + (parts.second ?? 0)
    let previousServiceDate = calendar.date(byAdding: .day, value: -1, to: calendar.date(from: parts) ?? now)
        .map { previous -> String in
            let previousParts = calendar.dateComponents([.year, .month, .day], from: previous)
            return String(
                format: "%04d-%02d-%02d",
                previousParts.year ?? 0,
                previousParts.month ?? 0,
                previousParts.day ?? 0
            )
        }
    return board.departures.filter { row in
        let rowDate = row.serviceDate ?? board.serviceDate
        if rowDate == currentServiceDate {
            return row.departureTimeSeconds >= afterSeconds
        }
        if rowDate == previousServiceDate {
            return row.departureTimeSeconds >= 86_400 + afterSeconds
        }
        return true
    }
}

func remainingBoardFreshness(sourceFreshness: String, remaining: [ScheduledDeparture]) -> String {
    if remaining.isEmpty { return sourceFreshness }
    if remaining.allSatisfy({ $0.freshness.uppercased() == "CANCELLED" }) { return "CANCELLED" }
    let anyLive = remaining.contains { $0.freshness.uppercased() == "LIVE_OPERATOR" }
    if sourceFreshness.uppercased() == "STALE" && !anyLive { return "STALE" }
    if anyLive { return "LIVE_OPERATOR" }
    return "SCHEDULED"
}

func departureInstantCaption(plannedDepartureAt: String?, estimatedDepartureAt: String?) -> String? {
    let planned = plannedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let estimated = estimatedDepartureAt?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if !planned.isEmpty && !estimated.isEmpty {
        return L10n.format("planned_estimated", planned, estimated)
    }
    if !planned.isEmpty {
        return L10n.format("planned_named", planned)
    }
    if !estimated.isEmpty {
        return L10n.format("estimated_named", estimated)
    }
    return nil
}

// MARK: - Departures

struct StopDeparturesResponse: Decodable, Sendable {
    let stopId: String
    let stopName: String
    let serviceDate: String
    let timeZone: String?
    let freshness: String
    let departures: [ScheduledDeparture]
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var platformCode: String? = nil
    var stopCode: String? = nil
    var translatedStopName: String? = nil
    var externalId: String? = nil
    var snapshotId: String? = nil
    var providerId: String? = nil
    var feedId: String? = nil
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
    let serviceDate: String?
    let stopId: String?
    let stopName: String?
    var platformCode: String? = nil
    var stopCode: String? = nil
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var timeZone: String? = nil
    var color: String? = nil
    var textColor: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var tripShortName: String? = nil
    var pickupType: Int? = nil
    var dropOffType: Int? = nil
    var stopHeadsign: String? = nil
    var directionId: Int? = nil
    var blockId: String? = nil
    var timepoint: Int? = nil
    var wheelchairAccessible: Int? = nil
    var bikesAllowed: Int? = nil
    var serviceException: Int? = nil
    var serviceDays: [String]? = nil
    var serviceStartDate: String? = nil
    var serviceEndDate: String? = nil
    var addedServiceDates: [String]? = nil
    var removedServiceDates: [String]? = nil
    var serviceExceptionsTruncated: Bool? = nil
    var translatedStopName: String? = nil

    var id: String { "\(tripId)#\(stopSequence)#\(departureTimeSeconds)" }
}

struct RouteDeparturesResponse: Decodable, Sendable {
    let routeId: String
    let routeShortName: String?
    let routeLongName: String?
    let serviceDate: String
    let timeZone: String
    let freshness: String
    let departures: [ScheduledDeparture]
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var externalId: String? = nil
    var snapshotId: String? = nil
    var providerId: String? = nil
    var feedId: String? = nil
}

// MARK: - Search

struct SearchResponse: Decodable, Sendable {
    let query: String
    let stops: [SearchStopHit]
    let routes: [SearchRouteHit]
    let stopsTruncated: Bool?
    let routesTruncated: Bool?
}

struct SearchStopHit: Decodable, Identifiable, Sendable, Hashable {
    let id: String
    let name: String
    let lat: Double?
    let lon: Double?
    let providerId: String
    let feedId: String
    var externalId: String? = nil
    var platformCode: String? = nil
    var stopCode: String? = nil
    var timeZone: String? = nil
    var translatedStopName: String? = nil
    var snapshotId: String? = nil
}

struct SearchRouteHit: Decodable, Identifiable, Sendable, Hashable {
    let id: String
    let shortName: String?
    let longName: String?
    let routeType: Int
    let providerId: String
    let feedId: String
    var externalId: String? = nil
    let mode: String?
    var timeZone: String? = nil
    var color: String? = nil
    var textColor: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var snapshotId: String? = nil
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
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    let providerId: String
    let feedId: String
    let snapshotId: String
    let serviceDate: String?
    let timeZone: String?
    let directions: [RouteDirection]?
    let directionsTruncated: Bool?

    func replacingDirections(_ directions: [RouteDirection], truncated: Bool) -> RouteDetailResponse {
        RouteDetailResponse(
            id: id,
            externalId: externalId,
            shortName: shortName,
            longName: longName,
            description: description,
            routeType: routeType,
            mode: mode,
            color: color,
            textColor: textColor,
            agencyId: agencyId,
            agencyName: agencyName,
            agencyUrl: agencyUrl,
            agencyLang: agencyLang,
            providerId: providerId,
            feedId: feedId,
            snapshotId: snapshotId,
            serviceDate: serviceDate,
            timeZone: timeZone,
            directions: directions,
            directionsTruncated: truncated
        )
    }
}

struct RouteDirection: Decodable, Identifiable, Sendable {
    let directionId: Int?
    let headsign: String?
    let tripId: String
    let canonicalTripId: String?
    let shapeId: String?
    let operatesOnServiceDate: Bool?
    let stops: [RouteStopCall]?
    let stopsTruncated: Bool?
    let shape: [RouteShapePoint]?
    let shapeTruncated: Bool?
    var freshness: String? = nil
    var provenance: String? = nil
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var realtimeApplied: Bool? = nil
    var realtimeStaleRejected: Bool? = nil
    var tripShortName: String? = nil
    var blockId: String? = nil
    var wheelchairAccessible: Int? = nil
    var bikesAllowed: Int? = nil
    var serviceException: Int? = nil
    var serviceDays: [String]? = nil
    var serviceStartDate: String? = nil
    var serviceEndDate: String? = nil
    var addedServiceDates: [String]? = nil
    var removedServiceDates: [String]? = nil
    var serviceExceptionsTruncated: Bool? = nil

    var id: String { tripId }

    func replacingShape(_ shape: [RouteShapePoint], truncated: Bool) -> RouteDirection {
        RouteDirection(
            directionId: directionId,
            headsign: headsign,
            tripId: tripId,
            canonicalTripId: canonicalTripId,
            shapeId: shapeId,
            operatesOnServiceDate: operatesOnServiceDate,
            stops: stops,
            stopsTruncated: stopsTruncated,
            shape: shape,
            shapeTruncated: truncated,
            freshness: freshness,
            provenance: provenance,
            sourceTimestamp: sourceTimestamp,
            receivedAt: receivedAt,
            realtimeApplied: realtimeApplied,
            realtimeStaleRejected: realtimeStaleRejected,
            tripShortName: tripShortName,
            blockId: blockId,
            wheelchairAccessible: wheelchairAccessible,
            bikesAllowed: bikesAllowed,
            serviceException: serviceException,
            serviceDays: serviceDays,
            serviceStartDate: serviceStartDate,
            serviceEndDate: serviceEndDate,
            addedServiceDates: addedServiceDates,
            removedServiceDates: removedServiceDates,
            serviceExceptionsTruncated: serviceExceptionsTruncated
        )
    }

    func replacingStops(_ stops: [RouteStopCall], truncated: Bool) -> RouteDirection {
        RouteDirection(
            directionId: directionId,
            headsign: headsign,
            tripId: tripId,
            canonicalTripId: canonicalTripId,
            shapeId: shapeId,
            operatesOnServiceDate: operatesOnServiceDate,
            stops: stops,
            stopsTruncated: truncated,
            shape: shape,
            shapeTruncated: shapeTruncated,
            freshness: freshness,
            provenance: provenance,
            sourceTimestamp: sourceTimestamp,
            receivedAt: receivedAt,
            realtimeApplied: realtimeApplied,
            realtimeStaleRejected: realtimeStaleRejected,
            tripShortName: tripShortName,
            blockId: blockId,
            wheelchairAccessible: wheelchairAccessible,
            bikesAllowed: bikesAllowed,
            serviceException: serviceException,
            serviceDays: serviceDays,
            serviceStartDate: serviceStartDate,
            serviceEndDate: serviceEndDate,
            addedServiceDates: addedServiceDates,
            removedServiceDates: removedServiceDates,
            serviceExceptionsTruncated: serviceExceptionsTruncated
        )
    }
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
    let operatesOnServiceDate: Bool?
    let routeType: Int?
    let mode: String?
    let freshness: String
    let provenance: String?
    let sourceTimestamp: String?
    let receivedAt: String?
    let realtimeApplied: Bool?
    let realtimeStaleRejected: Bool?
    var color: String? = nil
    var textColor: String? = nil
    var agencyId: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var blockId: String? = nil
    var wheelchairAccessible: Int? = nil
    var bikesAllowed: Int? = nil
    var serviceException: Int? = nil
    var serviceDays: [String]? = nil
    var serviceStartDate: String? = nil
    var serviceEndDate: String? = nil
    var addedServiceDates: [String]? = nil
    var removedServiceDates: [String]? = nil
    var serviceExceptionsTruncated: Bool? = nil
    let stopTimes: [TripStopTime]?
    let stopTimesTruncated: Bool?
    let shape: [RouteShapePoint]?
    let shapeTruncated: Bool?
    var routeExternalId: String? = nil

    func replacingStopTimes(_ stopTimes: [TripStopTime], truncated: Bool) -> TripDetailResponse {
        TripDetailResponse(
            id: id,
            externalId: externalId,
            routeId: routeId,
            routeShortName: routeShortName,
            routeLongName: routeLongName,
            headsign: headsign,
            tripShortName: tripShortName,
            directionId: directionId,
            serviceId: serviceId,
            shapeId: shapeId,
            providerId: providerId,
            feedId: feedId,
            snapshotId: snapshotId,
            timeZone: timeZone,
            serviceDate: serviceDate,
            operatesOnServiceDate: operatesOnServiceDate,
            routeType: routeType,
            mode: mode,
            freshness: freshness,
            provenance: provenance,
            sourceTimestamp: sourceTimestamp,
            receivedAt: receivedAt,
            realtimeApplied: realtimeApplied,
            realtimeStaleRejected: realtimeStaleRejected,
            color: color,
            textColor: textColor,
            agencyId: agencyId,
            agencyName: agencyName,
            agencyUrl: agencyUrl,
            agencyLang: agencyLang,
            blockId: blockId,
            wheelchairAccessible: wheelchairAccessible,
            bikesAllowed: bikesAllowed,
            serviceException: serviceException,
            serviceDays: serviceDays,
            serviceStartDate: serviceStartDate,
            serviceEndDate: serviceEndDate,
            addedServiceDates: addedServiceDates,
            removedServiceDates: removedServiceDates,
            serviceExceptionsTruncated: serviceExceptionsTruncated,
            stopTimes: stopTimes,
            stopTimesTruncated: truncated,
            shape: shape,
            shapeTruncated: shapeTruncated,
            routeExternalId: routeExternalId
        )
    }

    func replacingShape(_ shape: [RouteShapePoint], truncated: Bool) -> TripDetailResponse {
        TripDetailResponse(
            id: id,
            externalId: externalId,
            routeId: routeId,
            routeShortName: routeShortName,
            routeLongName: routeLongName,
            headsign: headsign,
            tripShortName: tripShortName,
            directionId: directionId,
            serviceId: serviceId,
            shapeId: shapeId,
            providerId: providerId,
            feedId: feedId,
            snapshotId: snapshotId,
            timeZone: timeZone,
            serviceDate: serviceDate,
            operatesOnServiceDate: operatesOnServiceDate,
            routeType: routeType,
            mode: mode,
            freshness: freshness,
            provenance: provenance,
            sourceTimestamp: sourceTimestamp,
            receivedAt: receivedAt,
            realtimeApplied: realtimeApplied,
            realtimeStaleRejected: realtimeStaleRejected,
            color: color,
            textColor: textColor,
            agencyId: agencyId,
            agencyName: agencyName,
            agencyUrl: agencyUrl,
            agencyLang: agencyLang,
            blockId: blockId,
            wheelchairAccessible: wheelchairAccessible,
            bikesAllowed: bikesAllowed,
            serviceException: serviceException,
            serviceDays: serviceDays,
            serviceStartDate: serviceStartDate,
            serviceEndDate: serviceEndDate,
            addedServiceDates: addedServiceDates,
            removedServiceDates: removedServiceDates,
            serviceExceptionsTruncated: serviceExceptionsTruncated,
            stopTimes: stopTimes,
            stopTimesTruncated: stopTimesTruncated,
            shape: shape,
            shapeTruncated: truncated,
            routeExternalId: routeExternalId
        )
    }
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
    let delaySeconds: Int?
    let freshness: String?
    let provenance: String?
    let estimatedArrivalAt: String?
    let estimatedDepartureAt: String?
    var platformCode: String? = nil
    var stopCode: String? = nil
    var timeZone: String? = nil
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var stopHeadsign: String? = nil
    var pickupType: Int? = nil
    var dropOffType: Int? = nil
    var timepoint: Int? = nil
    var translatedStopName: String? = nil
}

struct RouteStopCall: Decodable, Identifiable, Sendable {
    let id: String
    let externalId: String
    let name: String
    let lat: Double?
    let lon: Double?
    let stopSequence: Int
    var platformCode: String? = nil
    var stopCode: String? = nil
    var arrivalTime: String? = nil
    var arrivalTimeSeconds: Int? = nil
    var departureTime: String? = nil
    var departureTimeSeconds: Int? = nil
    var plannedArrivalAt: String? = nil
    var plannedDepartureAt: String? = nil
    var timeZone: String? = nil
    var delaySeconds: Int? = nil
    var freshness: String? = nil
    var provenance: String? = nil
    var estimatedArrivalAt: String? = nil
    var estimatedDepartureAt: String? = nil
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var stopHeadsign: String? = nil
    var pickupType: Int? = nil
    var dropOffType: Int? = nil
    var timepoint: Int? = nil
    var translatedStopName: String? = nil
}

struct RouteShapePoint: Decodable, Sendable {
    let lat: Double
    let lon: Double
    let sequence: Int
    var shapeDistTraveled: Double? = nil
}

func publishedShapeDistanceText(_ value: Double?) -> String? {
    guard let value, value.isFinite, value >= 0 else { return nil }
    if value == value.rounded(.towardZero), value <= Double(Int64.max) {
        return String(Int64(value))
    }
    return String(value)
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
    let estimatedEndTime: String?
    let estimatedDurationSeconds: Int64?
    let estimatedMissesArriveBy: Bool?

    var id: String { "\(durationSeconds)-\(startTime ?? "")-\(legs.map(\.mode).joined(separator: "-"))" }
}

struct JourneyGeometryPoint: Decodable, Sendable {
    let lat: Double
    let lon: Double
}

struct JourneyIntermediateStop: Decodable, Sendable {
    let id: String
    let name: String
    let stopSequence: Int
    var arrivalTime: String? = nil
    var departureTime: String? = nil
    var translatedStopName: String? = nil
    var platformCode: String? = nil
    var stopHeadsign: String? = nil
    var delaySeconds: Int? = nil
    var freshness: String? = nil
    var estimatedArrivalAt: String? = nil
    var estimatedDepartureAt: String? = nil
    var stopCode: String? = nil
    var pickupType: Int? = nil
    var dropOffType: Int? = nil
    var timepoint: Int? = nil
    var plannedArrivalAt: String? = nil
    var plannedDepartureAt: String? = nil
    var lat: Double? = nil
    var lon: Double? = nil
    var provenance: String? = nil
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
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
    let tripId: String?
    let canonicalTripId: String?
    let fromStopId: String?
    let toStopId: String?
    let geometry: [JourneyGeometryPoint]?
    let geometryTruncated: Bool?
    let serviceDate: String?
    let freshness: String?
    let delaySeconds: Int?
    let estimatedStartTime: String?
    let estimatedEndTime: String?
    let operatesOnServiceDate: Bool?
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var fromPlatformCode: String? = nil
    var toPlatformCode: String? = nil
    var fromStopCode: String? = nil
    var toStopCode: String? = nil
    var fromStopHeadsign: String? = nil
    var toStopHeadsign: String? = nil
    var fromArrivalTime: String? = nil
    var fromDepartureTime: String? = nil
    var toArrivalTime: String? = nil
    var toDepartureTime: String? = nil
    var fromPlannedArrivalAt: String? = nil
    var fromPlannedDepartureAt: String? = nil
    var toPlannedArrivalAt: String? = nil
    var toPlannedDepartureAt: String? = nil
    var fromTranslatedStopName: String? = nil
    var toTranslatedStopName: String? = nil
    var intermediateStops: [JourneyIntermediateStop]? = nil
    var intermediateStopsTruncated: Bool? = nil
    var headsign: String? = nil
    var routeLongName: String? = nil
    var provenance: String? = nil
    var timeZone: String? = nil
    var color: String? = nil
    var textColor: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var tripShortName: String? = nil
    var directionId: Int? = nil
    var fromPickupType: Int? = nil
    var fromDropOffType: Int? = nil
    var toPickupType: Int? = nil
    var toDropOffType: Int? = nil
    var blockId: String? = nil
    var fromTimepoint: Int? = nil
    var toTimepoint: Int? = nil
    var wheelchairAccessible: Int? = nil
    var bikesAllowed: Int? = nil
    var serviceException: Int? = nil
    var serviceDays: [String]? = nil
    var serviceStartDate: String? = nil
    var serviceEndDate: String? = nil
    var addedServiceDates: [String]? = nil
    var removedServiceDates: [String]? = nil
    var serviceExceptionsTruncated: Bool? = nil
    var fromLat: Double? = nil
    var fromLon: Double? = nil
    var toLat: Double? = nil
    var toLon: Double? = nil
    var fromCanonicalStopId: String? = nil
    var toCanonicalStopId: String? = nil
    var canonicalRouteId: String? = nil
    var routeExternalId: String? = nil
    var providerId: String? = nil
    var feedId: String? = nil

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
    let routeShortName: String?
    var routeLongName: String? = nil
    let mode: String?
    let headsign: String?
    let timeZone: String?
    let provenance: String?
    var color: String? = nil
    var textColor: String? = nil
    var tripShortName: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil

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
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var provenance: String? = nil
    var informedRoutes: [AlertInformedRoute]? = nil
    var informedStops: [AlertInformedStop]? = nil

    var id: String { entityId }

    var routeDisplayLabels: [String] {
        let routes = informedRoutes ?? []
        if !routes.isEmpty {
            return routes.map { route in
                let name = route.shortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                return name.isEmpty ? route.id : name
            }
        }
        return routeIds ?? []
    }

    var stopDisplayLabels: [String] {
        let stops = informedStops ?? []
        if !stops.isEmpty {
            return stops.map { stop in
                let name = stop.name?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                let label = name.isEmpty ? stop.id : name
                let code = stop.stopCode?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                let labelled = code.isEmpty ? label : "\(label) (\(code))"
                let translated = stop.translatedStopName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                if translated.isEmpty || translated == label { return labelled }
                return "\(labelled) · \(translated)"
            }
        }
        return stopIds ?? []
    }
}

struct AlertInformedRoute: Decodable, Sendable {
    let id: String
    let shortName: String?
    var longName: String? = nil
    let mode: String?
    let color: String?
    let textColor: String?
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil
    var externalId: String? = nil
}

struct AlertInformedStop: Decodable, Sendable {
    let id: String
    let name: String?
    var stopCode: String? = nil
    var translatedStopName: String? = nil
    var externalId: String? = nil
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
    let routeShortName: String?
    var routeLongName: String? = nil
    let mode: String?
    let headsign: String?
    let timeZone: String?
    let provenance: String?
    var color: String? = nil
    var textColor: String? = nil
    var tripShortName: String? = nil
    var agencyName: String? = nil
    var agencyUrl: String? = nil
    var agencyLang: String? = nil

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
            sourceTimestamp: sourceTimestamp,
            routeShortName: routeShortName,
            routeLongName: routeLongName,
            mode: mode,
            headsign: headsign,
            timeZone: timeZone,
            provenance: provenance,
            color: color,
            textColor: textColor,
            tripShortName: tripShortName,
            agencyName: agencyName,
            agencyUrl: agencyUrl,
            agencyLang: agencyLang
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
    var sourceTimestamp: String? = nil
    var receivedAt: String? = nil
    var provenance: String? = nil
    var informedRoutes: [AlertInformedRoute]? = nil
    var informedStops: [AlertInformedStop]? = nil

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
            freshness: freshness,
            sourceTimestamp: sourceTimestamp,
            receivedAt: receivedAt,
            provenance: provenance,
            informedRoutes: informedRoutes,
            informedStops: informedStops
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

/// Visible timestamp for a cached trip. A missing fetch time is never invented.
func cachedTripTimestampLabel(fetchedAtEpochMs: Int64, timeZone: String?) -> String {
    cachedScheduleTimestampLabel(
        fetchedAtEpochMs: fetchedAtEpochMs,
        timeZone: timeZone,
        fetchedKey: "trip_cache_fetched_at"
    )
}

func isAgencyServiceDate(_ raw: String) -> Bool {
    let parts = raw.split(separator: "-", omittingEmptySubsequences: false) // pragma: allowlist secret
    guard parts.count == 3,
          parts[0].count == 4, parts[1].count == 2, parts[2].count == 2,
          let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2]) else {
        return false // pragma: allowlist secret
    }
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? .gmt
    var components = DateComponents()
    components.year = year
    components.month = month
    components.day = day
    guard let date = calendar.date(from: components) else {
        return false // pragma: allowlist secret
    }
    let checked = calendar.dateComponents([.year, .month, .day], from: date)
    return checked.year == year && checked.month == month && checked.day == day
}

func publishedPlannerTimeZone(_ raw: String?) -> String? {
    let zone = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    return zone.isEmpty ? nil : zone
}

func itineraryClockTimeZone(_ itinerary: JourneyItinerary) -> String? {
    let published = Array(Set(itinerary.legs.compactMap { publishedPlannerTimeZone($0.timeZone) }))
    return published.count == 1 ? published[0] : nil
}

func plannerDisplayTimeZone(_ raw: String?) -> String {
    if let published = publishedPlannerTimeZone(raw), TimeZone(identifier: published) != nil {
        return published
    }
    return "Europe/Dublin"
}

func searchCacheTimeZone(_ response: SearchResponse) -> String? {
    searchCacheTimeZone(response.stops.map(\.timeZone) + response.routes.map(\.timeZone))
}

func searchCacheTimeZone(_ stops: [SearchStopHit]) -> String? {
    searchCacheTimeZone(stops.map(\.timeZone))
}

private func searchCacheTimeZone(_ zones: [String?]) -> String? {
    let published = Array(Set(zones.compactMap { zone -> String? in
        let trimmed = zone?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return trimmed.isEmpty ? nil : trimmed
    }))
    return published.count == 1 ? published[0] : nil
}

/// Visible timestamp for a cached search. A missing fetch time is never invented.
func cachedSearchTimestampLabel(fetchedAtEpochMs: Int64, timeZone: String?) -> String {
    cachedScheduleTimestampLabel(
        fetchedAtEpochMs: fetchedAtEpochMs,
        timeZone: timeZone,
        fetchedKey: "search_cache_fetched_at"
    )
}

/// Visible timestamp for a cached stop. A missing fetch time is never invented.
func cachedStopTimestampLabel(fetchedAtEpochMs: Int64, timeZone: String?) -> String {
    cachedScheduleTimestampLabel(
        fetchedAtEpochMs: fetchedAtEpochMs,
        timeZone: timeZone,
        fetchedKey: "stop_cache_fetched_at"
    )
}

/// Visible timestamp for a cached route pattern. A missing fetch time is never invented.
func cachedRouteTimestampLabel(fetchedAtEpochMs: Int64, timeZone: String?) -> String {
    cachedScheduleTimestampLabel(
        fetchedAtEpochMs: fetchedAtEpochMs,
        timeZone: timeZone,
        fetchedKey: "route_cache_fetched_at"
    )
}

/// Visible timestamp for cached departure boards. A missing fetch time is never invented.
func cachedDeparturesTimestampLabel(fetchedAtEpochMs: Int64, timeZone: String?) -> String {
    cachedScheduleTimestampLabel(
        fetchedAtEpochMs: fetchedAtEpochMs,
        timeZone: timeZone,
        fetchedKey: "cache_fetched_at"
    )
}

private func cachedScheduleTimestampLabel(
    fetchedAtEpochMs: Int64,
    timeZone: String?,
    fetchedKey: String
) -> String {
    guard fetchedAtEpochMs > 0 else {
        return L10n.t("cache_timestamp_unavailable")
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
    return L10n.format(fetchedKey, formatter.string(from: date), zoneLabel)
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
        displayLabel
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
