import SwiftUI

/// Entry point for realtime product surfaces (vehicles + disruptions).
/// MapLibre is out of scope — list rows only, GPS never invented.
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
                            .accessibilityLabel("Synthetic realtime only")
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
                }
                .listStyle(.insetGrouped)
            }
            .navigationTitle("Live")
        }
    }
}
