import SwiftUI

/// Live vehicle positions — GPS rows only. Missing coordinates mean no row/marker (never invented).
struct VehiclesScreen: View {
    @State private var phase: LoadPhase<VehiclePositionsResponse> = .loading

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            feedCaption
            content
        }
        .navigationTitle("Live vehicles")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel("Refresh vehicle positions")
            }
        }
        .task { await refresh() }
    }

    private var feedCaption: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Synthetic realtime feed")
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text("\(ApiEnvironment.demoRealtimeProviderId) / \(ApiEnvironment.demoVehicleFeedId)")
                .font(.caption)
                .foregroundStyle(.secondary)
                .textSelection(.enabled)
            Text("Only vehicles with finite GPS are listed. MapLibre markers are out of scope for this slice.")
                .font(.caption2)
                .foregroundStyle(.tertiary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.vertical, 8)
        .accessibilityElement(children: .combine)
        .accessibilityLabel("Demo vehicle feed \(ApiEnvironment.demoRealtimeProviderId)")
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: "Loading vehicles…")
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
        case .content(let response):
            vehicleList(response)
        }
    }

    private func vehicleList(_ response: VehiclePositionsResponse) -> some View {
        let freshness = ObservationFreshness(raw: response.freshness)
        let gpsVehicles = response.vehicles.filter(\.hasGps)
        return List {
            Section {
                HStack {
                    Text("Board freshness")
                    Spacer()
                    FreshnessBadge(freshness: freshness)
                }
                .accessibilityElement(children: .combine)
                if let source = response.sourceTimestamp {
                    labeledRow("Source timestamp", source)
                }
                if let received = response.receivedAt {
                    labeledRow("Received at", received)
                }
                StaleBannerView(freshness: freshness)
            }
            if let notes = response.notes, !notes.isEmpty {
                Section("Notes") {
                    ForEach(notes, id: \.self) { note in
                        Text(note)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            Section {
                if gpsVehicles.isEmpty {
                    Text(
                        freshness == .stale
                            ? "No GPS markers while the feed is STALE. Coordinates are never invented."
                            : "No vehicles with GPS in this response. Missing position means no marker."
                    )
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .accessibilityLabel("No GPS vehicle markers")
                } else {
                    ForEach(gpsVehicles) { vehicle in
                        VehicleRow(vehicle: vehicle)
                    }
                }
            } header: {
                Text("GPS positions (\(gpsVehicles.count))")
            }
        }
        .listStyle(.insetGrouped)
    }

    private func labeledRow(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(value)
                .font(.footnote)
                .textSelection(.enabled)
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title) \(value)")
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let response = try await RealtimeService.shared.vehiclePositions()
            let gpsOnly = response.vehicles.filter(\.hasGps)
            let freshness = ObservationFreshness(raw: response.freshness)
            if gpsOnly.isEmpty, freshness != .stale, (response.notes ?? []).isEmpty {
                phase = .empty(
                    title: "No GPS vehicles",
                    detail: "The feed returned no finite coordinates. Markers are omitted rather than invented."
                )
            } else {
                // Keep empty GPS under .content so stale banners / notes remain visible.
                phase = .content(response)
            }
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            let ns = error as NSError
            if ns.domain == NSURLErrorDomain {
                phase = .offline(error.localizedDescription)
            } else {
                phase = .error(error.localizedDescription)
            }
        }
    }
}

private struct VehicleRow: View {
    let vehicle: VehiclePosition

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .firstTextBaseline) {
                Text(title)
                    .font(.headline)
                Spacer(minLength: 8)
                FreshnessBadge(freshness: ObservationFreshness(raw: vehicle.freshness))
            }
            Text(String(format: "%.5f, %.5f", vehicle.lat, vehicle.lon))
                .font(.subheadline.monospacedDigit())
                .foregroundStyle(.secondary)
            if let routeId = vehicle.routeId, !routeId.isEmpty {
                Text("Route \(routeId)")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            if let status = vehicle.currentStatus, !status.isEmpty {
                Text(status)
                    .font(.caption)
            }
            if let source = vehicle.sourceTimestamp {
                Text("Observed \(source)")
                    .font(.caption2)
                    .foregroundStyle(.tertiary)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(accessibilitySummary)
    }

    private var title: String {
        if let label = vehicle.vehicleLabel, !label.isEmpty {
            return "Vehicle \(label)"
        }
        if let id = vehicle.vehicleId, !id.isEmpty {
            return id
        }
        return vehicle.entityId
    }

    private var accessibilitySummary: String {
        var parts = [title, String(format: "latitude %.5f longitude %.5f", vehicle.lat, vehicle.lon)]
        if let routeId = vehicle.routeId { parts.append("route \(routeId)") }
        if let status = vehicle.currentStatus { parts.append(status) }
        parts.append(ObservationFreshness(raw: vehicle.freshness).accessibilityLabel)
        return parts.joined(separator: ", ")
    }
}
