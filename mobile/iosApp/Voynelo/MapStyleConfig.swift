import Foundation

/// Apple Maps attribution for the Nearby map (ADR 0015; supersedes ADR 0013 tile-host approach).
/// MapKit provides the basemap; stop markers come only from API-published coordinates.
enum MapStyleConfig {
    static let tileProviderName = "Apple Maps"
    static let attribution = "Maps © Apple · Transit data as shown in Coverage / Settings"
    static let attributionAccessibilityLabel =
        "Basemap provided by Apple Maps. Transit stop positions and schedules come from the Voynelo API and listed providers." // pragma: allowlist secret
    static let appleMapsURL = URL(string: "https://www.apple.com/maps/")!
}
