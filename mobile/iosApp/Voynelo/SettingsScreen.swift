import SwiftUI

/// Settings / About / Attribution — privacy-first notes, synthetic demo honesty,
/// and licence strings from `GET /v1/coverage`. Not a seventh tab; opened from Coverage.
struct SettingsScreen: View {
    @State private var phase: AttributionPhase = .loading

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
        Section("About") {
            LabeledContent("Product", value: "Voynelo") // pragma: allowlist secret
            LabeledContent("Developer", value: "Sethlen")
            Text("Go anywhere. Know when.")
                .font(.body)
                .foregroundStyle(.secondary)
            Text(
                "Independent of transport operators. Ireland is the initial region. " +
                    "Voynelo is not affiliated with or endorsed by the NTA or any government body." // pragma: allowlist secret
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
            .accessibilityLabel("Independent of operators; not NTA endorsed")
            LabeledContent("Version", value: appVersion)
        }
    }

    private var demoSection: some View {
        Section("Demo data") {
            Text(ApiEnvironment.demoBanner)
                .font(.body)
            Text(
                "Default local builds use labelled synthetic demo packs. " + // pragma: allowlist secret
                    "Live NTA polling is not enabled in this client. " +
                    "Do not treat demo times or vehicle positions as live Ireland feeds."
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
            .accessibilityLabel("Default local builds use labelled demo packs; live NTA disabled")
            LabeledContent("API base", value: ApiEnvironment.baseURL.absoluteString)
        }
    }

    private var privacySection: some View {
        Section("Privacy") {
            Text("No account or registration is required.")
            Text(
                "Favourites and recent choices stay on this device. " +
                    "They are not uploaded or synced to Voynelo servers." // pragma: allowlist secret
            )
            Text(
                "Location is optional. When denied, use search or the fixed demo pins. " +
                    "Precise travel histories are not collected by default."
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
            .accessibilityLabel("Local favourites; optional location; no travel history by default")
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
        Section("Map") {
            LabeledContent("Renderer", value: "Apple Maps (MapKit)")
            LabeledContent("Basemap", value: MapStyleConfig.tileProviderName)
            Text(MapStyleConfig.attribution)
                .font(.footnote)
                .accessibilityLabel(MapStyleConfig.attributionAccessibilityLabel)
            Link("About Apple Maps", destination: MapStyleConfig.appleMapsURL)
            Text(
                "Map markers are published stop positions only — no invented vehicles or GPS. " +
                    "Transit attribution comes from the coverage API."
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
        }
    }

    @ViewBuilder
    private var attributionSection: some View {
        Section {
            switch phase {
            case .loading:
                HStack(spacing: 12) {
                    ProgressView()
                    Text("Loading attributions…")
                        .foregroundStyle(.secondary)
                }
                .accessibilityElement(children: .combine)
            case .empty:
                Text("No attribution strings returned by the coverage API.")
                    .foregroundStyle(.secondary)
            case .offline(let message):
                VStack(alignment: .leading, spacing: 8) {
                    Text("Offline").font(.headline)
                    Text(message.isEmpty ? "Cannot reach the demo API." : message)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    Button("Retry") {
                        Task { await refreshAttributions() }
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(VoyneloColors.accent) // pragma: allowlist secret
                    .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                }
            case .error(let message):
                VStack(alignment: .leading, spacing: 8) {
                    Text("Could not load attributions").font(.headline)
                    Text(message)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    Button("Retry") {
                        Task { await refreshAttributions() }
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(VoyneloColors.accent) // pragma: allowlist secret
                    .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                }
            case .content(let rows):
                Text(
                    "Source attribution and licenceStatus from the coverage API. " +
                        "These are config metadata — not proof of live feed verification."
                )
                .font(.footnote)
                .foregroundStyle(.secondary)
                ForEach(rows) { row in
                    AttributionCard(row: row)
                }
            }
        } header: {
            Text("Attribution & licences")
        }
    }

    // MARK: - Load

    @MainActor
    private func refreshAttributions() async {
        phase = .loading
        do {
            let rows = try await CoverageService.shared.loadAttributions()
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
                Text("No attribution string for this provider.")
                    .font(.body)
                    .foregroundStyle(.secondary)
            }
            LabeledContent("Licence status", value: row.licenseStatus ?? "unknown")
            LabeledContent(
                "Live feeds verified",
                value: row.liveFeedsVerified ? "yes" : "no"
            )
            if !row.liveFeedsVerified {
                Text("Live verification is not claimed for this provider.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(accessibilitySummary)
    }

    private var accessibilitySummary: String {
        let licence = row.licenseStatus ?? "unknown"
        let verified = row.liveFeedsVerified ? "verified" : "not verified"
        let attr = row.attribution ?? "no attribution"
        return "\(row.providerName), licence \(licence), live feeds \(verified). \(attr)"
    }
}

#if DEBUG
#Preview {
    NavigationStack {
        SettingsScreen()
    }
}
#endif
