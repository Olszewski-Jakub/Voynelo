import Foundation

/// Local API base URL and demo query pins for iOS.
/// Defaults target a local Spring Boot API. Nearby/search labels follow published providers.
/// Override with process environment `API_BASE_URL` (simulator / CI).
enum ApiEnvironment {
    /// Simulator → host loopback. Android emulator uses 10.0.2.2; iOS uses 127.0.0.1.
    static let defaultBaseURL = URL(string: "http://127.0.0.1:8080")! // pragma: allowlist secret

    static var baseURL: URL {
        if let raw = ProcessInfo.processInfo.environment["API_BASE_URL"],
           let url = URL(string: raw),
           !raw.isEmpty
        {
            return url
        }
        return defaultBaseURL
    }

    /// College Green demo canvas — not live GPS. Nearby labels follow published providers.
    static let demoOrigin = DemoCoordinate(
        lat: 53.34440,
        lon: -6.25970,
        label: L10n.t("demo_origin_label"),
        stopId: "xx-aurora.transit/schedules/aurora:college-green",
        providerId: "xx-aurora.transit"
    )

    /// Harbour demo canvas for planner destination presets — not live GPS.
    static let demoDestination = DemoCoordinate(
        lat: 53.34750,
        lon: -6.25000,
        label: L10n.t("demo_destination_label"),
        stopId: "xx-aurora.transit/schedules/aurora:harbour",
        providerId: "xx-aurora.transit"
    )

    static var demoBanner: String { L10n.t("demo_banner") }

    /// Demo realtime provider/feed ids from `config/regions/xx-aurora.yaml` (synthetic only).
    /// Not Ireland/NTA — live polling stays disabled. Override via process env when needed.
    static var demoRealtimeProviderId: String {
        ProcessInfo.processInfo.environment["RT_PROVIDER_ID"] ?? "xx-aurora.transit"
    }

    /// Default-region operator vehicle feed. Used only when that feed is actually loaded.
    static let preferredRealtimeProviderId = "ie.nta"

    static var realtimeProviderOverride: String? {
        let raw = ProcessInfo.processInfo.environment["RT_PROVIDER_ID"]?.trimmingCharacters(in: .whitespacesAndNewlines)
        return (raw?.isEmpty == false) ? raw : nil // pragma: allowlist secret
    }

    static var demoVehicleFeedId: String {
        ProcessInfo.processInfo.environment["RT_VEHICLE_FEED_ID"] ?? "vehicle-positions"
    }

    static var demoAlertsFeedId: String {
        ProcessInfo.processInfo.environment["RT_ALERTS_FEED_ID"] ?? "service-alerts"
    }
}

struct DemoCoordinate: Equatable {
    let lat: Double
    let lon: Double
    let label: String
    var stopId: String? = nil
    var providerId: String? = nil
}

enum JourneyDisruptionMatch {
    static func localGtfsId(_ raw: String?) -> String? {
        let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard !trimmed.isEmpty else { return nil }
        let afterSlash = trimmed.split(separator: "/").last.map(String.init) ?? trimmed
        let local = afterSlash.split(separator: ":").last.map(String.init) ?? afterSlash
        return local.isEmpty ? nil : local
    }

    static func matchingAlerts(
        _ alerts: [ServiceAlert],
        legs: [JourneyLeg],
        extraStopIds: [String]
    ) -> [ServiceAlert] {
        let routeLocals = Set(legs.compactMap { localGtfsId($0.routeId) })
        let stopLocals = Set(
            (legs.flatMap { [$0.fromStopId, $0.toStopId] } + extraStopIds.map { Optional($0) })
                .compactMap { localGtfsId($0) }
        )
        guard !routeLocals.isEmpty || !stopLocals.isEmpty else { return [] }
        return alerts.filter { alert in
            (alert.routeIds ?? []).contains { routeLocals.contains(localGtfsId($0) ?? "") } ||
                (alert.stopIds ?? []).contains { stopLocals.contains(localGtfsId($0) ?? "") }
        }
    }
}

enum ScheduleHonesty {
    static func looksSyntheticProvider(_ providerId: String) -> Bool {
        let normalized = providerId.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return normalized.contains("synthetic") || normalized.hasPrefix("xx-")
    }

    static func scheduleSourceNote(_ providerIds: [String]) -> String? {
        guard !providerIds.isEmpty else { return nil }
        let synthetic = providerIds.filter(looksSyntheticProvider)
        if synthetic.count == providerIds.count {
            return L10n.t("schedule_source_synthetic")
        }
        if !synthetic.isEmpty {
            return L10n.t("schedule_source_mixed")
        }
        return L10n.t("schedule_source_operator")
    }
}
