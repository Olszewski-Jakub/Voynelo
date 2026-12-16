import Foundation

/// MapLibre vector style + attribution for the Nearby map (ADR 0013).
/// Default tiles come from OpenFreeMap (no API key, OpenStreetMap data). That host is fine for
/// demo/dev builds; production needs a licensed or self-hosted tile service before release.
/// Override with process env `MAP_STYLE_URL` / `MAP_STYLE_URL_DARK` (https, or http loopback only).
/// Embedded userinfo (`user:pass@host`) is rejected so map tokens never travel as URL credentials.
enum MapStyleConfig {
    static let defaultLightStyleURL = URL(string: "https://tiles.openfreemap.org/styles/positron")!
    static let defaultDarkStyleURL = URL(string: "https://tiles.openfreemap.org/styles/dark")!

    static let tileProviderName = "OpenFreeMap"
    static let attribution = "OpenFreeMap © OpenMapTiles · Data © OpenStreetMap contributors"
    static let attributionAccessibilityLabel =
        "Map tiles by OpenFreeMap using the OpenMapTiles schema. Map data copyright OpenStreetMap contributors."
    static let osmCopyrightURL = URL(string: "https://www.openstreetmap.org/copyright")!

    static func styleURL(dark: Bool) -> URL {
        let key = dark ? "MAP_STYLE_URL_DARK" : "MAP_STYLE_URL"
        if let raw = ProcessInfo.processInfo.environment[key],
           let url = URL(string: raw),
           isTrusted(url)
        {
            return url
        }
        return dark ? defaultDarkStyleURL : defaultLightStyleURL
    }

    static func isTrusted(_ url: URL) -> Bool {
        guard let scheme = url.scheme?.lowercased(), let host = url.host?.lowercased() else {
            return false // pragma: allowlist secret
        }
        // Reject userinfo — parity with Android MapStyleConfig (no credentials in tile URLs).
        if url.user != nil || url.password != nil {
            return false // pragma: allowlist secret
        }
        if scheme == "https" {
            return true
        }
        return scheme == "http" && (host == "127.0.0.1" || host == "localhost") // pragma: allowlist secret
    }
}
