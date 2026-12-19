import Foundation
import SwiftUI

enum L10n {
    static func t(_ key: String) -> String {
        NSLocalizedString(key, comment: "")
    }

    static func format(_ key: String, _ args: CVarArg...) -> String {
        String(format: t(key), arguments: args)
    }
}

func localizedKnownCopy(_ raw: String) -> String {
    let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
    if trimmed == L10n.t("vehicles_zoom_in") || trimmed.contains("5 degrees") {
        return L10n.t("vehicles_zoom_in")
    }
    if trimmed.contains("markers withheld") {
        return L10n.t("vehicles_stale_withheld")
    }
    if trimmed.contains("visible map area") {
        return L10n.t("vehicles_none_viewport")
    }
    if trimmed.hasPrefix("No fresh vehicle GPS within"),
       let radius = trimmed.split(separator: " ").compactMap({ Int($0) }).first {
        return L10n.format("vehicles_none_radius", radius)
    }
    if trimmed.hasPrefix("No GTFS-RT vehicle feed is loaded for ") {
        let operatorId = String(trimmed.dropFirst("No GTFS-RT vehicle feed is loaded for ".count).prefix { $0 != "." })
        return L10n.format("vehicles_operator_withheld", operatorId)
    }
    if trimmed == "Aurora vehicles (synthetic)" { return L10n.t("vehicles_synthetic_label") }
    if trimmed == "Aurora alerts (synthetic)" { return L10n.t("alerts_synthetic_label") }
    if trimmed == "NTA vehicle positions" { return L10n.t("vehicles_nta_label") }
    if trimmed == "Viewport vehicles" { return L10n.t("vehicles_viewport_label") }
    if trimmed.hasSuffix(" vehicle positions") {
        return L10n.format("vehicles_provider_positions", String(trimmed.dropLast(" vehicle positions".count)))
    }
    if trimmed.hasPrefix("SYNTHETIC / DEMO GTFS-RT vehicle-positions") { return L10n.t("vehicles_synthetic_note") }
    if trimmed.hasPrefix("SYNTHETIC / DEMO GTFS-RT service-alerts") { return L10n.t("alerts_synthetic_note") }
    if trimmed.hasPrefix("Positions from the loaded ie.nta") { return L10n.t("vehicles_nta_note") }
    if trimmed.hasPrefix("Positions from the loaded ") {
        let provider = String(trimmed.dropFirst("Positions from the loaded ".count).prefix { $0 != " " })
        return L10n.format("vehicles_operator_note", provider)
    }
    if trimmed.hasPrefix("No GTFS-RT vehicle-positions feed loaded") { return L10n.t("vehicles_unloaded_viewport") }
    if trimmed == "Labelled synthetic demo pack. Not a live operator feed." { return L10n.t("schedule_source_synthetic") }
    if trimmed.hasPrefix("Mixed published sources.") { return L10n.t("schedule_source_mixed") }
    if trimmed.hasPrefix("Published operator schedule.") { return L10n.t("schedule_source_operator") }
    if trimmed == "College Green (demo origin)" { return L10n.t("demo_origin_label") }
    if trimmed == "Harbour Terminal (demo pin)" { return L10n.t("demo_destination_label") }
    if trimmed == "Fixed demo pin — not live GPS." { return L10n.t("nearby_demo_pin_note") }
    if trimmed.hasPrefix("Fixed demo pin — not live GPS.") {
        let rest = trimmed.dropFirst("Fixed demo pin — not live GPS.".count).trimmingCharacters(in: .whitespacesAndNewlines)
        return rest.isEmpty ? L10n.t("nearby_demo_pin_note") : "\(L10n.t("nearby_demo_pin_note")) \(localizedKnownCopy(String(rest)))"
    }
    if trimmed.hasPrefix("No GTFS-RT service-alerts feed loaded") { return L10n.t("alerts_unloaded_unavailable") }
    if trimmed.hasPrefix("Alerts from the loaded ") {
        let provider = String(trimmed.dropFirst("Alerts from the loaded ".count).prefix { $0 != " " })
        return L10n.format("alerts_loaded_note", provider)
    }
    if trimmed == "No location fix available yet." { return L10n.t("location_no_fix") }
    if trimmed == "Device location (one-shot)" { return L10n.t("location_device_oneshot") }
    if trimmed == "One-shot device fix for this plan only. Not stored as travel history." {
        return L10n.t("plan_oneshot_note")
    }
    if trimmed.hasPrefix("One-shot device fix"),
       let match = trimmed.range(of: #"Accuracy about (\d+) m"#, options: .regularExpression),
       let accuracy = Int(trimmed[match].filter(\.isNumber)) {
        return L10n.format("location_oneshot_accuracy", accuracy)
    }
    if trimmed == "Published stop coordinates." { return L10n.t("published_stop_coords") }
    if trimmed.hasPrefix("Stop coordinates from the published schedule. ") {
        let rest = String(trimmed.dropFirst("Stop coordinates from the published schedule. ".count))
        return L10n.format("plan_stop_coords", localizedKnownCopy(rest))
    }
    if trimmed == "Enter a Europe/Dublin time as HH:mm." { return L10n.t("plan_clock_invalid") }
    if trimmed == "Enter a date as YYYY-MM-DD." { return L10n.t("plan_date_invalid") }
    if trimmed.hasPrefix("No service-alerts feed is loaded for ") {
        let provider = String(trimmed.dropFirst("No service-alerts feed is loaded for ".count).prefix { $0 != "." })
        return L10n.format("plan_alerts_unloaded_provider", provider)
    }
    if trimmed.hasPrefix("Alerts requested for ") {
        let provider = String(trimmed.dropFirst("Alerts requested for ".count).prefix { $0 != "." })
        return L10n.format("plan_alerts_requested", provider)
    }
    if trimmed == "Search failed" { return L10n.t("search_failed") }
    if trimmed == "Could not load disruptions" { return L10n.t("disruptions_load_failed") }
    if trimmed == "Unknown failure" { return L10n.t("unknown_failure") }
    if trimmed.hasPrefix("Your location (device, ±"),
       let accuracy = trimmed.split(separator: "±").last.flatMap({ Int($0.prefix { $0.isNumber }) }) {
        return L10n.format("location_device_accuracy", accuracy)
    }
    if trimmed == "Unknown location authorisation state." { return L10n.t("location_unknown_auth") }
    if trimmed == "The device returned no valid location fix." { return L10n.t("location_invalid_fix") }
    if trimmed == "Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed." {
        return L10n.t("vehicles_local_protobuf_note")
    }
    if trimmed == "Alerts come from trusted local GTFS-RT protobuf only; live coverage is not claimed." {
        return L10n.t("alerts_local_protobuf_note")
    }
    if trimmed == "bbox uses lat/lon order: minLat,minLon,maxLat,maxLon." {
        return L10n.t("vehicles_bbox_order")
    }
    if trimmed == "Feed marked STALE against proposedMaxAgeSeconds; alerts withheld." {
        return L10n.t("alerts_feed_stale_withheld")
    }
    if trimmed.hasSuffix(" vehicle entit(y/ies) omitted because GPS position was absent."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("vehicles_omitted_no_gps", count)
    }
    if trimmed.hasSuffix(" vehicle feed(s) marked STALE; those markers were withheld."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("vehicles_stale_feeds_withheld", count)
    }
    if trimmed.hasSuffix(" vehicle(s) omitted because start_date does not match the service date."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("vehicles_omitted_start_date", count)
    }
    if trimmed.hasSuffix(" vehicle(s) omitted because the trip does not operate on the service date."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("vehicles_omitted_not_operating", count)
    }
    if trimmed.hasSuffix(" GPS vehicle(s) omitted because they were outside the bbox."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("vehicles_omitted_outside_bbox", count)
    }
    if trimmed.hasPrefix("Vehicle list truncated at "), trimmed.hasSuffix(" markers."),
       let count = Int(trimmed.dropFirst("Vehicle list truncated at ".count).dropLast(" markers.".count)) {
        return L10n.format("vehicles_list_truncated", count)
    }
    if trimmed.hasSuffix(" alert(s) omitted because the active period does not include the current time."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("alerts_omitted_outside_window", count)
    }
    if trimmed.hasSuffix(" alerts feed(s) marked STALE; those alerts were withheld."),
       let count = Int(trimmed.prefix { $0.isNumber }) {
        return L10n.format("alerts_stale_feeds_withheld", count)
    }
    if trimmed.hasPrefix("Alert list truncated at "), trimmed.hasSuffix("."),
       let count = Int(trimmed.dropFirst("Alert list truncated at ".count).dropLast()) {
        return L10n.format("alerts_list_truncated", count)
    }
    if trimmed == "Attribution and licenceStatus are declarative config metadata, not verification proof." {
        return L10n.t("coverage_note_licence_metadata")
    }
    if trimmed == "Live provider feeds remain unverified until an explicit opt-in live validation run succeeds." {
        return L10n.t("coverage_note_live_unverified")
    }
    if trimmed == "Synthetic regions are demo-only and must not be treated as production coverage." {
        return L10n.t("coverage_note_synthetic_demo")
    }
    if trimmed == "Nearby, search and routes use published GTFS schedule snapshots." {
        return L10n.t("capabilities_note_schedule")
    }
    if trimmed == "Departures and trip detail merge schedule with trusted local GTFS-RT trip updates when fresh; STALE falls back to schedule."
        || trimmed == "Departures merge schedule with trusted local GTFS-RT trip updates when fresh; STALE falls back to schedule." {
        return L10n.t("capabilities_note_departures")
    }
    if trimmed == "Journey planning is available via OTP when the routing engine is enabled; otherwise UNAVAILABLE." {
        return L10n.t("capabilities_note_planning")
    }
    if trimmed == "Vehicle positions and service alerts use local GTFS-RT only; missing GPS omits markers (never invent GPS or ETAs)." {
        return L10n.t("capabilities_note_vehicles")
    }
    if trimmed == "Live provider polling is disabled; live feeds remain unverified." {
        return L10n.t("capabilities_note_polling_off")
    }
    if trimmed == "Licence/attribution strings are config metadata; synthetic packs are demo-only." {
        return L10n.t("capabilities_note_licence_metadata")
    }
    if trimmed == "Favourites are local-only on mobile clients; no server-side account store." {
        return L10n.t("capabilities_note_favourites_local")
    }
    if trimmed == "Live NTA polling is disabled; synthetic local packs only." {
        return L10n.t("rt_polling_disabled_synthetic")
    }
    if trimmed == "Missing GPS means no vehicle marker." {
        return L10n.t("vehicles_missing_gps_no_marker")
    }
    if trimmed == "Disruptions are unavailable, not all-clear." {
        return L10n.t("alerts_unavailable_not_all_clear")
    }
    if trimmed == "No regions returned from coverage. Attribution is unavailable." {
        return L10n.t("settings_no_regions")
    }
    if trimmed == "Could not load favourites" { return L10n.t("could_not_load_favourites") }
    if trimmed == "Could not remove stop" { return L10n.t("favourites_remove_stop_failed") }
    if trimmed == "Could not remove route" { return L10n.t("favourites_remove_route_failed") }
    if trimmed == "Could not reorder stops" { return L10n.t("favourites_reorder_stops_failed") }
    if trimmed == "Could not remove destination" { return L10n.t("favourites_remove_destination_failed") }
    if trimmed == "Could not reorder destinations" { return L10n.t("favourites_reorder_destinations_failed") }
    if trimmed == "Could not reorder routes" { return L10n.t("favourites_reorder_routes_failed") }
    if trimmed == "Favourites and recent history stay on this device. No account is required, and precise travel history is not uploaded by default." {
        return L10n.t("settings_privacy_device")
    }
    if trimmed.hasPrefix("Capabilities for "), trimmed.contains(" unavailable ("), trimmed.hasSuffix(").") {
        let region = String(trimmed.dropFirst("Capabilities for ".count).prefix { $0 != " " })
        if let start = trimmed.range(of: " unavailable ("),
           let end = trimmed.lastIndex(of: ")") {
            let detail = String(trimmed[start.upperBound..<end])
            if !region.isEmpty && !detail.isEmpty {
                return L10n.format("settings_capabilities_unavailable", region, detail)
            }
        }
    }
    if trimmed.hasPrefix("Invalid stop id: ") {
        return L10n.format("invalid_stop_id", String(trimmed.dropFirst("Invalid stop id: ".count)))
    }
    if trimmed.hasPrefix("Invalid trip id: ") {
        return L10n.format("invalid_trip_id", String(trimmed.dropFirst("Invalid trip id: ".count)))
    }
    if trimmed.hasPrefix("Invalid route id: ") {
        return L10n.format("invalid_route_id", String(trimmed.dropFirst("Invalid route id: ".count)))
    }
    if trimmed.hasPrefix("Invalid canonical id: ") {
        return L10n.format("invalid_canonical_id", String(trimmed.dropFirst("Invalid canonical id: ".count)))
    }
    if trimmed == "Network failure" { return L10n.t("error_detail_network_failure") }
    if trimmed == "Unknown error" { return L10n.t("error_detail_unknown") }
    if trimmed == "Not found" || trimmed == "Not Found" { return L10n.t("error_detail_not_found") }
    if trimmed == "Resource not found" { return L10n.t("error_detail_resource_not_found") }
    if trimmed == "Invalid request" || trimmed == "Bad Request" { return L10n.t("error_detail_invalid_request") }
    if trimmed == "Unexpected server error" || trimmed == "Internal Server Error" {
        return L10n.t("error_detail_unexpected_server")
    }
    if trimmed == "Invalid server response" { return L10n.t("error_invalid_response") }
    if trimmed == "The server returned an error." { return L10n.t("error_detail_server") }
    if trimmed == "The response could not be read." { return L10n.t("error_detail_parse") }
    if trimmed.hasPrefix("Bad "), trimmed.hasSuffix(" payload") { return L10n.t("error_detail_parse") }
    if trimmed.hasPrefix("{") {
        let extracted = extractPublishedErrorMessage(trimmed)
        if extracted != trimmed {
            return localizedKnownCopy(extracted)
        }
        return L10n.t("error_detail_server")
    }
    return raw
}

func extractPublishedErrorMessage(_ raw: String) -> String {
    let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
    guard trimmed.hasPrefix("{"),
          let data = trimmed.data(using: .utf8),
          let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
          let message = object["message"] as? String
    else {
        return trimmed
    }
    let cleaned = message.trimmingCharacters(in: .whitespacesAndNewlines)
    return cleaned.isEmpty ? trimmed : cleaned
}

func displayNetworkDetail(_ raw: String) -> String {
    _ = raw
    return L10n.t("error_detail_network_failure")
}

func displayHttpDetail(_ raw: String) -> String {
    let extracted = extractPublishedErrorMessage(raw)
    if !isPublishedHttpMessage(extracted) {
        return L10n.t("error_detail_server")
    }
    return localizedKnownCopy(extracted)
}

func isPublishedHttpMessage(_ message: String) -> Bool {
    let trimmed = message.trimmingCharacters(in: .whitespacesAndNewlines)
    let lower = trimmed.lowercased()
    return !trimmed.isEmpty
        && trimmed.count <= 180
        && !trimmed.hasPrefix("{")
        && !trimmed.hasPrefix("<")
        && !trimmed.contains("\n")
        && !trimmed.contains("\r")
        && !lower.contains("exception")
        && !lower.hasPrefix("no static resource")
        && !lower.contains("failed to convert")
        && !lower.hasPrefix("json parse error")
}

func localizedErrorMessage(_ raw: String) -> String {
    let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
    if trimmed.hasPrefix("HTTP "), let separator = trimmed.range(of: ": ") {
        let statusText = String(trimmed[trimmed.index(trimmed.startIndex, offsetBy: 5)..<separator.lowerBound])
        if let status = Int(statusText) {
            let detail = String(trimmed[separator.upperBound...])
            return L10n.format("error_http", status, displayHttpDetail(detail))
        }
    }
    if trimmed.hasPrefix("Could not decode response") || trimmed.hasPrefix("Could not parse response") {
        return L10n.format("error_parse", L10n.t("error_detail_parse"))
    }
    if trimmed.hasPrefix("HTTP "), let status = Int(trimmed.dropFirst(5).trimmingCharacters(in: .whitespaces)) {
        return L10n.format("error_http", status, L10n.t("error_detail_server"))
    }
    let mapped = localizedKnownCopy(trimmed)
    if mapped != trimmed {
        return mapped
    }
    if trimmed == "Schedule request failed"
        || trimmed == "Realtime request failed"
        || trimmed == "Journey plan failed"
        || trimmed == "Coverage request failed"
        || trimmed == "Network failure" {
        return L10n.format("error_offline_unreachable", L10n.t("error_detail_network_failure"))
    }
    if looksLikeRawClientDetail(trimmed) {
        return L10n.format("error_offline_unreachable", L10n.t("error_detail_network_failure"))
    }
    if isPublishedHttpMessage(trimmed) {
        return mapped
    }
    return L10n.t("error_detail_server")
}

func looksLikeRawClientDetail(_ raw: String) -> Bool {
    let lower = raw.lowercased()
    return lower.contains("failed to connect")
        || lower.contains("unable to resolve")
        || lower.contains("could not connect")
        || lower.contains("timed out")
        || lower.contains("offline")
        || lower.contains("nsurlerror")
        || lower.contains("exception")
        || lower.contains("cleartext")
}

struct LoadingView: View {
    let message: String
    var body: some View {
        VStack(spacing: 16) {
            ProgressView()
                .accessibilityHidden(true)
            Text(message)
                .font(.body)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }
}

struct EmptyStateView: View {
    let title: String
    let detail: String
    var body: some View {
        VStack(spacing: 8) {
            Text(title)
                .font(.title3.weight(.semibold))
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
            Text(detail)
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }
}

struct ErrorStateView: View {
    var title: String = L10n.t("state_error_title")
    let message: String
    let retry: () -> Void
    var body: some View {
        VStack(spacing: 12) {
            VStack(spacing: 12) {
                Text(title)
                    .font(.title3.weight(.semibold))
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                Text(localizedErrorMessage(message))
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
            }
            .accessibilityElement(children: .combine)
            Button(L10n.t("action_retry"), action: retry)
                .buttonStyle(.borderedProminent)
                .tint(VoyneloColors.accent) // pragma: allowlist secret
                .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                .accessibilityHint(L10n.t("state_retry_hint"))
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

struct OfflineStateView: View {
    let message: String
    let retry: () -> Void
    var body: some View {
        ErrorStateView(
            title: L10n.t("state_offline_title"),
            message: message.isEmpty
                ? L10n.t("state_offline_body")
                : message,
            retry: retry
        )
    }
}

struct DemoBannerView: View {
    var body: some View {
        Text(ApiEnvironment.demoBanner)
            .font(.caption)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal)
            .padding(.vertical, 6)
            .background(VoyneloColors.bannerFill) // pragma: allowlist secret
            .accessibilityLabel(ApiEnvironment.demoBanner)
    }
}

struct FreshnessBadge: View {
    let freshness: ObservationFreshness

    var body: some View {
        let colors = VoyneloColors.freshnessColors(freshness) // pragma: allowlist secret
        Text(freshness.displayLabel)
            .font(.caption2.weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(colors.fill)
            .foregroundStyle(colors.text)
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))
            .fixedSize()
            .accessibilityLabel(String(format: L10n.t("freshness_accessibility"), freshness.displayLabel))
    }
}

struct StaleBannerView: View {
    let freshness: ObservationFreshness
    var body: some View {
        if freshness.isStaleOrCancelled {
            let colors = VoyneloColors.freshnessColors(freshness) // pragma: allowlist secret
            let message = freshness == .cancelled
                ? L10n.t("banner_cancelled")
                : L10n.t("banner_stale_board")
            Text(message)
                .font(.footnote.weight(.medium))
                .foregroundStyle(colors.text)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(10)
                .background(colors.fill)
                .accessibilityLabel(L10n.format("warning_prefix", message))
        }
    }
}

/// Matches Android `OfflineBanner` for schedule CACHE / schedule-cache STALE surfaces.
struct OfflineBannerView: View {
    var message: String =
        L10n.t("state_offline_banner")

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let fill = colorScheme == .dark
            ? Color(red: 0x60 / 255, green: 0x14 / 255, blue: 0x10 / 255)
            : Color(red: 0xF9 / 255, green: 0xDE / 255, blue: 0xDC / 255)
        let text = colorScheme == .dark
            ? Color(red: 0xF9 / 255, green: 0xDE / 255, blue: 0xDC / 255)
            : Color(red: 0x8C / 255, green: 0x1D / 255, blue: 0x18 / 255)
        Text(message)
            .font(.footnote.weight(.medium))
            .foregroundStyle(text)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(10)
            .background(fill)
            .accessibilityLabel(message)
            .accessibilityAddTraits(.isStaticText)
    }
}

/// Renders SharedSdk `ScheduleDataSource` honesty banners (CACHE / STALE). NETWORK is silent.
struct ScheduleProvenanceBannerView: View {
    let source: ScheduleProvenance
    let surface: Surface

    enum Surface {
        case nearby
        case departures
        case route
        case trip
        case stop
        case search
    }

    var body: some View {
        switch source {
        case .stale:
            OfflineBannerView(message: staleMessage)
        case .cache:
            OfflineBannerView(message: cacheMessage)
        case .network:
            EmptyView()
        }
    }

    private var staleMessage: String {
        switch surface {
        case .nearby:
            return L10n.t("nearby_cache_stale")
        case .departures:
            return L10n.t("departures_cache_stale")
        case .route:
            return L10n.t("route_cache_stale")
        case .trip:
            return L10n.t("trip_cache_stale")
        case .stop:
            return L10n.t("stop_cache_stale")
        case .search:
            return L10n.t("search_cache_stale")
        }
    }

    private var cacheMessage: String {
        switch surface {
        case .nearby:
            return L10n.t("nearby_cache_shown")
        case .departures:
            return L10n.t("departures_cache_shown")
        case .route:
            return L10n.t("route_cache_shown")
        case .trip:
            return L10n.t("trip_cache_shown")
        case .stop:
            return L10n.t("stop_cache_shown")
        case .search:
            return L10n.t("search_cache_shown")
        }
    }
}

struct DistanceLabel: View {
    let meters: Double
    var body: some View {
        Text(formatted)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .accessibilityLabel(L10n.format("distance_a11y", formatted))
    }

    private var formatted: String {
        if meters < 1000 {
            return String(format: "%.0f m", meters)
        }
        return String(format: "%.1f km", meters / 1000)
    }
}

/// Route short name painted with published GTFS colours. Missing colours stay unpainted.
struct RouteBadge: View {
    let label: String
    let color: String?
    let textColor: String?

    var body: some View {
        if let background = publishedRouteColor(color) {
            Text(label)
                .font(.headline.weight(.bold))
                .foregroundStyle(publishedRouteColor(textColor) ?? contrastingText(on: background))
                .padding(.horizontal, 8)
                .padding(.vertical, 2)
                .background(background)
                .clipShape(RoundedRectangle(cornerRadius: 6, style: .continuous))
        } else {
            Text(label)
                .font(.headline.weight(.bold))
        }
    }
}

func publishedRouteColor(_ raw: String?) -> Color? {
    guard var hex = raw?.trimmingCharacters(in: .whitespacesAndNewlines), !hex.isEmpty else { return nil }
    if hex.hasPrefix("#") { hex.removeFirst() }
    guard hex.count == 6, let value = UInt32(hex, radix: 16) else { return nil }
    let r = Double((value >> 16) & 0xFF) / 255
    let g = Double((value >> 8) & 0xFF) / 255
    let b = Double(value & 0xFF) / 255
    return Color(red: r, green: g, blue: b)
}

private func contrastingText(on background: Color) -> Color {
    let resolved = background.resolve(in: EnvironmentValues())
    let luminance = 0.2126 * resolved.red + 0.7152 * resolved.green + 0.0722 * resolved.blue
    return luminance > 0.55 ? .black : .white
}

func publishedRouteFilterLabel(routeId: String, shortNames: [String?]) -> String {
    let published = Array(
        Set(
            shortNames.compactMap { raw -> String? in
                let name = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                return name.isEmpty ? nil : name
            }
        )
    )
    if published.count == 1 {
        return published[0]
    }
    let tail = routeId.split(separator: "/").last.map(String.init) ?? routeId
    let short = tail.split(separator: ":").last.map(String.init) ?? tail
    return short.isEmpty ? routeId : short
}
