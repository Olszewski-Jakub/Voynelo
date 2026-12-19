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
                        Text("Local GTFS-RT only. A loaded operator vehicle feed is preferred; otherwise the labelled Aurora demo is used. Live NTA polling is disabled.")
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .accessibilityLabel("Local realtime only; live NTA polling disabled")

                        VStack(spacing: 12) {
                            LiveHubDestinationCard(
                                title: "Live vehicles",
                                subtitle: "GPS positions from the loaded vehicle feed",
                                systemImage: "bus.fill",
                                symbolColor: VoyneloColors.accent // pragma: allowlist secret
                            ) {
                                VehiclesScreen()
                            }

                            LiveHubDestinationCard(
                                title: "Service alerts",
                                subtitle: "Labelled Aurora demo alerts; Ireland alerts feed is not configured",
                                systemImage: "exclamationmark.triangle.fill",
                                symbolColor: .orange
                            ) {
                                ServiceAlertsScreen()
                            }

                            LiveHubDestinationCard(
                                title: "Coverage",
                                subtitle: "Regions, modes, attribution, and licence status",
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
            .navigationTitle("Live")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink {
                        SettingsScreen()
                    } label: {
                        Image(systemName: "gearshape")
                    }
                    .accessibilityLabel("Open settings")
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
