import MapKit
import SwiftUI

/// Live vehicle positions — GPS rows only. Missing coordinates mean no row/marker (never invented).
struct VehiclesScreen: View {
    enum DisplayMode: String, CaseIterable, Identifiable {
        case list
        case map

        var id: String { rawValue }

        var title: String {
            switch self {
            case .list: return L10n.t("action_list")
            case .map: return L10n.t("action_map")
            }
        }
    }

    @State private var phase: LoadPhase<VehiclePositionsResponse> = .loading
    @State private var selectedRouteId: String?
    @State private var selectedVehicleId: String?
    @State private var mode: DisplayMode = .list
    @State private var lastVehicleBbox: String?
    @State private var viewportNote: String?

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            feedCaption
            modePicker
            content
        }
        .navigationTitle(L10n.t("live_vehicles"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel(L10n.t("vehicles_refresh_ios"))
            }
        }
        .task { await refresh() }
    }

    private var modePicker: some View {
        Picker(L10n.t("nearby_display_mode"), selection: $mode) {
            ForEach(DisplayMode.allCases) { item in
                Text(item.title).tag(item)
            }
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
        .padding(.bottom, 8)
        .accessibilityLabel(mode == .map ? L10n.t("nearby_map_view") : L10n.t("nearby_list_view"))
    }

    private var loadedVehicleResponse: VehiclePositionsResponse? {
        if case .content(let response) = phase { return response }
        return nil
    }

    private var vehicleFeedTitle: String {
        guard let response = loadedVehicleResponse else { return L10n.t("vehicle_feed") }
        if response.providerId.hasPrefix("xx-") {
            return L10n.t("vehicles_synthetic_feed")
        }
        return L10n.t("vehicles_loaded_feed")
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
                Text(L10n.t("vehicles_feed_note"))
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
            LoadingView(message: L10n.t("loading_vehicles_ios"))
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
            if mode == .map {
                vehicleMap(response)
            } else {
                vehicleList(response)
            }
        }
    }

    private func vehicleMap(_ response: VehiclePositionsResponse) -> some View {
        let freshness = ObservationFreshness(raw: response.freshness)
        let gpsVehicles = response.vehicles.filter(\.hasGps).filter { vehicle in
            freshness != .stale && ObservationFreshness(raw: vehicle.freshness) == .liveOperator
        }
        let routeIds = Array(
            Set(gpsVehicles.compactMap { $0.routeId?.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty })
        ).sorted()
        let visibleVehicles = gpsVehicles.filter { vehicle in
            vehicleRouteMatches(vehicle.routeId, selectedRouteId)
        }
        return VStack(spacing: 0) {
            if let viewportNote {
                Text(viewportNote)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .padding(.horizontal)
                    .padding(.vertical, 8)
            } else if freshness == .stale {
                StaleBannerView(freshness: freshness)
                    .padding(.horizontal)
            } else if visibleVehicles.isEmpty {
                Text(L10n.t("vehicles_none_viewport"))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .padding(.horizontal)
                    .padding(.vertical, 8)
            }
            if !routeIds.isEmpty {
                routeFilterRow(routeIds, gpsVehicles: gpsVehicles)
            }
            ZStack(alignment: .bottom) {
                VehiclesLiveMapView(
                    vehicles: visibleVehicles,
                    origin: ApiEnvironment.demoOrigin,
                    selectedVehicleId: $selectedVehicleId,
                    onVisibleRegion: { region in
                        Task { await loadVehiclesForVisibleRegion(region) }
                    }
                )
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .accessibilityLabel(L10n.format("vehicle_map_a11y_ios", visibleVehicles.count))
                if let selected = visibleVehicles.first(where: { $0.entityId == selectedVehicleId }) {
                    selectedVehicleCard(selected) {
                        selectedVehicleId = nil
                    }
                    .padding()
                }
            }
            MapAttributionBar()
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
                            vehicleRouteChip(title: L10n.t("all_routes"), selected: selectedRouteId == nil) {
                                selectedRouteId = nil
                            }
                            ForEach(routeIds, id: \.self) { routeId in
                                let short = publishedRouteFilterLabel(
                                    routeId: routeId,
                                    shortNames: gpsVehicles.filter { $0.routeId == routeId }.map(\.routeShortName)
                                )
                                vehicleRouteChip(title: short, selected: selectedRouteId == routeId) {
                                    selectedRouteId = selectedRouteId == routeId ? nil : routeId
                                }
                            }
                        }
                    }
                    .accessibilityLabel(L10n.t("vehicles_filter_route"))
                }
            }
            Section {
                HStack {
                    Text(L10n.t("board_freshness"))
                    Spacer()
                    FreshnessBadge(freshness: freshness)
                }
                .accessibilityElement(children: .combine)
                if let source = response.sourceTimestamp {
                    labeledRow(L10n.t("source_timestamp"), source)
                }
                if let received = response.receivedAt {
                    labeledRow(L10n.t("received_at"), received)
                }
                StaleBannerView(freshness: freshness)
            }
            if let notes = response.notes, !notes.isEmpty {
                Section(L10n.t("notes")) {
                    ForEach(notes, id: \.self) { note in
                        Text(localizedKnownCopy(note))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            Section {
                if visibleVehicles.isEmpty {
                    Text(
                        freshness == .stale
                            ? L10n.t("vehicles_stale_no_markers")
                            : gpsVehicles.isEmpty
                                ? L10n.t("vehicles_none_gps")
                                : L10n.t("vehicles_none_route")
                    )
                    .font(.body)
                    .foregroundStyle(.secondary)
                } else {
                    ForEach(visibleVehicles) { vehicle in
                        VStack(alignment: .leading, spacing: 4) {
                            VehicleRow(vehicle: vehicle)
                            vehicleLinks(vehicle)
                        }
                    }
                }
            } header: {
                Text(L10n.format("vehicles_gps_positions", visibleVehicles.count))
            }
        }
        .listStyle(.insetGrouped)
    }

    private func routeFilterRow(_ routeIds: [String], gpsVehicles: [VehiclePosition]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) { // pragma: allowlist secret
            HStack(spacing: 8) {
                vehicleRouteChip(title: L10n.t("all_routes"), selected: selectedRouteId == nil) {
                    selectedRouteId = nil
                }
                ForEach(routeIds, id: \.self) { routeId in
                    let short = publishedRouteFilterLabel(
                        routeId: routeId,
                        shortNames: gpsVehicles.filter { $0.routeId == routeId }.map(\.routeShortName)
                    )
                    vehicleRouteChip(title: short, selected: selectedRouteId == routeId) {
                        selectedRouteId = selectedRouteId == routeId ? nil : routeId
                    }
                }
            }
            .padding(.horizontal)
        }
        .accessibilityLabel(L10n.t("vehicles_filter_route"))
        .padding(.vertical, 4)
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
        .accessibilityLabel(L10n.format("labelled_value_a11y", title, value))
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
    private func refresh(bbox: String? = nil) async {
        if bbox == nil {
            phase = .loading
            selectedRouteId = nil
        }
        let queryBbox = bbox ?? lastVehicleBbox
        do {
            let response = try await RealtimeService.shared.resolvedVehiclePositions(bbox: queryBbox)
            lastVehicleBbox = queryBbox ?? ViewportBbox.around(
                lat: ApiEnvironment.demoOrigin.lat,
                lon: ApiEnvironment.demoOrigin.lon,
                radiusM: 4000
            )
            viewportNote = nil
            phase = .content(response)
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

    @MainActor
    private func loadVehiclesForVisibleRegion(_ region: MKCoordinateRegion) async {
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
            viewportNote = L10n.t("vehicles_bbox_zoom")
            lastVehicleBbox = nil
            if case .content(let response) = phase {
                phase = .content(
                    VehiclePositionsResponse(
                        providerId: response.providerId,
                        feedId: response.feedId,
                        freshness: response.freshness,
                        sourceTimestamp: response.sourceTimestamp,
                        receivedAt: response.receivedAt,
                        vehicles: [],
                        notes: response.notes
                    )
                )
            }
            return
        }
        if bbox == lastVehicleBbox { return }
        lastVehicleBbox = bbox
        await refresh(bbox: bbox)
    }
}

private struct VehiclesLiveMapView: View {
    let vehicles: [VehiclePosition]
    let origin: DemoCoordinate
    @Binding var selectedVehicleId: String?
    var onVisibleRegion: ((MKCoordinateRegion) -> Void)? = nil

    @State private var position: MapCameraPosition = .automatic

    var body: some View {
        Map(position: $position, selection: $selectedVehicleId) {
            ForEach(vehicles.filter(\.hasGps)) { vehicle in
                Annotation(
                    vehicle.vehicleLabel ?? vehicle.vehicleId ?? vehicle.entityId,
                    coordinate: CLLocationCoordinate2D(latitude: vehicle.lat, longitude: vehicle.lon),
                    anchor: .center
                ) {
                    Image(systemName: "bus.fill")
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                        .padding(6)
                        .background(VoyneloColors.accent, in: Circle()) // pragma: allowlist secret
                        .accessibilityHidden(true)
                }
                .tag(vehicle.entityId)
            }
        }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
        .mapControls {
            MapCompass()
            MapScaleView()
        }
        .onAppear { frameCamera() }
        .onMapCameraChange(frequency: .onEnd) { context in
            onVisibleRegion?(context.region)
        }
    }

    private func frameCamera() {
        let region = MKCoordinateRegion(
            center: CLLocationCoordinate2D(latitude: origin.lat, longitude: origin.lon),
            span: MKCoordinateSpan(latitudeDelta: 0.04, longitudeDelta: 0.04)
        )
        position = .region(region)
    }
}

private func selectedVehicleCard(_ vehicle: VehiclePosition, onClose: @escaping () -> Void) -> some View {
    VStack(alignment: .leading, spacing: 8) {
        Text(vehicle.vehicleLabel ?? vehicle.vehicleId ?? vehicle.entityId)
            .font(.headline)
        if let shortName = vehicle.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines), !shortName.isEmpty {
            Text(shortName)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let source = vehicle.sourceTimestamp, !source.isEmpty {
            Text(L10n.format("observed_at", source))
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        vehicleLinks(vehicle)
        Button(L10n.t("action_close"), action: onClose)
    }
    .padding()
    .frame(maxWidth: .infinity, alignment: .leading)
}

@ViewBuilder
private func vehicleLinks(_ vehicle: VehiclePosition) -> some View {
    let tripId = vehicle.tripId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let routeId = vehicle.routeId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if !tripId.isEmpty {
        NavigationLink {
            TripDetailScreen(tripId: tripId)
        } label: {
            Text(L10n.t("plan_open_trip"))
        }
    }
    if !routeId.isEmpty {
        let shortName = vehicle.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        NavigationLink {
            RouteDetailScreen(routeId: routeId, titleHint: vehicle.routeShortName)
        } label: {
            Text(L10n.format("trip_open_route_named", shortName.isEmpty ? routeId : shortName))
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
                if let shortName = vehicle.routeShortName, !shortName.isEmpty {
                    RouteBadge(label: shortName, color: vehicle.color, textColor: vehicle.textColor)
                }
                if !publishedRoute.isEmpty {
                    Text(publishedRoute)
                        .font(.caption)
                }
                if let longName = publishedRouteLongName(vehicle.routeLongName) {
                    Text(longName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let tripName = publishedTripShortName(vehicle.tripShortName) {
                    Text(tripName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let agencyName = publishedAgencyName(vehicle.agencyName) {
                    Text(agencyName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let agencyUrl = publishedAgencyUrl(vehicle.agencyUrl) {
                    Text(L10n.format("agency_url_value", agencyUrl))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let agencyLang = publishedAgencyLang(vehicle.agencyLang) {
                    Text(L10n.format("agency_lang_value", agencyLang))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let timeZone = vehicle.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                    Text(L10n.format("timezone_value", timeZone))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let routeId = vehicle.routeId, !routeId.isEmpty {
                    Label(L10n.format("route_named", routeId), systemImage: "point.topleft.down.to.point.bottomright.curvepath")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                        .labelStyle(.titleAndIcon)
                }
                if let provenance = publishedProvenanceLabel(vehicle.provenance) {
                    Text(provenance)
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                if let status = publishedVehicleStatusLabel(vehicle.currentStatus) {
                    Text(status)
                        .font(.caption)
                }
                if let source = vehicle.sourceTimestamp {
                    Text(L10n.format("observed_at", source))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(accessibilitySummary)
    }

    private var publishedRoute: String {
        [vehicle.routeShortName, publishedModeLabel(vehicle.mode), vehicle.headsign]
            .compactMap { $0?.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
            .joined(separator: " · ")
    }

    private var title: String {
        if let label = vehicle.vehicleLabel, !label.isEmpty {
            return L10n.format("vehicle_named", label)
        }
        if let id = vehicle.vehicleId, !id.isEmpty {
            return id
        }
        return vehicle.entityId
    }

    private var accessibilitySummary: String {
        var parts = [title, String(format: "latitude %.5f longitude %.5f", vehicle.lat, vehicle.lon)]
        if let route = vehicle.routeShortName, !route.isEmpty { parts.append(route) }
        if let mode = publishedModeLabel(vehicle.mode) { parts.append(mode) }
        if let headsign = vehicle.headsign, !headsign.isEmpty { parts.append(headsign) }
        if let longName = publishedRouteLongName(vehicle.routeLongName) { parts.append(longName) }
        if let tripName = publishedTripShortName(vehicle.tripShortName) { parts.append(tripName) }
        if let agencyName = publishedAgencyName(vehicle.agencyName) { parts.append(agencyName) }
        if let timeZone = vehicle.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
            parts.append(L10n.format("timezone_value", timeZone))
        }
        if let agencyUrl = publishedAgencyUrl(vehicle.agencyUrl) {
            parts.append(L10n.format("agency_url_value", agencyUrl))
        }
        if let agencyLang = publishedAgencyLang(vehicle.agencyLang) {
            parts.append(L10n.format("agency_lang_value", agencyLang))
        }
        if let routeId = vehicle.routeId { parts.append("route \(routeId)") }
        if let status = publishedVehicleStatusLabel(vehicle.currentStatus) { parts.append(status) }
        if let provenance = publishedProvenanceLabel(vehicle.provenance) { parts.append(provenance) }
        if let source = vehicle.sourceTimestamp, !source.isEmpty {
            parts.append(L10n.format("observed_at", source))
        }
        parts.append(ObservationFreshness(raw: vehicle.freshness).accessibilityLabel)
        return parts.joined(separator: ", ")
    }
}
