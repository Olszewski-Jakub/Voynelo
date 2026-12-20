import SwiftUI

/// Settings / About / Attribution — privacy-first notes, synthetic demo honesty,
/// and licence strings from `GET /v1/coverage`. Not a seventh tab; opened from Coverage.
struct SettingsScreen: View {
    @State private var phase: AttributionPhase = .loading
    @State private var publishedSchedules: [CoverageServiceBackend.PublishedScheduleRow] = []
    @State private var capabilities: [CoverageServiceBackend.CapabilityRow] = []
    @State private var capabilityWarnings: [String] = []

    enum AttributionPhase {
        case loading
        case empty
        case offline(String)
        case error(String)
        case content([CoverageServiceBackend.AttributionRow])
    }

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            List {
                aboutSection
                demoSection
                privacySection
                preferencesSection
                mapSection
                publishedScheduleSection
                capabilitiesSection
                attributionSection
            }
            .listStyle(.insetGrouped)
        }
        .navigationTitle(L10n.t("settings_title"))
        .navigationBarTitleDisplayMode(.large)
        .task { await refreshAttributions() }
        .refreshable { await refreshAttributions() }
    }

    // MARK: - Sections

    private var aboutSection: some View {
        Section(L10n.t("settings_about")) {
            LabeledContent(L10n.t("settings_product"), value: "Voynelo") // pragma: allowlist secret
            LabeledContent(L10n.t("settings_developer"), value: "Sethlen")
            Text(L10n.t("settings_tagline"))
                .font(.body)
                .foregroundStyle(.secondary)
            Text(L10n.t("settings_independence")) // pragma: allowlist secret
            .font(.footnote)
            .foregroundStyle(.secondary)
            .accessibilityLabel(L10n.t("settings_independence")) // pragma: allowlist secret
            LabeledContent(L10n.t("settings_version"), value: appVersion)
        }
    }

    private var demoSection: some View {
        Section(L10n.t("settings_demo_data")) {
            Text(ApiEnvironment.demoBanner)
                .font(.body)
            Text(L10n.t("settings_demo_body")) // pragma: allowlist secret
            .font(.footnote)
            .foregroundStyle(.secondary)
            .accessibilityLabel(L10n.t("settings_demo_body")) // pragma: allowlist secret
            LabeledContent(L10n.t("settings_api_base"), value: ApiEnvironment.baseURL.absoluteString)
        }
    }

    private var privacySection: some View {
        Section(L10n.t("settings_privacy")) {
            Text(L10n.t("settings_privacy_no_account"))
            Text(L10n.t("settings_privacy_local")) // pragma: allowlist secret
            Text(L10n.t("settings_privacy_location"))
            .font(.footnote)
            .foregroundStyle(.secondary)
            .accessibilityLabel(L10n.t("settings_privacy_location"))
        }
    }

    private var preferencesSection: some View {
        Section(L10n.t("settings_preferences")) {
            LabeledContent(L10n.t("settings_units"), value: L10n.t("settings_units_metric"))
            LabeledContent(L10n.t("settings_appearance"), value: L10n.t("settings_appearance_system"))
            Text(L10n.t("settings_preferences_body"))
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }

    private var mapSection: some View {
        Section(L10n.t("action_map")) {
            LabeledContent(L10n.t("settings_renderer"), value: L10n.t("settings_renderer_apple"))
            LabeledContent(L10n.t("settings_basemap"), value: MapStyleConfig.tileProviderName)
            Text(MapStyleConfig.attribution)
                .font(.footnote)
                .accessibilityLabel(MapStyleConfig.attributionAccessibilityLabel)
            Link(L10n.t("settings_about_apple_maps"), destination: MapStyleConfig.appleMapsURL)
            Text(L10n.t("settings_map_body"))
            .font(.footnote)
            .foregroundStyle(.secondary)
        }
    }

    @ViewBuilder
    private var publishedScheduleSection: some View {
        if !publishedSchedules.isEmpty {
            Section {
                Text(L10n.t("settings_published_schedules_body"))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                ForEach(publishedSchedules) { feed in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(L10n.format("settings_published_schedule_line", feed.publisherName, feed.providerId, feed.feedId))
                            .font(.body)
                        if let url = feed.publisherUrl {
                            Text(L10n.format("agency_url_value", url))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let version = feed.feedVersion {
                            Text(L10n.format("settings_published_feed_version", version))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let lang = feed.feedLang {
                            Text(L10n.format("settings_published_feed_lang", lang))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if feed.feedStartDate != nil || feed.feedEndDate != nil {
                            Text(
                                L10n.format(
                                    "settings_published_feed_dates",
                                    feed.feedStartDate ?? L10n.t("freshness_unknown"),
                                    feed.feedEndDate ?? L10n.t("freshness_unknown")
                                )
                            )
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        }
                    }
                }
            } header: {
                Text(L10n.t("settings_published_schedules"))
            }
        }
    }

    @ViewBuilder
    private var capabilitiesSection: some View {
        if !capabilities.isEmpty || !capabilityWarnings.isEmpty {
            Section {
                ForEach(capabilityWarnings, id: \.self) { warning in
                    Text(localizedKnownCopy(warning))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                ForEach(capabilities) { row in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(L10n.format("settings_capabilities_region", row.regionId))
                            .font(.headline)
                        if !row.implemented.isEmpty {
                            Text(L10n.format("settings_implemented", row.implemented.map(capabilityCatalogLabel).joined(separator: ", ")))
                                .font(.body)
                        }
                        if !row.planned.isEmpty {
                            Text(L10n.format("settings_planned", row.planned.map(capabilityCatalogLabel).joined(separator: ", ")))
                                .font(.body)
                        }
                        ForEach(row.licenseStatuses) { licence in
                            let verified = licence.liveFeedsVerified ? L10n.t("value_yes") : L10n.t("value_no")
                            Text(
                                L10n.format("settings_licence_line", licence.providerId, licence.licenseStatus)
                                    + L10n.format("settings_provider_live_line", verified)
                            )
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .accessibilityLabel(
                                L10n.format("settings_licence_a11y", licence.providerId, licence.licenseStatus, verified)
                            )
                        }
                        ForEach(row.notes, id: \.self) { note in
                            Text(localizedKnownCopy(note))
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .accessibilityElement(children: .combine)
                    .accessibilityLabel(capabilityAccessibilityLabel(row))
                }
            } header: {
                Text(L10n.t("settings_capabilities"))
            }
        }
    }

    @ViewBuilder
    private var attributionSection: some View {
        Section {
            switch phase {
            case .loading:
                HStack(spacing: 12) {
                    ProgressView()
                    Text(L10n.t("settings_attr_loading"))
                        .foregroundStyle(.secondary)
                }
                .accessibilityElement(children: .combine)
            case .empty:
                Text(L10n.t("settings_attr_empty"))
                    .foregroundStyle(.secondary)
            case .offline(let message):
                VStack(alignment: .leading, spacing: 8) {
                    Text(L10n.t("state_offline_title")).font(.headline)
                    Text(message.isEmpty ? L10n.t("settings_attr_offline") : message)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    Button(L10n.t("action_retry")) {
                        Task { await refreshAttributions() }
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(VoyneloColors.accent) // pragma: allowlist secret
                    .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                }
            case .error(let message):
                VStack(alignment: .leading, spacing: 8) {
                    Text(L10n.t("settings_attr_error")).font(.headline)
                    Text(message)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    Button(L10n.t("action_retry")) {
                        Task { await refreshAttributions() }
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(VoyneloColors.accent) // pragma: allowlist secret
                    .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                }
            case .content(let rows):
                Text(L10n.t("settings_attr_note"))
                .font(.footnote)
                .foregroundStyle(.secondary)
                ForEach(rows) { row in
                    AttributionCard(row: row)
                }
            }
        } header: {
            Text(L10n.t("settings_attr_title"))
        }
    }

    // MARK: - Load

    @MainActor
    private func refreshAttributions() async {
        phase = .loading
        do {
            let rows = try await CoverageService.shared.loadAttributions()
            publishedSchedules = (try? await CoverageService.shared.loadPublishedSchedules()) ?? []
            let capabilityLoad = await CoverageService.shared.loadCapabilities()
            capabilities = capabilityLoad.rows
            capabilityWarnings = capabilityLoad.warnings
            phase = rows.isEmpty ? .empty : .content(rows)
        } catch {
            let ns = error as NSError
            if ns.domain == NSURLErrorDomain {
                phase = .offline(error.localizedDescription)
            } else {
                phase = .error(error.localizedDescription)
            }
        }
    }

    private func capabilityAccessibilityLabel(_ row: CoverageServiceBackend.CapabilityRow) -> String {
        var parts: [String] = [L10n.format("settings_capabilities_a11y", row.regionId)]
        if !row.implemented.isEmpty {
            let labels = row.implemented.map(capabilityCatalogLabel).joined(separator: ", ")
            parts.append(L10n.format("settings_implemented", labels))
        }
        if !row.planned.isEmpty {
            let labels = row.planned.map(capabilityCatalogLabel).joined(separator: ", ")
            parts.append(L10n.format("settings_planned", labels))
        }
        for licence in row.licenseStatuses {
            let verified = licence.liveFeedsVerified ? L10n.t("value_yes") : L10n.t("value_no")
            parts.append(L10n.format("settings_licence_a11y", licence.providerId, licence.licenseStatus, verified))
        }
        for note in row.notes {
            parts.append(localizedKnownCopy(note))
        }
        return parts.joined(separator: ". ")
    }

    private func capabilityCatalogLabel(_ token: String) -> String {
        switch token {
        case "coverage": return L10n.t("coverage_title")
        case "favourites_local": return L10n.t("favourites_title")
        case "nearby_stops": return L10n.t("nearby_title")
        case "search": return L10n.t("search_title")
        case "departures": return L10n.t("departures_title")
        case "journey_planning": return L10n.t("plan_title")
        case "live_vehicles": return L10n.t("live_vehicles")
        case "disruptions": return L10n.t("live_alerts")
        default: return token
        }
    }

    private var appVersion: String {
        let short = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "0.1.0"
        let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "1"
        return "\(short) (\(build))"
    }
}

private struct AttributionCard: View {
    let row: CoverageServiceBackend.AttributionRow

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(row.providerName)
                .font(.headline)
            Text("\(row.regionName) · \(row.providerId)")
                .font(.caption)
                .foregroundStyle(.secondary)
            if let attribution = row.attribution, !attribution.isEmpty {
                Text(attribution)
                    .font(.body)
            } else {
                Text(L10n.t("settings_attr_missing"))
                    .font(.body)
                    .foregroundStyle(.secondary)
            }
            LabeledContent(L10n.t("settings_licence_status"), value: row.licenseStatus ?? L10n.t("unknown"))
            LabeledContent(
                L10n.t("settings_live_verified"),
                value: row.liveFeedsVerified ? L10n.t("value_yes") : L10n.t("value_no")
            )
            if !row.liveFeedsVerified {
                Text(L10n.t("settings_live_not_claimed"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(accessibilitySummary)
    }

    private var accessibilitySummary: String {
        let licence = row.licenseStatus ?? L10n.t("unknown")
        let verified = row.liveFeedsVerified ? L10n.t("settings_verified") : L10n.t("settings_not_verified")
        let attr = row.attribution ?? L10n.t("settings_no_attribution")
        return L10n.format("settings_provider_a11y", row.providerName, licence, verified, attr)
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        SettingsScreen()
    }
}
#endif
