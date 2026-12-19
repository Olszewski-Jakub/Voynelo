import SwiftUI

/// Live vehicle positions — GPS rows only. Missing coordinates mean no row/marker (never invented).
struct VehiclesScreen: View {
    @State private var phase: LoadPhase<VehiclePositionsResponse> = .loading
    @State private var selectedRouteId: String?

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

    private var loadedVehicleResponse: VehiclePositionsResponse? {
        if case .content(let response) = phase { return response }
        return nil
    }

    private var vehicleFeedTitle: String {
        guard let response = loadedVehicleResponse else { return "Vehicle feed" }
        if response.providerId.hasPrefix("xx-") {
            return "Synthetic realtime feed"
        }
        return "Loaded vehicle feed"
    }

    private var vehicleFeedCaption: String {
        if let response = loadedVehicleResponse {
            return "\(response.providerId) / \(response.feedId)"
        }
        return "\(ApiEnvironment.preferredRealtimeProviderId) / \(ApiEnvironment.demoVehicleFeedId)"
    }

    private var feedCaption: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "bus.fill")
                .font(.title3)
                .foregroundStyle(VoyneloColors.accent) // pragma: allowlist secret
                .symbolRenderingMode(.hierarchical)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 4) {
                Text(vehicleFeedTitle)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.secondary)
                Text(vehicleFeedCaption)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .textSelection(.enabled)
                Text("Viewport around the College Green demo pin. Only vehicles with finite GPS are listed. No invented map markers.")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.vertical, 10)
        .voyneloBarMaterial() // pragma: allowlist secret
        .accessibilityElement(children: .combine)
        .accessibilityLabel(vehicleFeedTitle)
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
        let routeIds = Array(
            Set(gpsVehicles.compactMap { $0.routeId?.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty })
        ).sorted()
        let visibleVehicles = gpsVehicles.filter { vehicle in
            vehicleRouteMatches(vehicle.routeId, selectedRouteId)
        }
        return List {
            if !routeIds.isEmpty {
                Section {
                    ScrollView(.horizontal, showsIndicators: false) { // pragma: allowlist secret
                        HStack(spacing: 8) {
                            vehicleRouteChip(title: "All routes", selected: selectedRouteId == nil) {
                                selectedRouteId = nil
                            }
                            ForEach(routeIds, id: \.self) { routeId in
                                let label = routeId.split(separator: "/").last.map(String.init) ?? routeId
                                let short = label.split(separator: ":").last.map(String.init) ?? label
                                vehicleRouteChip(title: short, selected: selectedRouteId == routeId) {
                                    selectedRouteId = selectedRouteId == routeId ? nil : routeId
                                }
                            }
                        }
                    }
                    .accessibilityLabel("Filter vehicles by route")
                }
            }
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
                if visibleVehicles.isEmpty {
                    Text(
                        freshness == .stale
                            ? "No GPS markers while the feed is STALE. Coordinates are never invented."
                            : gpsVehicles.isEmpty
                                ? "No vehicles with GPS in this response. Missing position means no marker."
                                : "No fresh GPS vehicles match the selected route."
                    )
                    .font(.body)
                    .foregroundStyle(.secondary)
                } else {
                    ForEach(visibleVehicles) { vehicle in
                        VehicleRow(vehicle: vehicle)
                    }
                }
            } header: {
                Text("GPS positions (\(visibleVehicles.count))")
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


    private func vehicleRouteMatches(_ routeId: String?, _ selectedRouteId: String?) -> Bool {
        let selected = selectedRouteId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard !selected.isEmpty else { return true }
        let markerRoute = routeId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return !markerRoute.isEmpty &&
            (markerRoute == selected || markerRoute.hasSuffix(selected) || selected.hasSuffix(markerRoute))
    }

    private func vehicleRouteChip(title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(selected ? VoyneloColors.accent.opacity(0.18) : Color.secondary.opacity(0.12)) // pragma: allowlist secret
                .clipShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        selectedRouteId = nil
        do {
            let response = try await RealtimeService.shared.resolvedVehiclePositions()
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
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "location.fill")
                .font(.body.weight(.semibold))
                .foregroundStyle(VoyneloColors.accent) // pragma: allowlist secret
                .symbolRenderingMode(.hierarchical)
                .frame(width: 28, height: 28)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 6) {
                HStack(alignment: .firstTextBaseline) {
                    Text(title)
                        .font(.headline)
                    Spacer(minLength: 8)
                    FreshnessBadge(freshness: ObservationFreshness(raw: vehicle.freshness))
                }
                Label(
                    String(format: "%.5f, %.5f", vehicle.lat, vehicle.lon),
                    systemImage: "mappin"
                )
                .font(.subheadline.monospacedDigit())
                .foregroundStyle(.secondary)
                .labelStyle(.titleAndIcon)
                if let routeId = vehicle.routeId, !routeId.isEmpty {
                    Label("Route \(routeId)", systemImage: "point.topleft.down.to.point.bottomright.curvepath")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                        .labelStyle(.titleAndIcon)
                }
                if let status = vehicle.currentStatus, !status.isEmpty {
                    Text(status)
                        .font(.caption)
                }
                if let source = vehicle.sourceTimestamp {
                    Text("Observed \(source)")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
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
