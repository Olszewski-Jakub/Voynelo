import SwiftUI

struct StopDetailScreen: View {
    let stopId: String
    var stopName: String? = nil
    var serviceDate: String? = nil

    @State private var phase: LoadPhase<StopDetailResponse> = .loading
    @State private var favourites = DeviceFavouritesStore.shared
    @State private var loadingMoreRoutes = false // pragma: allowlist secret
    @State private var stopSource: ScheduleProvenance = .network
    @State private var stopFetchedAtEpochMs: Int64 = 0
    @State private var nextDeparture: SearchStopNext? = nil
    @State private var nextDepartureDate: String? = nil
    @State private var boardDepartures: [ScheduledDeparture] = []
    @State private var boardComplete = true // pragma: allowlist secret

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            content
        }
        .navigationTitle(stopName ?? L10n.t("stop_title"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel(L10n.t("stop_refresh"))
            }
        }
        .task { await refresh() }
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: L10n.t("loading_stop"))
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
                    if stopSource.isFromCache {
                        ScheduleProvenanceBannerView(source: stopSource, surface: .stop)
                        Text(cachedStopTimestampLabel(fetchedAtEpochMs: stopFetchedAtEpochMs, timeZone: stop.timeZone))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text(stop.name)
                        .font(.title2.weight(.semibold))
                        .accessibilityAddTraits(.isHeader)
                    if let translated = publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName) {
                        Text(translated)
                            .font(.body)
                    }
                    labeled(L10n.t("label_canonical_id"), stop.id)
                    if !stop.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_external_id"), stop.externalId)
                    }
                    if !stop.providerId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_provider"), stop.providerId)
                    }
                    if !stop.feedId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_feed"), stop.feedId)
                    }
                    if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                        labeled(L10n.t("label_snapshot"), snapshotId)
                    }
                    if let code = stop.stopCode, !code.isEmpty {
                        labeled(L10n.t("label_stop_code"), code)
                    }
                    if let description = stop.description, !description.isEmpty {
                        Text(description)
                            .font(.body)
                    }
                    labeled(L10n.t("label_location_type"), locationTypeLabel(stop.locationType))
                    if let parent = stop.parentStation, !parent.isEmpty {
                        labeled(L10n.t("label_parent_station"), parent)
                    }
                    if let coordinate = publishedStopCoordinate(stop.lat, stop.lon) {
                        labeled(L10n.t("label_coordinates"), "\(coordinate.0), \(coordinate.1)")
                        StopLocationMap(name: stop.name, lat: coordinate.0, lon: coordinate.1)
                        Text(L10n.t("stop_map_note"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    } else {
                        Text(L10n.t("stop_coords_missing"))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                    if let timeZone = stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                        labeled(L10n.t("label_timezone"), timeZone)
                    }
                    if let platform = stop.platformCode?.trimmingCharacters(in: .whitespacesAndNewlines), !platform.isEmpty {
                        labeled(L10n.t("label_platform"), platform)
                    } else {
                        Text(L10n.t("stop_platform_missing"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let coordinate = publishedStopCoordinate(stop.lat, stop.lon) {
                        Button(favourites.containsDestination(stop.id) ? L10n.t("stop_remove_destination") : L10n.t("stop_save_destination")) {
                            favourites.toggleDestination(
                                id: stop.id,
                                name: stop.name,
                                stopId: stop.id,
                                lat: coordinate.0,
                                lon: coordinate.1
                            )
                        }
                        .accessibilityLabel(
                            favourites.containsDestination(stop.id)
                                ? L10n.format("remove_destination_named", stop.name)
                                : L10n.format("save_destination_named", stop.name)
                        )
                    }
                    if let nextLine = stopDepartureLine(nextDeparture, serviceDate: nextDepartureDate) {
                        Text(nextLine)
                            .font(.subheadline)
                    }
                    if let tripId = searchNextTripIdLabel(nextDeparture) {
                        Text(tripId)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let routeId = searchNextRouteIdLabel(nextDeparture) {
                        Text(routeId)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let planned = searchNextOvernightPlanned(nextDeparture) {
                        Text(L10n.format("planned_named", planned))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    NavigationLink {
                        StopDeparturesScreen(stopId: stop.id, stopName: stop.name, serviceDate: serviceDate)
                    } label: {
                        Text(L10n.t("departure_board"))
                    }
                    .accessibilityLabel(L10n.format("open_departure_board", stop.name))

                    Text(L10n.t("routes_serving_stop"))
                        .font(.headline)
                        .padding(.top, 8)
                        .accessibilityAddTraits(.isHeader)
                    if stop.routes.isEmpty {
                        Text(L10n.t("no_routes_at_stop"))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    } else {
                        ForEach(stop.routes) { route in
                            NavigationLink {
                                RouteDetailScreen(
                                    routeId: route.id,
                                    titleHint: route.shortName ?? route.longName,
                                    serviceDate: serviceDate
                                )
                            } label: {
                                VStack(alignment: .leading, spacing: 2) {
                                    RouteBadge(label: route.shortName ?? route.longName ?? route.id, color: route.color, textColor: route.textColor)
                                    Text(routeTitle(route))
                                        .font(.body.weight(.semibold))
                                    let routeDeparture = boardDepartures.first { $0.routeId == route.id }
                                    if let nextLine = stopRouteDepartureLine(
                                        nextDeparture,
                                        departure: routeDeparture,
                                        serviceDate: nextDepartureDate,
                                        boardComplete: boardComplete
                                    ) {
                                        Text(nextLine)
                                            .font(.subheadline)
                                    }
                                    if let tripId = routeDeparture?.tripId.trimmingCharacters(in: .whitespacesAndNewlines), !tripId.isEmpty {
                                        Text(L10n.format("trip_named", tripId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let planned = publishedOvernightPlanned(routeDeparture?.departureTime, routeDeparture?.plannedDepartureAt) {
                                        Text(L10n.format("planned_named", planned))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    Text(publishedModeLabel(route.mode) ?? L10n.t("mode_unknown"))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                    if let agencyName = publishedAgencyName(route.agencyName) {
                                        Text(agencyName)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyUrl = publishedAgencyUrl(route.agencyUrl) {
                                        Text(L10n.format("agency_url_value", agencyUrl))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyLang = publishedAgencyLang(route.agencyLang) {
                                        Text(L10n.format("agency_lang_value", agencyLang))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timeZone = route.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                                        Text(L10n.format("timezone_value", timeZone))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    Text(route.id)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                    if let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                                        Text(L10n.format("label_external_id_value", externalId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let providerId = route.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
                                        Text(L10n.format("label_provider_value", providerId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let feedId = route.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
                                        Text(L10n.format("label_feed_value", feedId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                            }
                            .accessibilityLabel(servingRouteAccessibilityLabel(route))
                        }
                    }
                    if stop.routesTruncated == true {
                        Text(L10n.t("routes_truncated"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Button(L10n.t("stop_routes_load_more")) {
                            Task { await loadMoreRoutes(current: stop) }
                        }
                        .disabled(loadingMoreRoutes)
                    }
                    Text(L10n.t("schedule_snapshot_no_tracking"))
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
        .accessibilityLabel(L10n.format("labelled_value_a11y", title, value))
    }

    private func servingRouteAccessibilityLabel(_ route: StopRouteHit) -> String {
        let departure = boardDepartures.first { $0.routeId == route.id }
        var parts: [String] = [
            L10n.format("search_route_mode_a11y", routeTitle(route), publishedModeLabel(route.mode) ?? L10n.t("mode_unknown_lower")),
        ]
        if let nextLine = stopRouteDepartureLine(
            nextDeparture,
            departure: departure,
            serviceDate: nextDepartureDate,
            boardComplete: boardComplete
        ) {
            parts.append(nextLine)
        }
        if let tripId = departure?.tripId.trimmingCharacters(in: .whitespacesAndNewlines), !tripId.isEmpty {
            parts.append(L10n.format("trip_named", tripId))
        }
        if let planned = publishedOvernightPlanned(departure?.departureTime, departure?.plannedDepartureAt) {
            parts.append(L10n.format("planned_named", planned))
        }
        if let agencyName = publishedAgencyName(route.agencyName) { parts.append(agencyName) }
        if let agencyUrl = publishedAgencyUrl(route.agencyUrl) { parts.append(L10n.format("agency_url_value", agencyUrl)) }
        if let agencyLang = publishedAgencyLang(route.agencyLang) { parts.append(L10n.format("agency_lang_value", agencyLang)) }
        if let timeZone = route.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
            parts.append(L10n.format("timezone_value", timeZone))
        }
        parts.append(route.id)
        if let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
            parts.append(L10n.format("label_external_id_value", externalId))
        }
        if let providerId = route.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
            parts.append(L10n.format("label_provider_value", providerId))
        }
        if let feedId = route.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
            parts.append(L10n.format("label_feed_value", feedId))
        }
        return parts.joined(separator: ". ")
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
        case 0: return L10n.t("stop_title")
        case 1: return L10n.t("stop_type_station")
        case 2: return L10n.t("stop_type_entrance")
        case 3: return L10n.t("stop_type_node")
        case 4: return L10n.t("stop_type_boarding")
        default: return L10n.format("stop_type_other", locationType)
        }
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        stopSource = .network
        stopFetchedAtEpochMs = 0
        nextDeparture = .loading
        nextDepartureDate = serviceDate.flatMap { isAgencyServiceDate($0) ? $0 : nil }
        boardDepartures = []
        do {
            let fetch = try await ScheduleService.shared.stopDetail(stopId: stopId)
            loadingMoreRoutes = false // pragma: allowlist secret
            stopSource = fetch.source
            stopFetchedAtEpochMs = fetch.fetchedAtEpochMs
            phase = .content(fetch.data)
            await loadNextDeparture()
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
    private func loadNextDeparture() async {
        do {
            let dated = serviceDate.flatMap { isAgencyServiceDate($0) ? $0 : nil }
            nextDepartureDate = dated
            let fetch = try await ScheduleService.shared.stopDepartures(stopId: stopId, serviceDate: dated)
            let board = fetch.data
            let zone = TimeZone(identifier: board.timeZone ?? "") ?? TimeZone(secondsFromGMT: 0)!
            var calendar = Calendar(identifier: .gregorian)
            calendar.timeZone = zone
            let parts = calendar.dateComponents([.year, .month, .day], from: Date())
            let today = String(format: "%04d-%02d-%02d", parts.year ?? 0, parts.month ?? 0, parts.day ?? 0)
            let openedToday = dated != nil && board.serviceDate == today
            let rows = openedToday ? remainingDeparturesBoard(board).departures : board.departures
            nextDepartureDate = openedToday ? nil : dated
            boardDepartures = rows
            boardComplete = board.departures.count < 200
            nextDeparture = .ready(
                rows.first,
                fromCache: fetch.source == .cache || fetch.source == .stale,
                fetchedAtEpochMs: fetch.fetchedAtEpochMs,
                timeZone: fetch.data.timeZone
            )
        } catch {
            boardDepartures = []
            boardComplete = true // pragma: allowlist secret
            nextDeparture = .unavailable
        }
    }

    @MainActor
    private func loadMoreRoutes(current: StopDetailResponse) async {
        guard current.routesTruncated == true, !loadingMoreRoutes, current.routes.count < 10_000 else { return }
        loadingMoreRoutes = true
        defer { loadingMoreRoutes = false } // pragma: allowlist secret
        do {
            let page = try await ScheduleService.shared.stopDetail(stopId: stopId, routeOffset: current.routes.count)
            noteStopPage(page)
            var seen = Set(current.routes.map(\.id))
            var merged = current.routes
            for route in page.data.routes where seen.insert(route.id).inserted {
                merged.append(route)
            }
            phase = .content(
                StopDetailResponse(
                    id: current.id,
                    externalId: current.externalId,
                    name: current.name,
                    stopCode: current.stopCode,
                    platformCode: current.platformCode,
                    description: current.description,
                    lat: current.lat,
                    lon: current.lon,
                    locationType: current.locationType,
                    parentStation: current.parentStation,
                    providerId: current.providerId,
                    feedId: current.feedId,
                    timeZone: current.timeZone,
                    translatedStopName: current.translatedStopName,
                    snapshotId: current.snapshotId,
                    routes: merged,
                    routesTruncated: page.data.routesTruncated == true && merged.count < 10_000
                )
            )
        } catch {
            // Keep the routes already shown. The truncated note stays so the next page can be retried.
        }
    }

    @MainActor
    private func noteStopPage(_ page: ScheduleFetchEnvelope<StopDetailResponse>) {
        guard page.source.isFromCache else { return }
        if page.source == .stale {
            stopSource = .stale
        } else if stopSource == .network {
            stopSource = .cache
        }
        if stopFetchedAtEpochMs <= 0 {
            stopFetchedAtEpochMs = page.fetchedAtEpochMs
        }
    }
}
