import SwiftUI

struct StopDetailScreen: View {
    let stopId: String
    var stopName: String? = nil

    @State private var phase: LoadPhase<StopDetailResponse> = .loading
    @State private var favourites = DeviceFavouritesStore.shared

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            content
        }
        .navigationTitle(stopName ?? "Stop")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel("Refresh stop detail")
            }
        }
        .task { await refresh() }
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: "Loading stop…")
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
        case .content(let stop):
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(stop.name)
                        .font(.title2.weight(.semibold))
                        .accessibilityAddTraits(.isHeader)
                    labeled("Canonical id", stop.id)
                    if let code = stop.stopCode, !code.isEmpty {
                        labeled("Stop code", code)
                    }
                    if let description = stop.description, !description.isEmpty {
                        Text(description)
                            .font(.body)
                    }
                    labeled("Location type", locationTypeLabel(stop.locationType))
                    if let parent = stop.parentStation, !parent.isEmpty {
                        labeled("Parent station", parent)
                    }
                    if let lat = stop.lat, let lon = stop.lon {
                        labeled("Coordinates", "\(lat), \(lon)")
                    } else {
                        Text("Coordinates unpublished for this stop.")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                    labeled("Timezone", stop.timeZone)
                    if let platform = stop.platformCode?.trimmingCharacters(in: .whitespacesAndNewlines), !platform.isEmpty {
                        labeled("Platform", platform)
                    } else {
                        Text("Platform is not published by this schedule snapshot.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let lat = stop.lat, let lon = stop.lon {
                        Button(favourites.containsDestination(stop.id) ? "Remove destination favourite" : "Save destination") {
                            favourites.toggleDestination(
                                id: stop.id,
                                name: stop.name,
                                stopId: stop.id,
                                lat: lat,
                                lon: lon
                            )
                        }
                        .accessibilityLabel(
                            favourites.containsDestination(stop.id)
                                ? "Remove \(stop.name) from destination favourites"
                                : "Save \(stop.name) as a destination favourite"
                        )
                    }
                    NavigationLink {
                        StopDeparturesScreen(stopId: stop.id, stopName: stop.name)
                    } label: {
                        Text("Departure board")
                    }
                    .accessibilityLabel("Open departure board for \(stop.name)")

                    Text("Routes serving this stop")
                        .font(.headline)
                        .padding(.top, 8)
                        .accessibilityAddTraits(.isHeader)
                    if stop.routes.isEmpty {
                        Text("No published routes call at this stop.")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    } else {
                        ForEach(stop.routes) { route in
                            NavigationLink {
                                RouteDetailScreen(
                                    routeId: route.id,
                                    titleHint: route.shortName ?? route.longName
                                )
                            } label: {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(routeTitle(route))
                                        .font(.body.weight(.semibold))
                                    Text(route.mode ?? "Mode unknown")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                    Text(route.id)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                            }
                            .accessibilityLabel("Route \(routeTitle(route)), \(route.mode ?? "mode unknown")")
                        }
                    }
                    if stop.routesTruncated == true {
                        Text("Serving routes were truncated at the API bound.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text("Schedule snapshot only — no invented live vehicle tracking.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .padding(.top, 8)
                }
                .padding()
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    private func labeled(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
                .font(.caption)
                .foregroundStyle(.secondary)
            Text(value)
                .font(.body)
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title): \(value)")
    }

    private func routeTitle(_ route: StopRouteHit) -> String {
        let parts = [route.shortName, route.longName].compactMap { value -> String? in
            guard let value, !value.isEmpty else { return nil }
            return value
        }
        return parts.isEmpty ? route.id : parts.joined(separator: " — ")
    }

    private func locationTypeLabel(_ locationType: Int) -> String {
        switch locationType {
        case 0: return "Stop"
        case 1: return "Station"
        case 2: return "Entrance"
        case 3: return "Generic node"
        case 4: return "Boarding area"
        default: return "Type \(locationType)"
        }
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let detail = try await VoyneloApiClient.shared.stopDetail(stopId: stopId) // pragma: allowlist secret
            phase = .content(detail)
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            phase = .error(error.localizedDescription)
        }
    }
}
