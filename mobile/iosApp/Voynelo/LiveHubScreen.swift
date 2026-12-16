import SwiftUI

/// Entry point for realtime product surfaces (vehicles + disruptions).
/// Map overlay is out of scope — list rows only, GPS never invented.
struct LiveHubScreen: View {
    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                List {
                    Section {
                        Text("Synthetic / local GTFS-RT only. Live NTA polling is disabled.")
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                    Section("Realtime") {
                        NavigationLink {
                            VehiclesScreen()
                        } label: {
                            Label("Live vehicles", systemImage: "bus.fill")
                        }
                        .accessibilityHint("GPS positions from the demo vehicle feed")

                        NavigationLink {
                            ServiceAlertsScreen()
                        } label: {
                            Label("Service alerts", systemImage: "exclamationmark.triangle")
                        }
                        .accessibilityHint("Operator disruptions from the demo alerts feed")
                    }
                    Section("Data") {
                        NavigationLink {
                            CoverageScreen()
                        } label: {
                            Label("Coverage", systemImage: "globe.europe.africa")
                        }
                        .accessibilityHint("Regions, modes, attribution, and licence status")
                    }
                }
                .listStyle(.insetGrouped)
            }
            .navigationTitle("Live")
        }
    }
}
