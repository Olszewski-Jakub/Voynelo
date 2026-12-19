import MapKit
import SwiftUI
import UIKit

/// Nearby stops with an Apple Maps / list toggle. Markers come only from stop coordinates the API
/// publishes. Vehicle markers appear only for fresh GPS inside the nearby viewport.
struct NearbyStopsScreen: View {
    enum DisplayMode: String, CaseIterable, Identifiable {
        case map
        case list

        var id: String { rawValue }

        var title: String {
            switch self {
            case .map: return "Map"
            case .list: return "List"
            }
        }
    }

    private static let radiusM = 800

    @State private var phase: LoadPhase<NearbyScheduleBoard> = .loading
    @State private var mode: DisplayMode = .map
    @State private var selectedStopId: String?
    @State private var vehiclesPhase: NearbyVehiclesPhase = .notRequested
    @State private var selectedRouteId: String?
    @State private var lastVehicleBbox: String?
    @State private var favourites = DeviceFavouritesStore.shared
    @StateObject private var location = LocationPermissionModel()
    @Environment(\.openURL) private var openURL
    @AppStorage("locationPermissionExplained") private var locationPermissionExplained = false // pragma: allowlist secret
    @State private var showLocationExplanation = false // pragma: allowlist secret

    /// Nearby payload plus SharedSdk schedule provenance (NETWORK / CACHE / STALE).
    struct NearbyScheduleBoard: Sendable {
        let stops: [NearbyStop]
        let radiusM: Int
        let source: ScheduleProvenance
    }

