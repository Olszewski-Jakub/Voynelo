import SwiftUI

/// List-first nearby stops. MapLibre is not wired yet — never invent map GPS markers.
struct NearbyStopsScreen: View {
    @State private var phase: LoadPhase<[NearbyStop]> = .loading
    @State private var origin = ApiEnvironment.demoOrigin
    @State private var favourites = DeviceFavouritesStore.shared

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                originCaption
                content
            }
            .navigationTitle("Nearby")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        Task { await refresh() }
                    } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                    .accessibilityLabel("Refresh nearby stops")
                }
            }
            .task { await refresh() }
        }
    }

    private var originCaption: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Query origin")
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(origin.label)
                .font(.subheadline)
            Text(String(format: "%.5f, %.5f · radius 800 m", origin.lat, origin.lon))
                .font(.caption)
                .foregroundStyle(.secondary)
            Text("Device GPS not used unless a future permission flow is enabled. No vehicle markers.")
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.vertical, 8)
        .accessibilityElement(children: .combine)
        .accessibilityLabel("Demo origin \(origin.label)")
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: "Loading nearby stops…")
        case .empty(let title, let detail):
            EmptyStateView(title: title, detail: detail)
        case .offline(let message):
            OfflineStateView(message: message) {
                Task { await refresh() }
            }
        case .error(let message):
            ErrorStateView(message: message) {
                Task { await refresh() }
            }
        case .content(let stops):
            List(stops) { stop in
                NavigationLink(value: stop) {
                    HStack(alignment: .top, spacing: 12) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(stop.name)
                                .font(.headline)
                            Text(stop.id)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .lineLimit(1)
                            DistanceLabel(meters: stop.distanceM)
                        }
                        Spacer(minLength: 8)
                        Button {
                            favourites.toggle(id: stop.id, name: stop.name)
                        } label: {
                            Image(systemName: favourites.contains(stop.id) ? "star.fill" : "star")
                                .foregroundStyle(VoyneloColors.accent) // pragma: allowlist secret
                        }
                        .buttonStyle(.borderless)
                        .accessibilityLabel(
                            favourites.contains(stop.id)
                                ? "Remove \(stop.name) from favourites"
                                : "Add \(stop.name) to favourites"
                        )
                    }
                    .padding(.vertical, 4)
                }
                .accessibilityLabel("\(stop.name), \(Int(stop.distanceM)) metres away")
                .accessibilityHint("Opens departures")
                // The inline star is hard to reach inside a combined row; expose it as an action too.
                .accessibilityAction(
                    named: favourites.contains(stop.id) ? "Remove from favourites" : "Add to favourites"
                ) {
                    favourites.toggle(id: stop.id, name: stop.name)
                }
            }
            .listStyle(.plain)
            .navigationDestination(for: NearbyStop.self) { stop in
                StopDeparturesScreen(stopId: stop.id, stopName: stop.name)
            }
        }
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let response = try await VoyneloApiClient.shared.nearbyStops( // pragma: allowlist secret
                lat: origin.lat,
                lon: origin.lon
            )
            if response.stops.isEmpty {
                phase = .empty(
                    title: "No stops nearby",
                    detail: "The demo API returned no stops within \(response.radiusM) m of the synthetic origin."
                )
            } else {
                phase = .content(response.stops)
            }
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            phase = .error(error.localizedDescription)
        }
    }
}
