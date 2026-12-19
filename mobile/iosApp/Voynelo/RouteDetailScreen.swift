import MapKit
import SwiftUI

struct RouteDetailScreen: View {
    let routeId: String
    var titleHint: String? = nil

    @State private var phase: LoadPhase<RouteDetailResponse> = .loading

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            content
        }
        .navigationTitle(titleHint ?? "Route")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel("Refresh route detail")
            }
        }
        .task { await refresh() }
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: "Loading route…")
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
        case .content(let route):
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack(alignment: .firstTextBaseline, spacing: 12) {
                        Text(route.shortName ?? "—")
                            .font(.largeTitle.weight(.bold))
                            .foregroundStyle(routeTextColor(route))
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(routeBackground(route))
                            .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
                        VStack(alignment: .leading, spacing: 4) {
                            Text(route.longName ?? route.externalId)
                                .font(.title3.weight(.semibold))
                            Text(modeLabel(route.routeType))
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .accessibilityElement(children: .combine)
                    .accessibilityLabel(
                        "Route \(route.shortName ?? route.externalId), \(route.longName ?? ""), \(modeLabel(route.routeType))"
                    )

                    if let description = route.description, !description.isEmpty {
                        Text(description)
                            .font(.body)
                    }

                    labeled("Canonical id", route.id)
                    labeled("External id", route.externalId)
                    labeled("Provider", route.providerId)
                    labeled("Feed", route.feedId)
                    if let agency = route.agencyId {
                        labeled("Agency", agency)
                    }
                    labeled("Snapshot", route.snapshotId)

                    routePatterns(route)

                    Text("Schedule metadata only. Live vehicles are not shown without valid GPS observations.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                .padding()
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .voyneloScreenBackground() // pragma: allowlist secret
        }
    }

    @ViewBuilder
    private func routePatterns(_ route: RouteDetailResponse) -> some View {
        let directions = route.directions ?? []
        if directions.isEmpty {
            Text("No published trip stop sequence is available for this route.")
                .font(.footnote)
                .foregroundStyle(.secondary)
        } else {
            if route.directionsTruncated == true {
                Text("Showing a bounded set of published trip patterns for this route.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            ForEach(directions) { direction in
                VStack(alignment: .leading, spacing: 8) {
                    Text(direction.headsign ?? "Direction \(direction.directionId.map(String.init) ?? "—")")
                        .font(.headline)
                    Text("Published stop sequence for trip \(direction.tripId).")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    if let canonicalTripId = direction.canonicalTripId {
                        NavigationLink("Open trip timetable") {
                            TripDetailScreen(tripId: canonicalTripId)
                        }
                    } else {
                        NavigationLink("Open trip timetable") {
                            TripDetailScreen(
                                tripId: "\(route.providerId)/\(route.feedId)/\(direction.tripId)"
                            )
                        }
                    }
                    let shape = direction.shape ?? []
                    if shape.count >= 2 {
                        RouteShapeMap(shape: shape, stops: direction.stops ?? [])
                            .frame(height: 220)
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        if direction.shapeTruncated == true {
                            Text("Shape points were truncated at the API bound.")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    } else {
                        Text("No published GTFS shape for this trip. Geometry is not inferred from stop coordinates.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    ForEach(Array((direction.stops ?? []).enumerated()), id: \.offset) { _, stop in
                        NavigationLink {
                            StopDetailScreen(stopId: stop.id, stopName: stop.name)
                        } label: {
                            Text("\(stop.stopSequence). \(stop.name)")
                                .font(.body)
                        }
                        .accessibilityLabel("Stop \(stop.name)")
                    }
                }
            }
        }
    }

    private func labeled(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(value)
                .font(.body)
                .textSelection(.enabled)
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title): \(value)")
    }

    private func modeLabel(_ type: Int) -> String {
        switch type {
        case 0: return "Tram"
        case 1: return "Metro"
        case 2: return "Rail"
        case 3: return "Bus"
        case 4: return "Ferry"
        default: return "GTFS route_type \(type)"
        }
    }

    private func routeBackground(_ route: RouteDetailResponse) -> Color {
        if let hex = route.color, let color = Color(hexRGB: hex) {
            return color
        }
        return VoyneloColors.teal.opacity(0.85) // pragma: allowlist secret
    }

    private func routeTextColor(_ route: RouteDetailResponse) -> Color {
        if let hex = route.textColor, let color = Color(hexRGB: hex) {
            return color
        }
        return .white
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let detail = try await VoyneloApiClient.shared.routeDetail(routeId: routeId) // pragma: allowlist secret
            phase = .content(detail)
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            phase = .error(error.localizedDescription)
        }
    }
}

private extension Color {
    /// Parses GTFS-style RRGGBB (optional leading #).
    init?(hexRGB: String) {
        var raw = hexRGB.trimmingCharacters(in: .whitespacesAndNewlines)
        if raw.hasPrefix("#") { raw.removeFirst() }
        guard raw.count == 6, let value = UInt32(raw, radix: 16) else { return nil }
        let r = Double((value >> 16) & 0xFF) / 255
        let g = Double((value >> 8) & 0xFF) / 255
        let b = Double(value & 0xFF) / 255
        self.init(red: r, green: g, blue: b)
    }
}