    private var origin: DemoCoordinate {
        location.deviceOrigin ?? ApiEnvironment.demoOrigin
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                modePicker
                originCaption
                content
            }
            .navigationTitle("Nearby")
            .navigationDestination(for: NearbyStop.self) { stop in
                StopDetailScreen(stopId: stop.id, stopName: stop.name)
            }
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    locationButton
                }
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
            .onAppear {
                if !locationPermissionExplained {
                    showLocationExplanation = true
                }
            }
            .alert("Location is optional", isPresented: $showLocationExplanation) {
                Button("Use my location") {
                    locationPermissionExplained = true
                    location.requestOneShotLocation()
                }
                Button("Not now", role: .cancel) {
                    locationPermissionExplained = true
                }
            } message: {
                Text(
                    "Voynelo can use a one-shot location to find nearby stops. " + // pragma: allowlist secret
                    "The fix is kept in memory only and is not stored as travel history. " +
                    "If you deny permission, Search and the demo origin still work."
                )
            }
            .onChange(of: showLocationExplanation) { _, shown in
                if !shown {
                    locationPermissionExplained = true
                }
            }
            .onChange(of: origin) { _, _ in
                Task { await refresh() }
            }
            .onChange(of: mode) { _, newMode in
                if newMode == .map {
                    Task { await loadVehiclesIfNeeded() }
                }
            }
        }
    }

    // MARK: - Header

    private var modePicker: some View {
        Picker("Display mode", selection: $mode) {
            ForEach(DisplayMode.allCases) { mode in
                Text(mode.title)
                    .tag(mode)
                    .accessibilityLabel(mode == .map ? "Map view" : "List view")
            }
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
        .padding(.top, 8)
        .accessibilityLabel("Nearby display mode")
        .accessibilityHint("Switches between the map and the list of nearby stops")
    }

    private var locationButton: some View {
        Button {
            location.requestOneShotLocation()
        } label: {
            if location.isBusy {
                ProgressView()
            } else {
                Image(systemName: location.deviceOrigin == nil ? "location" : "location.fill")
            }
        }
        .disabled(location.isBusy)
        .accessibilityLabel(location.deviceOrigin == nil ? "Use my location" : "Update my location")
        .accessibilityHint(
            "Asks for location permission once. If denied, the fixed demo origin stays in use."
        )
    }

    private var originCaption: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Query origin")
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(origin.label)
                .font(.subheadline)
            Text(String(format: "%.5f, %.5f · radius %d m", origin.lat, origin.lon, Self.radiusM))
                .font(.caption)
                .foregroundStyle(.secondary)
            if location.deviceOrigin == nil {
                Text("Fixed demo pin — not live GPS.")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            publishedSourceNote
            locationNotice
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.vertical, 8)
        .accessibilityElement(children: .contain)
    }

    @ViewBuilder
    private var publishedSourceNote: some View {
        if case .content(let board) = phase,
           let note = ScheduleHonesty.scheduleSourceNote(board.stops.map(\.providerId)) {
            Text(note)
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
    }

    @ViewBuilder
    private var locationNotice: some View {
        switch location.status {
        case .notRequested:
            Text("Location is optional. Stops are queried around the fixed demo origin. Vehicle markers appear only for fresh GPS.")
                .font(.caption2)
                .foregroundStyle(.secondary)
        case .requesting, .locating:
            Text("Getting a single location fix…")
                .font(.caption2)
                .foregroundStyle(.secondary)
        case .located:
            HStack(spacing: 8) {
                Text("One-shot device fix, kept in memory only. Not a live tracking position.")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                Spacer(minLength: 4)
                Button("Use demo origin") {
                    location.useDemoOrigin()
                }
                .font(.caption2.weight(.semibold))
                .accessibilityHint("Queries stops around the fixed demo origin again")
            }
        case .denied, .restricted:
            HStack(spacing: 8) {
                Text(
                    location.status == .denied
                        ? "Location permission denied. Showing the fixed demo origin; search still works."
                        : "Location is restricted on this device. Showing the fixed demo origin."
                )
                .font(.caption2)
                .foregroundStyle(.orange)
                Spacer(minLength: 4)
                if location.status == .denied, let url = URL(string: UIApplication.openSettingsURLString) {
                    Button("Settings") { openURL(url) }
                        .font(.caption2.weight(.semibold))
                        .accessibilityLabel("Open iOS Settings to allow location")
                }
            }
        case .failed(let message):
            Text("Could not get a location fix (\(message)). Showing the fixed demo origin.")
                .font(.caption2)
                .foregroundStyle(.orange)
        }
    }

    // MARK: - Content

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
        case .content(let board):
            VStack(spacing: 0) {
                ScheduleProvenanceBannerView(source: board.source, surface: .nearby)
                switch mode {
                case .map:
                    mapContent(board)
                case .list:
                    stopList(board.stops)
                }
            }
        }
    }

    private func mapContent(_ board: NearbyScheduleBoard) -> some View {
        let stops = board.stops
        let plotted = stops.filter { $0.mapCoordinate != nil }
        let unplotted = stops.count - plotted.count
        let selected = plotted.first { $0.id == selectedStopId }
        let shownMarkers: [NearbyVehicleMarker]
        if case .shown(let markers, _, _) = vehiclesPhase {
            shownMarkers = NearbyVehicleHonesty.filter(markers, routeId: selectedRouteId)
        } else {
            shownMarkers = []
        }
        let routeIds = Array(
            Set(
                {
                    if case .shown(let markers, _, _) = vehiclesPhase {
                        return markers.compactMap { $0.routeId?.trimmingCharacters(in: .whitespacesAndNewlines) }
                            .filter { !$0.isEmpty }
                    }
                    return [String]()
                }()
            )
        ).sorted()
        return VStack(spacing: 0) {
            vehicleStatusLine
            if !routeIds.isEmpty {
                routeFilterRow(routeIds)
            }
            mapNotices(plottedCount: plotted.count, unplottedCount: unplotted)
            ZStack(alignment: .bottom) {
                NearbyStopsMapView(
                    stops: plotted,
                    vehicles: shownMarkers,
                    origin: origin,
                    originIsDevice: location.deviceOrigin != nil,
                    selectedStopId: $selectedStopId,
                    onVisibleRegion: { region in
                        Task { await loadVehiclesForVisibleRegion(region) }
                    }
                )
                .accessibilityLabel("Map of \(plotted.count) nearby stops, \(shownMarkers.count) vehicle markers")
                if let selected {
                    selectedStopCard(selected)
                        .padding()
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .animation(.easeInOut(duration: 0.2), value: selectedStopId)
            MapAttributionBar()
        }
    }

    private var vehicleStatusLine: some View {
        let text: String
        switch vehiclesPhase {
        case .notRequested, .loading:
            text = "Checking vehicle feed…"
        case .shown(let markers, let feedLabel, let sourceTimestamp):
            let visible = NearbyVehicleHonesty.filter(markers, routeId: selectedRouteId).count
            text =
                "\(visible) vehicle markers · Live (operator) GPS · \(feedLabel) · source \(sourceTimestamp ?? "time not reported")"
        case .withheld(let reason):
            text = reason
        case .unavailable(let offline):
            text =
                offline
                ? "Offline — vehicle positions unavailable; no vehicle markers shown."
                : "Vehicle positions unavailable; no vehicle markers shown."
        }
        return Text(text)
            .font(.caption)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal)
            .padding(.bottom, 4)
            .accessibilityLabel(text)
    }

    private func routeFilterRow(_ routeIds: [String]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) { // pragma: allowlist secret
            HStack(spacing: 8) {
                routeChip(title: "All routes", selected: selectedRouteId == nil) {
                    selectedRouteId = nil
                }
                ForEach(routeIds, id: \.self) { routeId in
                    let label = routeId.split(separator: "/").last.map(String.init) ?? routeId
                    let short = label.split(separator: ":").last.map(String.init) ?? label
                    routeChip(title: short, selected: selectedRouteId == routeId) {
                        selectedRouteId = selectedRouteId == routeId ? nil : routeId
                    }
                }
            }
            .padding(.horizontal)
        }
        .padding(.bottom, 4)
        .accessibilityLabel("Filter vehicle markers by route")
    }

    private func routeChip(title: String, selected: Bool, action: @escaping () -> Void) -> some View {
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

    @ViewBuilder
    private func mapNotices(plottedCount: Int, unplottedCount: Int) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            if plottedCount == 0 {
                Text("The API published no coordinates for these stops, so nothing is plotted. Use the list view.")
                    .foregroundStyle(.secondary)
            } else if unplottedCount > 0 {
                Text("\(unplottedCount) stop(s) have no published coordinates and appear only in the list.")
                    .foregroundStyle(.secondary)
            }
        }
        .font(.caption)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.bottom, unplottedCount == 0 && plottedCount > 0 ? 0 : 6)
        .accessibilityElement(children: .combine)
    }

    private func selectedStopCard(_ stop: NearbyStop) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .top, spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(stop.name)
                        .font(.headline)
                    DistanceLabel(meters: stop.distanceM)
                    Text(nearbyNextDepartureLabel(stop))
                        .font(.caption)
                    if let platform = nearbyPlatformLabel(stop) {
                        Text(platform)
                            .font(.caption)
                    }
                    Text("Stop position as published by the API. Departures show schedule or feed status.")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 8)
                favouriteButton(stop)
                Button {
                    selectedStopId = nil
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.title3)
                        .foregroundStyle(.secondary)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel("Close stop details")
            }
            NavigationLink(value: stop) {
                Label("Departures", systemImage: "clock")
                    .frame(maxWidth: .infinity)
                    .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
            }
            .buttonStyle(.borderedProminent)
            .tint(VoyneloColors.accent) // pragma: allowlist secret
            .accessibilityLabel("Departures for \(stop.name)")
        }
        .padding()
        .voyneloGlass( // pragma: allowlist secret
            in: RoundedRectangle(cornerRadius: 16, style: .continuous),
            interactive: true
        )
        .accessibilityElement(children: .contain)
    }

    private func stopList(_ stops: [NearbyStop]) -> some View {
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
                        Text(nearbyNextDepartureLabel(stop))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        if let platform = nearbyPlatformLabel(stop) {
                            Text(platform)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                    Spacer(minLength: 8)
                    favouriteButton(stop)
                }
                .padding(.vertical, 4)
            }
            .accessibilityLabel(
                [stop.name, "\(Int(stop.distanceM)) metres away", nearbyPlatformLabel(stop), nearbyNextDepartureLabel(stop)]
                    .compactMap { $0 }
                    .joined(separator: ", ")
            )
            .accessibilityHint("Opens departures")
            .accessibilityAction(
                named: favourites.contains(stop.id) ? "Remove from favourites" : "Add to favourites"
            ) {
                favourites.toggle(id: stop.id, name: stop.name)
            }
        }
        .listStyle(.plain)
    }

    private func favouriteButton(_ stop: NearbyStop) -> some View {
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

    // MARK: - Loading

    @MainActor
    private func refresh() async {
        phase = .loading
        selectedStopId = nil
        vehiclesPhase = .notRequested
        selectedRouteId = nil
        let queryOrigin = origin
        do {
            let fetch = try await ScheduleService.shared.nearbyStops(
                lat: queryOrigin.lat,
                lon: queryOrigin.lon,
                radiusM: Self.radiusM
            )
            let response = fetch.data
            if response.stops.isEmpty {
                phase = .empty(
                    title: "No stops nearby",
                    detail: "The API returned no stops within \(response.radiusM) m of \(queryOrigin.label)."
                )
            } else {
                phase = .content(
                    NearbyScheduleBoard(
                        stops: response.stops,
                        radiusM: response.radiusM,
                        source: fetch.source
                    )
                )
                if mode == .map {
                    await loadVehicles(
                        stops: response.stops,
                        radiusM: response.radiusM,
                        origin: queryOrigin
                    )
                }
            }
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            let message = error.localizedDescription
            let offlineHints = ["not connected", "network", "offline", "timed out", "could not connect"]
            if offlineHints.contains(where: { message.localizedCaseInsensitiveContains($0) }) {
                phase = .offline(message)
            } else {
                phase = .error(message)
            }
        }
    }

    @MainActor
    private func loadVehiclesIfNeeded() async {
        guard case .content(let board) = phase else { return }
        if case .notRequested = vehiclesPhase {
            await loadVehicles(stops: board.stops, radiusM: board.radiusM, origin: origin)
        }
    }

    @MainActor
    private func loadVehiclesForVisibleRegion(_ region: MKCoordinateRegion) async {
        guard case .content(let board) = phase else { return }
        let halfLat = region.span.latitudeDelta / 2
        let halfLon = region.span.longitudeDelta / 2
        guard
            let bbox = ViewportBbox.fromVisibleRegion(
                minLat: region.center.latitude - halfLat,
                minLon: region.center.longitude - halfLon,
                maxLat: region.center.latitude + halfLat,
                maxLon: region.center.longitude + halfLon
            )
        else {
            vehiclesPhase = .withheld(
                "Zoom in to load vehicles for this viewport. The API bbox span is capped at 5 degrees."
            )
            lastVehicleBbox = nil
            return
        }
        if bbox == lastVehicleBbox { return }
        lastVehicleBbox = bbox
        await loadVehicles(
            stops: board.stops,
            radiusM: board.radiusM,
            origin: origin,
            bbox: bbox,
            viewport: region
        )
    }

    @MainActor
    private func loadVehicles(
        stops: [NearbyStop],
        radiusM: Int,
        origin: DemoCoordinate,
        bbox: String? = nil,
        viewport: MKCoordinateRegion? = nil
    ) async {
        vehiclesPhase = .loading
        let queryBbox = bbox ?? ViewportBbox.around(lat: origin.lat, lon: origin.lon, radiusM: radiusM)
        lastVehicleBbox = queryBbox
        do {
            let response = try await RealtimeService.shared.vehiclePositionsInBbox(bbox: queryBbox)
            vehiclesPhase = NearbyVehicleHonesty.phase(
                response: response,
                stopProviderIds: stops.map(\.providerId),
                centerLat: origin.lat,
                centerLon: origin.lon,
                radiusM: radiusM,
                viewport: viewport
            )
        } catch let error as ApiClientError where error.isOffline {
            vehiclesPhase = .unavailable(offline: true)
            _ = error
        } catch {
            let message = error.localizedDescription
            let offlineHints = ["not connected", "network", "offline", "timed out", "could not connect"]
            vehiclesPhase = .unavailable(
                offline: offlineHints.contains { message.localizedCaseInsensitiveContains($0) }
            )
        }
    }
}

/// Always-visible Apple Maps / data attribution under the map.
struct MapAttributionBar: View {
    var body: some View {
        HStack(spacing: 6) {
            Text(MapStyleConfig.attribution)
                .lineLimit(2)
                .minimumScaleFactor(0.8)
            Spacer(minLength: 4)
            Link("Apple Maps", destination: MapStyleConfig.appleMapsURL)
                .fontWeight(.semibold)
                .accessibilityLabel("About Apple Maps")
        }
        .font(.caption2)
        .foregroundStyle(.secondary)
        .padding(.horizontal)
        .padding(.vertical, 6)
        .frame(maxWidth: .infinity)
        .voyneloBarMaterial() // pragma: allowlist secret
        .accessibilityElement(children: .contain)
        .accessibilityLabel(MapStyleConfig.attributionAccessibilityLabel)
    }
}
