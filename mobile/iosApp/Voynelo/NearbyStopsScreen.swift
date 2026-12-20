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
            case .map: return L10n.t("action_map")
            case .list: return L10n.t("action_list")
            }
        }
    }

    /// Matches shared NearbyQuery.DEFAULT_RADIUS_M so Android and iOS search the same distance.
    private static let radiusM = 2000

    @State private var phase: LoadPhase<NearbyScheduleBoard> = .loading
    @State private var mode: DisplayMode = .map
    @State private var selectedStopId: String?
    @State private var selectedVehicleId: String?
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
            .navigationTitle(L10n.t("tab_nearby"))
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
                    .accessibilityLabel(L10n.t("nearby_refresh"))
                }
            }
            .task { await refresh() }
            .onAppear {
                if !locationPermissionExplained {
                    showLocationExplanation = true
                }
            }
            .alert(L10n.t("location_optional_title"), isPresented: $showLocationExplanation) {
                Button(L10n.t("action_use_my_location")) {
                    locationPermissionExplained = true
                    location.requestOneShotLocation()
                }
                Button(L10n.t("action_not_now"), role: .cancel) {
                    locationPermissionExplained = true
                }
            } message: {
                Text(L10n.t("location_optional_body"))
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
        Picker(L10n.t("nearby_display_mode"), selection: $mode) {
            ForEach(DisplayMode.allCases) { mode in
                Text(mode.title)
                    .tag(mode)
                    .accessibilityLabel(mode == .map ? L10n.t("nearby_map_view") : L10n.t("nearby_list_view"))
            }
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
        .padding(.top, 8)
        .accessibilityLabel(L10n.t("nearby_display_mode_a11y"))
        .accessibilityHint(L10n.t("nearby_display_mode_hint"))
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
        .accessibilityLabel(location.deviceOrigin == nil ? L10n.t("action_use_my_location") : L10n.t("nearby_update_location"))
        .accessibilityHint(
            L10n.t("nearby_location_a11y")
        )
    }

    private var originCaption: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(L10n.t("nearby_query_origin"))
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(localizedKnownCopy(origin.label))
                .font(.subheadline)
            Text(String(format: "%.5f, %.5f · radius %d m", origin.lat, origin.lon, Self.radiusM))
                .font(.caption)
                .foregroundStyle(.secondary)
            if location.deviceOrigin == nil {
                Text(L10n.t("nearby_demo_pin_note"))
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
            Text(localizedKnownCopy(note))
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
    }

    @ViewBuilder
    private var locationNotice: some View {
        switch location.status {
        case .notRequested:
            Text(L10n.t("nearby_ios_optional"))
                .font(.caption2)
                .foregroundStyle(.secondary)
        case .requesting, .locating:
            Text(L10n.t("nearby_getting_fix"))
                .font(.caption2)
                .foregroundStyle(.secondary)
        case .located:
            HStack(spacing: 8) {
                Text(L10n.t("nearby_oneshot_note"))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                Spacer(minLength: 4)
                Button(L10n.t("nearby_use_demo_origin_short")) {
                    location.useDemoOrigin()
                }
                .font(.caption2.weight(.semibold))
                .accessibilityHint(L10n.t("nearby_demo_origin_hint"))
            }
        case .denied, .restricted:
            HStack(spacing: 8) {
                Text(
                    location.status == .denied
                        ? L10n.t("nearby_location_denied_ios")
                        : L10n.t("nearby_location_restricted")
                )
                .font(.caption2)
                .foregroundStyle(.orange)
                Spacer(minLength: 4)
                if location.status == .denied, let url = URL(string: UIApplication.openSettingsURLString) {
                    Button(L10n.t("settings_title_short")) { openURL(url) }
                        .font(.caption2.weight(.semibold))
                        .accessibilityLabel(L10n.t("nearby_open_settings"))
                }
            }
        case .failed(let message):
            Text(L10n.format("nearby_location_failed_detail", localizedKnownCopy(message)))
                .font(.caption2)
                .foregroundStyle(.orange)
        }
    }

    // MARK: - Content

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: L10n.t("loading_nearby"))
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
        let selectedVehicle = shownMarkers.first { $0.id == selectedVehicleId }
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
                    selectedVehicleId: $selectedVehicleId,
                    onVisibleRegion: { region in
                        Task { await loadVehiclesForVisibleRegion(region) }
                    }
                )
                .accessibilityLabel(L10n.format("nearby_ios_map_a11y", plotted.count, shownMarkers.count))
                if let selected {
                    selectedStopCard(selected)
                        .padding()
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                } else if let selectedVehicle {
                    selectedVehicleCard(selectedVehicle)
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
            text = L10n.t("nearby_checking_vehicles")
        case .shown(let markers, let feedLabel, let sourceTimestamp):
            let visible = NearbyVehicleHonesty.filter(markers, routeId: selectedRouteId).count
            text =
                L10n.format("nearby_vehicle_markers", visible, localizedKnownCopy(feedLabel), sourceTimestamp ?? L10n.t("time_not_reported"))
        case .withheld(let reason):
            text = localizedKnownCopy(reason)
        case .unavailable(let offline):
            text =
                offline
                ? L10n.t("nearby_vehicles_offline")
                : L10n.t("nearby_vehicles_unavailable")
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
                routeChip(title: L10n.t("all_routes"), selected: selectedRouteId == nil) {
                    selectedRouteId = nil
                }
                ForEach(routeIds, id: \.self) { routeId in
                    let shortNames: [String?] = {
                        if case .shown(let markers, _, _) = vehiclesPhase {
                            return markers.filter { $0.routeId == routeId }.map(\.routeShortName)
                        }
                        return []
                    }()
                    let short = publishedRouteFilterLabel(routeId: routeId, shortNames: shortNames)
                    routeChip(title: short, selected: selectedRouteId == routeId) {
                        selectedRouteId = selectedRouteId == routeId ? nil : routeId
                    }
                }
            }
            .padding(.horizontal)
        }
        .padding(.bottom, 4)
        .accessibilityLabel(L10n.t("vehicles_filter_markers"))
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
                Text(L10n.t("nearby_unplotted"))
                    .foregroundStyle(.secondary)
            } else if unplottedCount > 0 {
                Text(L10n.format("nearby_unmapped_ios", unplottedCount))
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
                    if let translated = publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName) {
                        Text(translated)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let code = publishedStopCodeLabel(stop.stopCode) {
                        Text(code)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text(stop.id)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                    if !stop.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        Text(L10n.format("label_external_id_value", stop.externalId))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                        Text(L10n.format("label_snapshot_value", snapshotId))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    DistanceLabel(meters: stop.distanceM)
                    if let shortName = stop.nextDeparture?.routeShortName, !shortName.isEmpty {
                        RouteBadge(label: shortName, color: stop.nextDeparture?.color, textColor: stop.nextDeparture?.textColor)
                    }
                    if let longName = nearbyRouteLongNameLabel(stop) {
                        Text(longName)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let agencyName = nearbyAgencyNameLabel(stop) {
                        Text(agencyName)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let agencyUrl = nearbyAgencyUrlLabel(stop) {
                        Text(L10n.format("agency_url_value", agencyUrl))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let agencyLang = nearbyAgencyLangLabel(stop) {
                        Text(L10n.format("agency_lang_value", agencyLang))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let tripName = nearbyTripShortNameLabel(stop) {
                        Text(tripName)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let tripId = stop.nextDeparture?.tripId.trimmingCharacters(in: .whitespacesAndNewlines), !tripId.isEmpty {
                        Text(L10n.format("trip_named", tripId))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let routeId = stop.nextDeparture?.routeId.trimmingCharacters(in: .whitespacesAndNewlines), !routeId.isEmpty {
                        Text(routeId)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let block = nearbyBlockIdLabel(stop) {
                        Text(block)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let timepoint = nearbyApproximateTimepointLabel(stop) {
                        Text(timepoint)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = nearbyWheelchairLabel(stop) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = nearbyBikesLabel(stop) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let pickup = publishedPickupLabel(stop.nextDeparture?.pickupType) {
                        Text(pickup)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let directionId = stop.nextDeparture?.directionId {
                        Text(L10n.format("route_direction", String(directionId)))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let stopHeadsign = publishedStopHeadsignLabel(stop.nextDeparture?.stopHeadsign) {
                        Text(stopHeadsign)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dropOff = publishedDropOffLabel(stop.nextDeparture?.dropOffType) {
                        Text(dropOff)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceExceptionLabel(stop.nextDeparture?.serviceException) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceDaysLabel(stop.nextDeparture?.serviceDays) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceDatesLabel(stop.nextDeparture?.serviceStartDate, stop.nextDeparture?.serviceEndDate) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dates = publishedServiceDateList(stop.nextDeparture?.addedServiceDates) {
                        Text(L10n.format("service_added_dates", dates))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dates = publishedServiceDateList(stop.nextDeparture?.removedServiceDates) {
                        Text(L10n.format("service_removed_dates", dates))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if stop.nextDeparture?.serviceExceptionsTruncated == true { // pragma: allowlist secret
                        Text(L10n.t("service_exceptions_truncated"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let arrival = publishedDistinctArrival(stop.nextDeparture?.arrivalTime, stop.nextDeparture?.departureTime) {
                        Text(L10n.format("arrival_differs", arrival))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text(nearbyNextDepartureLabel(stop))
                        .font(.caption)
                    if let caption = departureInstantCaption(plannedDepartureAt: stop.nextDeparture?.plannedDepartureAt, estimatedDepartureAt: stop.nextDeparture?.estimatedDepartureAt) {
                        Text(caption)
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                    if let source = stop.nextDeparture?.sourceTimestamp, !source.isEmpty {
                        Text(L10n.format("source_received", source, stop.nextDeparture?.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                    if let provenance = publishedProvenanceLabel(stop.nextDeparture?.provenance) {
                        Text(provenance)
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                    if let platform = nearbyPlatformLabel(stop) {
                        Text(platform)
                            .font(.caption)
                    }
                    if let timeZone = nearbyTimeZoneLabel(stop) {
                        Text(timeZone)
                            .font(.caption)
                    }
                    Text(L10n.t("nearby_stop_published"))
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
                .accessibilityLabel(L10n.t("nearby_close_details"))
            }
            NavigationLink(value: stop) {
                Label(L10n.t("departures_title"), systemImage: "clock")
                    .frame(maxWidth: .infinity)
                    .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
            }
            .buttonStyle(.borderedProminent)
            .tint(VoyneloColors.accent) // pragma: allowlist secret
            .accessibilityLabel(L10n.format("departures_for", stop.name))
            nextDepartureLinks(stop.nextDeparture)
        }
        .padding()
        .voyneloGlass( // pragma: allowlist secret
            in: RoundedRectangle(cornerRadius: 16, style: .continuous),
            interactive: true
        )
        .accessibilityElement(children: .contain)
    }

    private func selectedVehicleCard(_ vehicle: NearbyVehicleMarker) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(vehicle.label)
                .font(.headline)
            if let shortName = vehicle.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines), !shortName.isEmpty {
                Text(shortName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            Text(L10n.t("map_live_vehicle"))
                .font(.caption)
                .foregroundStyle(.secondary)
            let tripId = vehicle.tripId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            if !tripId.isEmpty {
                NavigationLink {
                    TripDetailScreen(tripId: tripId)
                } label: {
                    Text(L10n.t("plan_open_trip"))
                }
            }
            let routeId = vehicle.routeId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            if !routeId.isEmpty {
                let shortName = vehicle.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                NavigationLink {
                    RouteDetailScreen(routeId: routeId, titleHint: vehicle.routeShortName)
                } label: {
                    Text(L10n.format("trip_open_route_named", shortName.isEmpty ? routeId : shortName))
                }
            }
            Button(L10n.t("action_close")) {
                selectedVehicleId = nil
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .voyneloGlass( // pragma: allowlist secret
            in: RoundedRectangle(cornerRadius: 16, style: .continuous),
            interactive: true
        )
    }

    private func stopList(_ stops: [NearbyStop]) -> some View {
        List(stops) { stop in
            VStack(alignment: .leading, spacing: 4) {
            NavigationLink(value: stop) {
                HStack(alignment: .top, spacing: 12) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(stop.name)
                            .font(.headline)
                        if let translated = publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName) {
                            Text(translated)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let code = publishedStopCodeLabel(stop.stopCode) {
                            Text(code)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        Text(stop.id)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                        if !stop.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                            Text(L10n.format("label_external_id_value", stop.externalId))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                            Text(L10n.format("label_snapshot_value", snapshotId))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        DistanceLabel(meters: stop.distanceM)
                        if let shortName = stop.nextDeparture?.routeShortName, !shortName.isEmpty {
                            RouteBadge(label: shortName, color: stop.nextDeparture?.color, textColor: stop.nextDeparture?.textColor)
                        }
                        if let longName = nearbyRouteLongNameLabel(stop) {
                            Text(longName)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let agencyName = nearbyAgencyNameLabel(stop) {
                            Text(agencyName)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let agencyUrl = nearbyAgencyUrlLabel(stop) {
                            Text(L10n.format("agency_url_value", agencyUrl))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let agencyLang = nearbyAgencyLangLabel(stop) {
                            Text(L10n.format("agency_lang_value", agencyLang))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let tripName = nearbyTripShortNameLabel(stop) {
                            Text(tripName)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let tripId = stop.nextDeparture?.tripId.trimmingCharacters(in: .whitespacesAndNewlines), !tripId.isEmpty {
                            Text(L10n.format("trip_named", tripId))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let routeId = stop.nextDeparture?.routeId.trimmingCharacters(in: .whitespacesAndNewlines), !routeId.isEmpty {
                            Text(routeId)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let block = nearbyBlockIdLabel(stop) {
                            Text(block)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let timepoint = nearbyApproximateTimepointLabel(stop) {
                            Text(timepoint)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let label = nearbyWheelchairLabel(stop) {
                            Text(label)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let label = nearbyBikesLabel(stop) {
                            Text(label)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let pickup = publishedPickupLabel(stop.nextDeparture?.pickupType) {
                            Text(pickup)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let directionId = stop.nextDeparture?.directionId {
                            Text(L10n.format("route_direction", String(directionId)))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let stopHeadsign = publishedStopHeadsignLabel(stop.nextDeparture?.stopHeadsign) {
                            Text(stopHeadsign)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let dropOff = publishedDropOffLabel(stop.nextDeparture?.dropOffType) {
                            Text(dropOff)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let label = publishedServiceExceptionLabel(stop.nextDeparture?.serviceException) {
                            Text(label)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let label = publishedServiceDaysLabel(stop.nextDeparture?.serviceDays) {
                            Text(label)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let label = publishedServiceDatesLabel(stop.nextDeparture?.serviceStartDate, stop.nextDeparture?.serviceEndDate) {
                            Text(label)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let dates = publishedServiceDateList(stop.nextDeparture?.addedServiceDates) {
                            Text(L10n.format("service_added_dates", dates))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let dates = publishedServiceDateList(stop.nextDeparture?.removedServiceDates) {
                            Text(L10n.format("service_removed_dates", dates))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if stop.nextDeparture?.serviceExceptionsTruncated == true { // pragma: allowlist secret
                            Text(L10n.t("service_exceptions_truncated"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let arrival = publishedDistinctArrival(stop.nextDeparture?.arrivalTime, stop.nextDeparture?.departureTime) {
                            Text(L10n.format("arrival_differs", arrival))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        Text(nearbyNextDepartureLabel(stop))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        if let caption = departureInstantCaption(plannedDepartureAt: stop.nextDeparture?.plannedDepartureAt, estimatedDepartureAt: stop.nextDeparture?.estimatedDepartureAt) {
                            Text(caption)
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                        if let source = stop.nextDeparture?.sourceTimestamp, !source.isEmpty {
                            Text(L10n.format("source_received", source, stop.nextDeparture?.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                        if let provenance = publishedProvenanceLabel(stop.nextDeparture?.provenance) {
                            Text(provenance)
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                        if let platform = nearbyPlatformLabel(stop) {
                            Text(platform)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if let timeZone = nearbyTimeZoneLabel(stop) {
                            Text(timeZone)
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
                [
                    stop.name,
                    publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName),
                    publishedStopCodeLabel(stop.stopCode),
                    stop.id,
                    stop.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : L10n.format("label_external_id_value", stop.externalId),
                    {
                        let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                        return snapshotId.isEmpty ? nil : L10n.format("label_snapshot_value", snapshotId)
                    }(),
                    L10n.format("nearby_metres_away", Int(stop.distanceM)),
                    nearbyTimeZoneLabel(stop),
                    nearbyPlatformLabel(stop),
                    nearbyRouteLongNameLabel(stop),
                    nearbyAgencyNameLabel(stop),
                    nearbyAgencyUrlLabel(stop).map { L10n.format("agency_url_value", $0) },
                    nearbyAgencyLangLabel(stop).map { L10n.format("agency_lang_value", $0) },
                    nearbyTripShortNameLabel(stop),
                    stop.nextDeparture.flatMap { next in
                        let tripId = next.tripId.trimmingCharacters(in: .whitespacesAndNewlines)
                        return tripId.isEmpty ? nil : L10n.format("trip_named", tripId)
                    },
                    stop.nextDeparture.flatMap { next in
                        let routeId = next.routeId.trimmingCharacters(in: .whitespacesAndNewlines)
                        return routeId.isEmpty ? nil : routeId
                    },
                    nearbyBlockIdLabel(stop),
                    nearbyApproximateTimepointLabel(stop),
                    nearbyWheelchairLabel(stop),
                    nearbyBikesLabel(stop),
                    publishedServiceExceptionLabel(stop.nextDeparture?.serviceException),
                    publishedServiceDaysLabel(stop.nextDeparture?.serviceDays),
                    publishedServiceDatesLabel(stop.nextDeparture?.serviceStartDate, stop.nextDeparture?.serviceEndDate),
                    publishedServiceDateList(stop.nextDeparture?.addedServiceDates).map { L10n.format("service_added_dates", $0) },
                    publishedServiceDateList(stop.nextDeparture?.removedServiceDates).map { L10n.format("service_removed_dates", $0) },
                    stop.nextDeparture?.serviceExceptionsTruncated == true ? L10n.t("service_exceptions_truncated") : nil, // pragma: allowlist secret
                    publishedPickupLabel(stop.nextDeparture?.pickupType),
                    stop.nextDeparture?.directionId.map { L10n.format("route_direction", String($0)) },
                    publishedStopHeadsignLabel(stop.nextDeparture?.stopHeadsign),
                    publishedDropOffLabel(stop.nextDeparture?.dropOffType),
                    publishedDistinctArrival(stop.nextDeparture?.arrivalTime, stop.nextDeparture?.departureTime).map { L10n.format("arrival_differs", $0) },
                    nearbyNextDepartureLabel(stop),
                    departureInstantCaption(plannedDepartureAt: stop.nextDeparture?.plannedDepartureAt, estimatedDepartureAt: stop.nextDeparture?.estimatedDepartureAt),
                    stop.nextDeparture?.sourceTimestamp.flatMap { $0.isEmpty ? nil : L10n.format("source_received", $0, stop.nextDeparture?.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")) },
                    publishedProvenanceLabel(stop.nextDeparture?.provenance),
                ]
                    .compactMap { $0 }
                    .joined(separator: ", ")
            )
            .accessibilityHint(L10n.t("open_stop_details"))
            .accessibilityAction(
                named: favourites.contains(stop.id) ? L10n.t("remove_from_favourites") : L10n.t("add_to_favourites")
            ) {
                favourites.toggle(id: stop.id, name: stop.name)
            }
            nextDepartureLinks(stop.nextDeparture)
            }
        }
        .listStyle(.plain)
    }

    @ViewBuilder
    private func nextDepartureLinks(_ next: NearbyNextDeparture?) -> some View {
        if let next {
            let tripId = next.tripId.trimmingCharacters(in: .whitespacesAndNewlines)
            let routeId = next.routeId.trimmingCharacters(in: .whitespacesAndNewlines)
            let serviceDate = next.serviceDate.trimmingCharacters(in: .whitespacesAndNewlines)
            if !tripId.isEmpty {
                NavigationLink {
                    TripDetailScreen(tripId: tripId, serviceDate: serviceDate.isEmpty ? nil : serviceDate)
                } label: {
                    Text(L10n.t("plan_open_trip"))
                }
            }
            if !routeId.isEmpty {
                let shortName = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                NavigationLink {
                    RouteDetailScreen(routeId: routeId, titleHint: next.routeShortName, serviceDate: serviceDate.isEmpty ? nil : serviceDate)
                } label: {
                    Text(L10n.format("trip_open_route_named", shortName.isEmpty ? routeId : shortName))
                }
            }
        }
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
                ? L10n.format("remove_named_favourite", stop.name)
                : L10n.format("add_named_favourite", stop.name)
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
                    title: L10n.t("no_stops_nearby"),
                    detail: L10n.format("nearby_ios_empty_body", response.radiusM, queryOrigin.label)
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
                L10n.t("vehicles_bbox_zoom")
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
            Link(L10n.t("apple_maps"), destination: MapStyleConfig.appleMapsURL)
                .fontWeight(.semibold)
                .accessibilityLabel(L10n.t("settings_about_apple_maps"))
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
