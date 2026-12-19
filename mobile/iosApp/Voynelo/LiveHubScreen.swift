import SwiftUI

/// Entry point for realtime product surfaces (vehicles + disruptions).
/// Map overlay is out of scope — list rows only, GPS never invented.
struct LiveHubScreen: View {
    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        Text(L10n.t("live_intro_ios"))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .accessibilityLabel(L10n.t("live_intro_ios_a11y"))

                        VStack(spacing: 12) {
                            LiveHubDestinationCard(
                                title: L10n.t("live_vehicles"),
                                subtitle: L10n.t("live_vehicles_subtitle_ios"),
                                systemImage: "bus.fill",
                                symbolColor: VoyneloColors.accent // pragma: allowlist secret
                            ) {
                                VehiclesScreen()
                            }

                            LiveHubDestinationCard(
                                title: L10n.t("live_alerts"),
                                subtitle: L10n.t("live_alerts_subtitle_ios"),
                                systemImage: "exclamationmark.triangle.fill",
                                symbolColor: .orange
                            ) {
                                ServiceAlertsScreen()
                            }

                            LiveHubDestinationCard(
                                title: L10n.t("live_coverage"),
                                subtitle: L10n.t("live_coverage_subtitle_ios"),
                                systemImage: "globe.europe.africa.fill",
                                symbolColor: VoyneloColors.accent // pragma: allowlist secret
                            ) {
                                CoverageScreen()
                            }
                        }
                    }
                    .padding()
                }
            }
            .navigationTitle(L10n.t("tab_live"))
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink {
                        SettingsScreen()
                    } label: {
                        Image(systemName: "gearshape")
                    }
                    .accessibilityLabel(L10n.t("open_settings"))
                }
            }
            .voyneloScreenBackground() // pragma: allowlist secret
        }
    }
}

private struct LiveHubDestinationCard<Destination: View>: View {
    let title: String
    let subtitle: String
    let systemImage: String
    let symbolColor: Color
    @ViewBuilder let destination: () -> Destination

    var body: some View {
        NavigationLink {
            destination()
        } label: {
            HStack(alignment: .center, spacing: 14) {
                Image(systemName: systemImage)
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(symbolColor)
                    .symbolRenderingMode(.hierarchical)
                    .frame(width: 44, height: 44)
                    .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
                    .accessibilityHidden(true)

                VStack(alignment: .leading, spacing: 4) {
                    Text(title)
                        .font(.headline)
                        .foregroundStyle(.primary)
                    Text(subtitle)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.leading)
                }

                Spacer(minLength: 8)

                Image(systemName: "chevron.right")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.tertiary)
                    .accessibilityHidden(true)
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            .voyneloGlass( // pragma: allowlist secret
                in: RoundedRectangle(cornerRadius: 16, style: .continuous),
                interactive: true
            )
        }
        .buttonStyle(.plain)
        .accessibilityHint(subtitle)
    }
}

#if DEBUG
#Preview {
    LiveHubScreen()
}
#endif
