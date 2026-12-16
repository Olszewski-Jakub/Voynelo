import Foundation

/// Demo / synthetic API base URL configuration for Phase 5 iOS.
/// Defaults target a local Spring Boot API serving the labelled Aurora fixture. // pragma: allowlist secret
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

    /// Synthetic Aurora College Green — demo canvas only, not live GPS.
    static let demoOrigin = DemoCoordinate(
        lat: 53.34440,
        lon: -6.25970,
        label: "Aurora College Green (synthetic demo)"
    )

    /// Synthetic Aurora Harbour — planner destination preset.
    static let demoDestination = DemoCoordinate(
        lat: 53.34750,
        lon: -6.25000,
        label: "Aurora Harbour Terminal (synthetic demo)"
    )

    static let demoBanner =
        "Synthetic / demo API. Schedule times from fixtures only — no invented live ETAs or GPS." // pragma: allowlist secret

    /// Demo realtime provider/feed ids from `config/regions/xx-aurora.yaml` (synthetic only).
    /// Not Ireland/NTA — live polling stays disabled. Override via process env when needed.
    static var demoRealtimeProviderId: String {
        ProcessInfo.processInfo.environment["RT_PROVIDER_ID"] ?? "xx-aurora.transit"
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
}
