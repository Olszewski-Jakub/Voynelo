import SwiftUI

private struct FavouriteStopBoard {
    var loading: Bool = true
    var unavailable: Bool = false // pragma: allowlist secret
    var next: ScheduledDeparture?
    var fromCache: Bool = false // pragma: allowlist secret
    var scheduleCacheStale: Bool = false // pragma: allowlist secret
    var fetchedAtEpochMs: Int64 = 0
    var timeZone: String?
    var platformCode: String? = nil
    var stopCode: String? = nil
    var translatedStopName: String? = nil
}

struct FavouritesScreen: View {
    @State private var store = DeviceFavouritesStore.shared
    @State private var stopBoards: [String: FavouriteStopBoard] = [:]
    @State private var routeBoards: [String: FavouriteStopBoard] = [:]
    @State private var destinationBoards: [String: FavouriteStopBoard] = [:]
    @State private var selectedDestinationId: String?
    @State private var stopCoordinates: [String: (Double, Double)] = [:]

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                if store.isEmpty {
                    EmptyStateView(
                        title: L10n.t("no_favourites"),
                        detail: L10n.t("favourites_empty_ios")
                    )
                } else {
                    List {
                        Section {
                            Text(L10n.t("favourites_local_only"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .accessibilityLabel(L10n.t("favourites_local_a11y"))
                        }
                        let markers = favouriteMapMarkers(
                            stops: store.stops,
                            destinations: store.destinations,
                            stopCoordinates: stopCoordinates
                        )
                        if !markers.isEmpty {
                            Section {
                                FavouriteDestinationsMap(markers: markers, selectedDestinationId: $selectedDestinationId)
                                Text(L10n.t("favourites_map_note"))
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                                if let selected = markers.first(where: { $0.id == selectedDestinationId }) {
                                    Text(selected.name)
                                        .font(.headline)
                                    if let stopId = selected.stopId {
                                        NavigationLink {
                                            StopDetailScreen(stopId: stopId, stopName: selected.name)
                                        } label: {
                                            Text(L10n.t("map_open_stop"))
                                        }
                                    }
                                    Button(L10n.t("action_close")) {
                                        selectedDestinationId = nil
                                    }
                                }
                            }
                        }
                        if !store.stops.isEmpty {
                            Section(L10n.t("section_stops")) {
                                ForEach(Array(store.stops.enumerated()), id: \.element.id) { index, stop in
                                    stopRow(stop: stop, index: index)
                                }
                            }
                        }
                        if !store.routes.isEmpty {
                            Section(L10n.t("section_routes")) {
                                ForEach(Array(store.routes.enumerated()), id: \.element.id) { index, route in
                                    routeRow(route: route, index: index)
                                }
                            }
                        }
                        if !store.destinations.isEmpty {
                            Section(L10n.t("section_destinations")) {
                                ForEach(Array(store.destinations.enumerated()), id: \.element.id) { index, destination in
                                    destinationRow(destination: destination, index: index)
                                }
                            }
                        }
                    }
                    .listStyle(.plain)
                }
            }
            .navigationTitle(L10n.t("tab_favourites"))
            .task(id: favouriteBoardKey) {
                await loadStopBoards()
                await loadStopCoordinates()
                await loadRouteBoards()
                await loadDestinationBoards()
            }
        }
    }

    private var favouriteBoardKey: String {
        let stops = store.stops.map(\.id).joined(separator: "|")
        let routes = store.routes.map(\.id).joined(separator: "|")
        let destinations = store.destinations.map { "\($0.id):\($0.stopId ?? "")" }.joined(separator: "|")
        return "\(stops)#\(routes)#\(destinations)"
    }

    private func loadStopCoordinates() async {
        let stops = store.stops
        var next: [String: (Double, Double)] = [:]
        for stop in stops {
            guard CanonicalTransitId.parts(of: stop.id) != nil else { continue }
            do {
                let fetch = try await ScheduleService.shared.stopDetail(stopId: stop.id)
                if let coordinate = publishedStopCoordinate(fetch.data.lat, fetch.data.lon) {
                    next[stop.id] = coordinate
                }
            } catch {
                continue
            }
        }
        stopCoordinates = next
    }

    private func loadStopBoards() async {
        let stops = store.stops
        var next: [String: FavouriteStopBoard] = [:]
        for stop in stops {
            next[stop.id] = FavouriteStopBoard(loading: true)
        }
        stopBoards = next
        for stop in stops {
            stopBoards[stop.id] = await loadBoard(stopId: stop.id)
        }
    }

    private func loadBoard(stopId: String) async -> FavouriteStopBoard {
        guard CanonicalTransitId.parts(of: stopId) != nil else {
            return FavouriteStopBoard(loading: false, unavailable: true) // pragma: allowlist secret
        }
        do {
            let fetch = try await ScheduleService.shared.stopDepartures(stopId: stopId)
            let remaining = remainingDeparturesBoard(fetch.data)
            return FavouriteStopBoard(
                loading: false, // pragma: allowlist secret
                next: remaining.departures.first,
                fromCache: fetch.source == .cache,
                scheduleCacheStale: fetch.source == .stale,
                fetchedAtEpochMs: fetch.fetchedAtEpochMs,
                timeZone: remaining.timeZone,
                platformCode: remaining.departures.first?.platformCode ?? remaining.platformCode,
                stopCode: remaining.departures.first?.stopCode ?? remaining.stopCode,
                translatedStopName: remaining.translatedStopName
            )
        } catch {
            return FavouriteStopBoard(loading: false, unavailable: true) // pragma: allowlist secret
        }
    }


    private func loadRouteBoards() async {
        let routes = store.routes
        var next: [String: FavouriteStopBoard] = [:]
        for route in routes {
            next[route.id] = FavouriteStopBoard(loading: true)
        }
        routeBoards = next
        for route in routes {
            routeBoards[route.id] = await loadRouteBoard(routeId: route.id)
        }
    }

    private func loadRouteBoard(routeId: String) async -> FavouriteStopBoard {
        guard CanonicalTransitId.parts(of: routeId) != nil else {
            return FavouriteStopBoard(loading: false, unavailable: true) // pragma: allowlist secret
        }
        do {
            let fetch = try await ScheduleService.shared.routeDepartures(routeId: routeId)
            let remaining = remainingRouteDepartures(fetch.data)
            return FavouriteStopBoard(
                loading: false, // pragma: allowlist secret
                next: remaining.first,
                fromCache: fetch.source == .cache,
                scheduleCacheStale: fetch.source == .stale,
                fetchedAtEpochMs: fetch.fetchedAtEpochMs,
                timeZone: fetch.data.timeZone,
                platformCode: remaining.first?.platformCode,
                stopCode: remaining.first?.stopCode,
                translatedStopName: remaining.first?.translatedStopName
            )
        } catch {
            return FavouriteStopBoard(loading: false, unavailable: true) // pragma: allowlist secret
        }
    }

    private func loadDestinationBoards() async {
        let destinations = store.destinations
        var next: [String: FavouriteStopBoard] = [:]
        for destination in destinations {
            if let stopId = destination.stopId, !stopId.isEmpty {
                next[destination.id] = FavouriteStopBoard(loading: true)
            }
        }
        destinationBoards = next
        for destination in destinations {
            guard let stopId = destination.stopId, !stopId.isEmpty else { continue }
            destinationBoards[destination.id] = await loadBoard(stopId: stopId)
        }
    }

    @ViewBuilder
    private func stopRow(stop: DeviceFavouritesStore.FavouriteStop, index: Int) -> some View {
        HStack(spacing: 8) {
            NavigationLink {
                StopDetailScreen(stopId: stop.id, stopName: stop.name)
            } label: {
                VStack(alignment: .leading, spacing: 2) {
                    Text(stop.name).font(.headline)
                    if let translated = publishedTranslatedStopNameLabel(stop.name, stopBoards[stop.id]?.translatedStopName) {
                        Text(translated)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text(stop.id)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                    favouriteDepartureCaption(board: stopBoards[stop.id])
                }
            }
            .accessibilityLabel(
                [
                    L10n.format("favourite_stop_a11y", stop.name),
                    publishedTranslatedStopNameLabel(stop.name, stopBoards[stop.id]?.translatedStopName),
                    stop.id,
                    favouriteStopSpokenCaption(stopBoards[stop.id]),
                ]
                    .compactMap { $0 }
                    .joined(separator: ". ")
            )
            .accessibilityHint(L10n.t("favourite_stop_hint"))
            favouriteNextDepartureLinks(board: stopBoards[stop.id], includeRoute: true)

            reorderControls(
                canMoveUp: index > 0,
                canMoveDown: index < store.stops.count - 1,
                name: stop.name,
                onMoveUp: { store.moveStop(id: stop.id, delta: -1) },
                onMoveDown: { store.moveStop(id: stop.id, delta: 1) }
            )
        }
        .padding(.vertical, 4)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            Button(role: .destructive) {
                store.remove(id: stop.id)
            } label: {
                Label(L10n.t("action_remove"), systemImage: "trash")
            }
        }
    }

    @ViewBuilder
    private func routeRow(route: DeviceFavouritesStore.FavouriteRoute, index: Int) -> some View {
        HStack(spacing: 8) {
            NavigationLink {
                RouteDetailScreen(
                    routeId: route.id,
                    titleHint: route.displayName,
                    serviceDate: {
                        let date = routeBoards[route.id]?.next?.serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                        return date.isEmpty ? nil : date
                    }()
                )
            } label: {
                VStack(alignment: .leading, spacing: 2) {
                    Text(route.displayName).font(.headline)
                    if let translated = publishedTranslatedStopNameLabel(routeBoards[route.id]?.next?.stopName, routeBoards[route.id]?.translatedStopName) {
                        Text(translated)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text(route.id)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                    favouriteRouteDepartureCaption(board: routeBoards[route.id])
                }
            }
            .accessibilityLabel(
                [
                    L10n.format("favourite_route_a11y", route.displayName),
                    publishedTranslatedStopNameLabel(routeBoards[route.id]?.next?.stopName, routeBoards[route.id]?.translatedStopName),
                    route.id,
                    favouriteRouteSpokenCaption(routeBoards[route.id]),
                ]
                    .compactMap { $0 }
                    .joined(separator: ". ")
            )
            .accessibilityHint(L10n.t("favourite_route_hint"))
            favouriteNextDepartureLinks(board: routeBoards[route.id], includeRoute: false) // pragma: allowlist secret

            reorderControls(
                canMoveUp: index > 0,
                canMoveDown: index < store.routes.count - 1,
                name: route.displayName,
                onMoveUp: { store.moveRoute(id: route.id, delta: -1) },
                onMoveDown: { store.moveRoute(id: route.id, delta: 1) }
            )
        }
        .padding(.vertical, 4)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            Button(role: .destructive) {
                store.removeRoute(id: route.id)
            } label: {
                Label(L10n.t("action_remove"), systemImage: "trash")
            }
        }
    }

    @ViewBuilder
    private func destinationRow(destination: DeviceFavouritesStore.FavouriteDestination, index: Int) -> some View {
        HStack(spacing: 8) {
            if let stopId = destination.stopId, !stopId.isEmpty {
                NavigationLink {
                    StopDetailScreen(stopId: stopId, stopName: destination.name)
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(destination.name).font(.headline)
                        if let translated = publishedTranslatedStopNameLabel(destination.name, destinationBoards[destination.id]?.translatedStopName) {
                            Text(translated)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        Text(stopId)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                        favouriteDepartureCaption(board: destinationBoards[destination.id])
                    }
                }
                .accessibilityLabel(
                    [
                        L10n.format("favourite_destination_a11y", destination.name),
                        publishedTranslatedStopNameLabel(destination.name, destinationBoards[destination.id]?.translatedStopName),
                        stopId,
                        favouriteStopSpokenCaption(destinationBoards[destination.id]),
                    ]
                        .compactMap { $0 }
                        .joined(separator: ". ")
                )
                .accessibilityHint(L10n.t("favourite_stop_hint"))
                favouriteNextDepartureLinks(board: destinationBoards[destination.id], includeRoute: true)
            } else {
                VStack(alignment: .leading, spacing: 2) {
                    Text(destination.name).font(.headline)
                    Text(destination.id)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                .accessibilityLabel(
                    [L10n.format("favourite_destination_a11y", destination.name), destination.id]
                        .joined(separator: ". ")
                )
            }

            reorderControls(
                canMoveUp: index > 0,
                canMoveDown: index < store.destinations.count - 1,
                name: destination.name,
                onMoveUp: { store.moveDestination(id: destination.id, delta: -1) },
                onMoveDown: { store.moveDestination(id: destination.id, delta: 1) }
            )
        }
        .padding(.vertical, 4)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            Button(role: .destructive) {
                store.removeDestination(id: destination.id)
            } label: {
                Label(L10n.t("action_remove"), systemImage: "trash")
            }
        }
    }


    @ViewBuilder
    private func favouriteRouteDepartureCaption(board: FavouriteStopBoard?) -> some View {
        if board == nil || board?.loading == true {
            Text(L10n.t("loading_departures"))
                .font(.caption)
                .foregroundStyle(.secondary)
        } else if board?.unavailable == true {
            Text(L10n.t("favourite_departure_unavailable"))
                .font(.caption)
                .foregroundStyle(.secondary)
        } else if let next = board?.next {
            let trimmedHeadsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let trimmedStopHeadsign = next.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let headsign = trimmedHeadsign.flatMap { $0.isEmpty ? nil : $0 }
                ?? trimmedStopHeadsign.flatMap { $0.isEmpty ? nil : $0 }
                ?? next.routeShortName
                ?? next.routeId
            if let shortName = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines), !shortName.isEmpty {
                RouteBadge(label: shortName, color: next.color, textColor: next.textColor)
            }
            Text(L10n.format("favourite_next_departure", headsign, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel))
                .font(.caption)
            if let mode = publishedModeLabel(next.mode) {
                Text(L10n.format("mode_named", mode))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let planned = publishedOvernightPlanned(next.departureTime, next.plannedDepartureAt) {
                Text(L10n.format("planned_named", planned))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let longName = publishedRouteLongName(next.routeLongName) {
                Text(longName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let agencyName = publishedAgencyName(next.agencyName) {
                Text(agencyName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let agencyUrl = publishedAgencyUrl(next.agencyUrl) {
                Text(L10n.format("agency_url_value", agencyUrl))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let agencyLang = publishedAgencyLang(next.agencyLang) {
                Text(L10n.format("agency_lang_value", agencyLang))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let tripName = publishedTripShortName(next.tripShortName) {
                Text(tripName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if !next.tripId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(L10n.format("trip_named", next.tripId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if !next.routeId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(next.routeId)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedWheelchairLabel(next.wheelchairAccessible) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedServiceExceptionLabel(next.serviceException) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedServiceDaysLabel(next.serviceDays) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedServiceDatesLabel(next.serviceStartDate, next.serviceEndDate) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let dates = publishedServiceDateList(next.addedServiceDates) {
                Text(L10n.format("service_added_dates", dates))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let dates = publishedServiceDateList(next.removedServiceDates) {
                Text(L10n.format("service_removed_dates", dates))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if next.serviceExceptionsTruncated == true { // pragma: allowlist secret
                Text(L10n.t("service_exceptions_truncated"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let arrival = publishedDistinctArrival(next.arrivalTime, next.departureTime) {
                Text(L10n.format("arrival_differs", arrival))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedBikesLabel(next.bikesAllowed) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let block = publishedBlockIdLabel(next.blockId) {
                Text(block)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timepoint = publishedApproximateTimepointLabel(next.timepoint) {
                Text(timepoint)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let pickup = publishedPickupLabel(next.pickupType) {
                Text(pickup)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let directionId = next.directionId {
                Text(L10n.format("route_direction", String(directionId)))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let stopHeadsign = publishedStopHeadsignLabel(next.stopHeadsign) {
                Text(stopHeadsign)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let dropOff = publishedDropOffLabel(next.dropOffType) {
                Text(dropOff)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let provenance = publishedProvenanceLabel(board?.next?.provenance) {
                Text(provenance)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let code = publishedStopCodeLabel(board?.stopCode) {
                Text(code)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let platform = publishedPlatformLabel(board?.platformCode) {
                Text(platform)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timeZone = favouriteTimeZoneLabel(board?.timeZone) {
                Text(timeZone)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if board?.fromCache == true || board?.scheduleCacheStale == true {
                Text(cachedDeparturesTimestampLabel(fetchedAtEpochMs: board?.fetchedAtEpochMs ?? 0, timeZone: board?.timeZone))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        } else {
            Text(L10n.t("nearby_no_remaining"))
                .font(.caption)
                .foregroundStyle(.secondary)
            if let provenance = publishedProvenanceLabel(board?.next?.provenance) {
                Text(provenance)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let code = publishedStopCodeLabel(board?.stopCode) {
                Text(code)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let platform = publishedPlatformLabel(board?.platformCode) {
                Text(platform)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timeZone = favouriteTimeZoneLabel(board?.timeZone) {
                Text(timeZone)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if board?.fromCache == true || board?.scheduleCacheStale == true {
                Text(cachedDeparturesTimestampLabel(fetchedAtEpochMs: board?.fetchedAtEpochMs ?? 0, timeZone: board?.timeZone))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
    }

    @ViewBuilder
    private func favouriteDepartureCaption(board: FavouriteStopBoard?) -> some View {
        if board == nil || board?.loading == true {
            Text(L10n.t("loading_departures"))
                .font(.caption)
                .foregroundStyle(.secondary)
        } else if board?.unavailable == true {
            Text(L10n.t("favourite_departure_unavailable"))
                .font(.caption)
                .foregroundStyle(.secondary)
        } else if let next = board?.next {
            let trimmedRoute = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines)
            let route = trimmedRoute.flatMap { $0.isEmpty ? nil : $0 }
                ?? next.routeId.split(separator: "/").last.map(String.init)
                ?? next.routeId
            let trimmedHeadsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let trimmedStopHeadsign = next.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let headsign = trimmedHeadsign.flatMap { $0.isEmpty ? nil : $0 }
                ?? trimmedStopHeadsign.flatMap { $0.isEmpty ? nil : $0 }
            let routeLabel = headsign.map { "\(route) · \($0)" } ?? route
            if let shortName = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines), !shortName.isEmpty {
                RouteBadge(label: shortName, color: next.color, textColor: next.textColor)
            }
            Text(L10n.format("favourite_next_departure", routeLabel, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel))
                .font(.caption)
            if let mode = publishedModeLabel(next.mode) {
                Text(L10n.format("mode_named", mode))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let planned = publishedOvernightPlanned(next.departureTime, next.plannedDepartureAt) {
                Text(L10n.format("planned_named", planned))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let longName = publishedRouteLongName(next.routeLongName) {
                Text(longName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let agencyName = publishedAgencyName(next.agencyName) {
                Text(agencyName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let agencyUrl = publishedAgencyUrl(next.agencyUrl) {
                Text(L10n.format("agency_url_value", agencyUrl))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let agencyLang = publishedAgencyLang(next.agencyLang) {
                Text(L10n.format("agency_lang_value", agencyLang))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let tripName = publishedTripShortName(next.tripShortName) {
                Text(tripName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if !next.tripId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(L10n.format("trip_named", next.tripId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if !next.routeId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(next.routeId)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedWheelchairLabel(next.wheelchairAccessible) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedServiceExceptionLabel(next.serviceException) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedServiceDaysLabel(next.serviceDays) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedServiceDatesLabel(next.serviceStartDate, next.serviceEndDate) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let dates = publishedServiceDateList(next.addedServiceDates) {
                Text(L10n.format("service_added_dates", dates))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let dates = publishedServiceDateList(next.removedServiceDates) {
                Text(L10n.format("service_removed_dates", dates))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if next.serviceExceptionsTruncated == true { // pragma: allowlist secret
                Text(L10n.t("service_exceptions_truncated"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let arrival = publishedDistinctArrival(next.arrivalTime, next.departureTime) {
                Text(L10n.format("arrival_differs", arrival))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let label = publishedBikesLabel(next.bikesAllowed) {
                Text(label)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let block = publishedBlockIdLabel(next.blockId) {
                Text(block)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timepoint = publishedApproximateTimepointLabel(next.timepoint) {
                Text(timepoint)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let pickup = publishedPickupLabel(next.pickupType) {
                Text(pickup)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let directionId = next.directionId {
                Text(L10n.format("route_direction", String(directionId)))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let stopHeadsign = publishedStopHeadsignLabel(next.stopHeadsign) {
                Text(stopHeadsign)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let dropOff = publishedDropOffLabel(next.dropOffType) {
                Text(dropOff)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let provenance = publishedProvenanceLabel(board?.next?.provenance) {
                Text(provenance)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let code = publishedStopCodeLabel(board?.stopCode) {
                Text(code)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let platform = publishedPlatformLabel(board?.platformCode) {
                Text(platform)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timeZone = favouriteTimeZoneLabel(board?.timeZone) {
                Text(timeZone)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if board?.fromCache == true || board?.scheduleCacheStale == true {
                Text(cachedDeparturesTimestampLabel(fetchedAtEpochMs: board?.fetchedAtEpochMs ?? 0, timeZone: board?.timeZone))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        } else {
            Text(L10n.t("nearby_no_remaining"))
                .font(.caption)
                .foregroundStyle(.secondary)
            if let provenance = publishedProvenanceLabel(board?.next?.provenance) {
                Text(provenance)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let code = publishedStopCodeLabel(board?.stopCode) {
                Text(code)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let platform = publishedPlatformLabel(board?.platformCode) {
                Text(platform)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timeZone = favouriteTimeZoneLabel(board?.timeZone) {
                Text(timeZone)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if board?.fromCache == true || board?.scheduleCacheStale == true {
                Text(cachedDeparturesTimestampLabel(fetchedAtEpochMs: board?.fetchedAtEpochMs ?? 0, timeZone: board?.timeZone))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
    }


    @ViewBuilder
    private func favouriteNextDepartureLinks(board: FavouriteStopBoard?, includeRoute: Bool) -> some View {
        if let next = board?.next {
            let tripId = next.tripId.trimmingCharacters(in: .whitespacesAndNewlines)
            let routeId = next.routeId.trimmingCharacters(in: .whitespacesAndNewlines)
            let serviceDate = next.serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            if !tripId.isEmpty {
                NavigationLink {
                    TripDetailScreen(tripId: tripId, serviceDate: serviceDate.isEmpty ? nil : serviceDate)
                } label: {
                    Text(L10n.t("plan_open_trip"))
                }
            }
            if includeRoute, !routeId.isEmpty {
                let shortName = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                NavigationLink {
                    RouteDetailScreen(routeId: routeId, titleHint: next.routeShortName, serviceDate: serviceDate.isEmpty ? nil : serviceDate)
                } label: {
                    Text(L10n.format("trip_open_route_named", shortName.isEmpty ? routeId : shortName))
                }
            }
        }
    }

    private func reorderControls(
        canMoveUp: Bool,
        canMoveDown: Bool,
        name: String,
        onMoveUp: @escaping () -> Void,
        onMoveDown: @escaping () -> Void
    ) -> some View {
        HStack(spacing: 0) {
            if canMoveUp {
                Button(action: onMoveUp) {
                    Image(systemName: "chevron.up")
                        .font(.body.weight(.semibold))
                        .frame(width: 36, height: 36)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(L10n.format("move_up", name))
            }
            if canMoveDown {
                Button(action: onMoveDown) {
                    Image(systemName: "chevron.down")
                        .font(.body.weight(.semibold))
                        .frame(width: 36, height: 36)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(L10n.format("move_down", name))
            }
        }
        .foregroundStyle(.secondary)
    }

    private func favouriteStopSpokenCaption(_ board: FavouriteStopBoard?) -> String? {
        favouriteSpokenCaption(board, routeStyle: false) // pragma: allowlist secret
    }

    private func favouriteRouteSpokenCaption(_ board: FavouriteStopBoard?) -> String? {
        favouriteSpokenCaption(board, routeStyle: true)
    }

    private func favouriteSpokenCaption(_ board: FavouriteStopBoard?, routeStyle: Bool) -> String? {
        if board == nil || board?.loading == true {
            return L10n.t("loading_departures")
        }
        if board?.unavailable == true {
            return L10n.t("favourite_departure_unavailable")
        }
        guard let next = board?.next else {
            return [
                L10n.t("nearby_no_remaining"),
                publishedProvenanceLabel(board?.next?.provenance),
                publishedStopCodeLabel(board?.stopCode),
                publishedPlatformLabel(board?.platformCode),
                favouriteTimeZoneLabel(board?.timeZone),
                (board?.fromCache == true || board?.scheduleCacheStale == true)
                    ? cachedDeparturesTimestampLabel(fetchedAtEpochMs: board?.fetchedAtEpochMs ?? 0, timeZone: board?.timeZone)
                    : nil,
            ]
            .compactMap { $0 }
            .joined(separator: ". ")
        }
        let line: String
        if routeStyle {
            let trimmedHeadsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let trimmedStopHeadsign = next.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let headsign = trimmedHeadsign.flatMap { $0.isEmpty ? nil : $0 }
                ?? trimmedStopHeadsign.flatMap { $0.isEmpty ? nil : $0 }
                ?? next.routeShortName
                ?? next.routeId
            line = L10n.format("favourite_next_departure", headsign, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel)
        } else {
            let trimmedRoute = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines)
            let route = trimmedRoute.flatMap { $0.isEmpty ? nil : $0 }
                ?? next.routeId.split(separator: "/").last.map(String.init)
                ?? next.routeId
            let trimmedHeadsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let trimmedStopHeadsign = next.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)
            let headsign = trimmedHeadsign.flatMap { $0.isEmpty ? nil : $0 }
                ?? trimmedStopHeadsign.flatMap { $0.isEmpty ? nil : $0 }
            let routeLabel = headsign.map { "\(route) · \($0)" } ?? route
            line = L10n.format("favourite_next_departure", routeLabel, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel)
        }
        var parts = [line]
        if let mode = publishedModeLabel(next.mode) {
            parts.append(L10n.format("mode_named", mode))
        }
        if let planned = publishedOvernightPlanned(next.departureTime, next.plannedDepartureAt) {
            parts.append(L10n.format("planned_named", planned))
        }
        if let longName = publishedRouteLongName(next.routeLongName) {
            parts.append(longName)
        }
        if let agencyName = publishedAgencyName(next.agencyName) {
            parts.append(agencyName)
        }
        if let agencyUrl = publishedAgencyUrl(next.agencyUrl) {
            parts.append(L10n.format("agency_url_value", agencyUrl))
        }
        if let agencyLang = publishedAgencyLang(next.agencyLang) {
            parts.append(L10n.format("agency_lang_value", agencyLang))
        }
        if let tripName = publishedTripShortName(next.tripShortName) {
            parts.append(tripName)
        }
        if !next.tripId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            parts.append(L10n.format("trip_named", next.tripId))
        }
        if !next.routeId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            parts.append(next.routeId)
        }
        if let label = publishedWheelchairLabel(next.wheelchairAccessible) {
            parts.append(label)
        }
        if let label = publishedServiceExceptionLabel(next.serviceException) {
            parts.append(label)
        }
        if let label = publishedServiceDaysLabel(next.serviceDays) {
            parts.append(label)
        }
        if let label = publishedServiceDatesLabel(next.serviceStartDate, next.serviceEndDate) {
            parts.append(label)
        }
        if let dates = publishedServiceDateList(next.addedServiceDates) {
            parts.append(L10n.format("service_added_dates", dates))
        }
        if let dates = publishedServiceDateList(next.removedServiceDates) {
            parts.append(L10n.format("service_removed_dates", dates))
        }
        if next.serviceExceptionsTruncated == true { // pragma: allowlist secret
            parts.append(L10n.t("service_exceptions_truncated"))
        }
        if let arrival = publishedDistinctArrival(next.arrivalTime, next.departureTime) {
            parts.append(L10n.format("arrival_differs", arrival))
        }
        if let label = publishedBikesLabel(next.bikesAllowed) {
            parts.append(label)
        }
        if let block = publishedBlockIdLabel(next.blockId) {
            parts.append(block)
        }
        if let timepoint = publishedApproximateTimepointLabel(next.timepoint) {
            parts.append(timepoint)
        }
        if let pickup = publishedPickupLabel(next.pickupType) {
            parts.append(pickup)
        }
        if let directionId = next.directionId {
            parts.append(L10n.format("route_direction", String(directionId)))
        }
        if let stopHeadsign = publishedStopHeadsignLabel(next.stopHeadsign) {
            parts.append(stopHeadsign)
        }
        if let dropOff = publishedDropOffLabel(next.dropOffType) {
            parts.append(dropOff)
        }
        if let provenance = publishedProvenanceLabel(next.provenance) {
            parts.append(provenance)
        }
        if let code = publishedStopCodeLabel(board?.stopCode) {
            parts.append(code)
        }
        if let platform = publishedPlatformLabel(board?.platformCode) {
            parts.append(platform)
        }
        if let timeZone = favouriteTimeZoneLabel(board?.timeZone) {
            parts.append(timeZone)
        }
        if board?.fromCache == true || board?.scheduleCacheStale == true {
            parts.append(cachedDeparturesTimestampLabel(fetchedAtEpochMs: board?.fetchedAtEpochMs ?? 0, timeZone: board?.timeZone))
        }
        return parts.joined(separator: ". ")
    }
}
