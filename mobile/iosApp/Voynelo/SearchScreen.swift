import SwiftUI

struct SearchScreen: View {
    @State private var query = ""
    @State private var phase: LoadPhase<SearchResponse>? = nil
    @State private var searchTask: Task<Void, Never>?
    @State private var loadingMore = false // pragma: allowlist secret
    @State private var searchSource: ScheduleProvenance = .network
    @State private var searchFetchedAtEpochMs: Int64 = 0
    @State private var searchTimeZone: String?
    @State private var selectedSearchStopId: String?
    @State private var searchNext: [String: SearchStopNext] = [:]
    @State private var searchRouteNext: [String: SearchStopNext] = [:]
    @State private var searchNextGeneration = 0

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                searchField
                results
            }
            .navigationTitle(L10n.t("tab_search"))
            .navigationDestination(for: SearchStopHit.self) { stop in
                StopDetailScreen(stopId: stop.id, stopName: stop.name)
            }
            .navigationDestination(for: SearchRouteHit.self) { route in
                RouteDetailScreen(routeId: route.id, titleHint: route.shortName ?? route.longName)
            }
        }
    }

    private var searchField: some View {
        HStack {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(.secondary)
                .accessibilityHidden(true)
            TextField(L10n.t("search_ios_field"), text: $query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.search)
                .onSubmit { Task { await runSearch(immediate: true) } }
                .accessibilityLabel(L10n.t("search_ios_a11y"))
            if !query.isEmpty {
                Button {
                    query = ""
                    phase = nil
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(.secondary)
                }
                .accessibilityLabel(L10n.t("search_clear"))
            }
        }
        .padding(12)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 10, style: .continuous), interactive: true) // pragma: allowlist secret
        .padding()
        .onChange(of: query) { _, _ in
            Task { await runSearch(immediate: false) } // pragma: allowlist secret
        }
    }

    @ViewBuilder
    private var results: some View {
        switch phase {
        case nil:
            EmptyStateView(
                title: L10n.t("search_ios_idle_title"),
                detail: L10n.t("search_ios_idle_detail")
            )
        case .loading:
            LoadingView(message: L10n.t("search_loading"))
        case .empty(let title, let detail):
            VStack(spacing: 8) {
                if searchSource.isFromCache {
                    ScheduleProvenanceBannerView(source: searchSource, surface: .search)
                    Text(cachedSearchTimestampLabel(fetchedAtEpochMs: searchFetchedAtEpochMs, timeZone: searchTimeZone))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .padding(.horizontal)
                }
                EmptyStateView(title: title, detail: detail)
            }
        case .offline(let message):
            OfflineStateView(message: message) {
                Task { await runSearch(immediate: true) }
            }
        case .error(let message):
            ErrorStateView(message: message) {
                Task { await runSearch(immediate: true) }
            }
        case .content(let response):
            List {
                if searchSource.isFromCache {
                    ScheduleProvenanceBannerView(source: searchSource, surface: .search)
                        .listRowBackground(Color.clear)
                    Text(cachedSearchTimestampLabel(fetchedAtEpochMs: searchFetchedAtEpochMs, timeZone: searchTimeZone))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                let providerIds = response.stops.map(\.providerId) + response.routes.map(\.providerId)
                if let note = ScheduleHonesty.scheduleSourceNote(providerIds) {
                    Text(localizedKnownCopy(note))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                if response.stops.count > 20 {
                    Text(L10n.t("search_next_departures_capped"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                if response.routes.count > 20 {
                    Text(L10n.t("search_next_routes_capped"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                if response.stopsTruncated == true {
                    Text(L10n.t("search_stops_truncated"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                if response.routesTruncated == true {
                    Text(L10n.t("search_routes_truncated"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                if response.stopsTruncated == true || response.routesTruncated == true {
                    Button(loadingMore ? L10n.t("search_loading") : L10n.t("search_load_more")) {
                        Task { await loadMore(response) }
                    }
                    .disabled(loadingMore)
                }
                if !response.stops.isEmpty {
                    Section(L10n.t("section_stops")) {
                        let markers = searchStopMarkers(response.stops)
                        if !markers.isEmpty {
                            SearchStopsMap(markers: markers, selectedStopId: $selectedSearchStopId)
                            Text(L10n.t("search_map_note"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            if let selected = markers.first(where: { $0.id == selectedSearchStopId }) {
                                Text(selected.name)
                                    .font(.headline)
                                NavigationLink {
                                    StopDetailScreen(stopId: selected.id, stopName: selected.name)
                                } label: {
                                    Text(L10n.t("map_open_stop"))
                                }
                                Button(L10n.t("action_close")) {
                                    selectedSearchStopId = nil
                                }
                            }
                        }
                        ForEach(response.stops) { stop in
                            NavigationLink(value: stop) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(stop.name).font(.headline)
                                    if let nextLine = searchNextDepartureLine(searchNext[stop.id]) {
                                        Text(nextLine)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if case .ready(let next, _, _, _) = searchNext[stop.id], let next {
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
                                    }
                                    if let planned = searchNextOvernightPlanned(searchNext[stop.id]) {
                                        Text(L10n.format("planned_named", planned))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if case .ready(_, let fromCache, let fetchedAt, let timeZone) = searchNext[stop.id],
                                       fromCache, fetchedAt > 0 {
                                        Text(L10n.format("search_next_cached", cachedDeparturesTimestampLabel(fetchedAtEpochMs: fetchedAt, timeZone: timeZone)))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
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
                                    if let platform = publishedPlatformLabel(stop.platformCode) {
                                        Text(platform)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timeZone = stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                                        Text(L10n.format("timezone_value", timeZone))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    Text(stop.id)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                        .lineLimit(1)
                                    if let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                                        Text(L10n.format("label_external_id_value", externalId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if !stop.providerId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                        Text(L10n.format("label_provider_value", stop.providerId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if !stop.feedId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                        Text(L10n.format("label_feed_value", stop.feedId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                                        Text(L10n.format("label_snapshot_value", snapshotId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                            }
                            .accessibilityLabel(searchStopAccessibilityLabel(stop, next: searchNext[stop.id]))
                            .accessibilityHint(L10n.t("open_stop_details"))
                        }
                    }
                }
                if !response.routes.isEmpty {
                    Section(L10n.t("section_routes")) {
                        ForEach(response.routes) { route in
                            NavigationLink(value: route) {
                                VStack(alignment: .leading, spacing: 2) {
                                    RouteBadge(label: route.shortName ?? route.longName ?? route.id, color: route.color, textColor: route.textColor)
                                    Text(routeTitle(route)).font(.headline)
                                    if let nextLine = searchRouteNextDepartureLine(searchRouteNext[route.id]) {
                                        Text(nextLine)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if case .ready(let next, _, _, _) = searchRouteNext[route.id], let next {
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
                                    }
                                    if let planned = searchNextOvernightPlanned(searchRouteNext[route.id]) {
                                        Text(L10n.format("planned_named", planned))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if case .ready(_, let fromCache, let fetchedAt, let timeZone) = searchRouteNext[route.id],
                                       fromCache, fetchedAt > 0 {
                                        Text(L10n.format("search_next_cached", cachedDeparturesTimestampLabel(fetchedAtEpochMs: fetchedAt, timeZone: timeZone)))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    Text(route.id)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                        .lineLimit(1)
                                    if let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                                        Text(L10n.format("label_external_id_value", externalId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    Text(publishedModeLabel(route.mode) ?? L10n.t("mode_unknown"))
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                    if let agencyName = publishedAgencyName(route.agencyName) {
                                        Text(agencyName)
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyUrl = publishedAgencyUrl(route.agencyUrl) {
                                        Text(L10n.format("agency_url_value", agencyUrl))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyLang = publishedAgencyLang(route.agencyLang) {
                                        Text(L10n.format("agency_lang_value", agencyLang))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timeZone = route.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                                        Text(L10n.format("timezone_value", timeZone))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if !route.providerId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                        Text(L10n.format("label_provider_value", route.providerId))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if !route.feedId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                        Text(L10n.format("label_feed_value", route.feedId))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let snapshotId = route.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                                        Text(L10n.format("label_snapshot_value", snapshotId))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                            }
                            .accessibilityLabel(searchRouteAccessibilityLabel(route, title: routeTitle(route), next: searchRouteNext[route.id]))
                            .accessibilityHint(L10n.t("opens_route_detail"))
                        }
                    }
                }
            }
            .listStyle(.insetGrouped)
        }
    }

    private func routeTitle(_ route: SearchRouteHit) -> String {
        if let short = route.shortName, let long = route.longName {
            return "\(short) · \(long)"
        }
        return route.shortName ?? route.longName ?? route.id
    }

    @MainActor
    private func runSearch(immediate: Bool) async {
        searchTask?.cancel()
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else {
            searchSource = .network
            searchFetchedAtEpochMs = 0
            searchTimeZone = nil
            searchNext = [:]
            searchRouteNext = [:]
            searchNextGeneration += 1
            phase = trimmed.isEmpty ? nil : .empty(
                title: L10n.t("search_keep_typing"),
                detail: L10n.t("search_min_chars")
            )
            return
        }
        let task = Task {
            if !immediate {
                try? await Task.sleep(nanoseconds: 300_000_000)
            }
            guard !Task.isCancelled else { return }
            await MainActor.run { phase = .loading }
            do {
                let fetch = try await ScheduleService.shared.search(query: trimmed)
                let response = fetch.data
                guard !Task.isCancelled else { return }
                await MainActor.run {
                    searchSource = fetch.source
                    searchFetchedAtEpochMs = fetch.fetchedAtEpochMs
                    searchTimeZone = searchCacheTimeZone(response)
                    if response.stops.isEmpty && response.routes.isEmpty {
                        phase = .empty(
                            title: L10n.t("search_no_matches"),
                            detail: L10n.format("search_ios_empty_body", trimmed)
                        )
                    } else {
                        phase = .content(response)
                        searchNext = Dictionary(uniqueKeysWithValues: response.stops.prefix(20).map { ($0.id, SearchStopNext.loading) })
                        searchRouteNext = Dictionary(uniqueKeysWithValues: response.routes.prefix(20).map { ($0.id, SearchStopNext.loading) })
                    }
                }
                if !response.stops.isEmpty {
                    await loadSearchNext(response.stops)
                }
                if !response.routes.isEmpty {
                    await loadSearchRouteNext(response.routes)
                }
            } catch is CancellationError {
                return
            } catch let error as ApiClientError where error.isOffline {
                await MainActor.run { phase = .offline(error.localizedDescription) }
            } catch {
                await MainActor.run { phase = .error(error.localizedDescription) }
            }
        }
        searchTask = task
        await task.value
    }

    @MainActor
    private func loadMore(_ current: SearchResponse) async {
        guard !loadingMore else { return }
        let stopsTruncated = current.stopsTruncated == true
        let routesTruncated = current.routesTruncated == true
        guard stopsTruncated || routesTruncated else { return }
        let stopOffset = current.stops.count
        let routeOffset = current.routes.count
        guard stopOffset <= 10_000, routeOffset <= 10_000 else { return }
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        loadingMore = true
        defer { loadingMore = false } // pragma: allowlist secret
        do {
            let fetch = try await ScheduleService.shared.search(
                query: trimmed,
                stopOffset: stopOffset,
                routeOffset: routeOffset
            )
            let page = fetch.data
            guard query.trimmingCharacters(in: .whitespacesAndNewlines) == trimmed else { return }
            if fetch.source.isFromCache {
                searchSource = fetch.source
                if searchFetchedAtEpochMs == 0 {
                    searchFetchedAtEpochMs = fetch.fetchedAtEpochMs
                }
            }
            var stops = current.stops
            var routes = current.routes
            if stopsTruncated {
                let seen = Set(stops.map(\.id))
                stops.append(contentsOf: page.stops.filter { !seen.contains($0.id) })
            }
            if routesTruncated {
                let seen = Set(routes.map(\.id))
                routes.append(contentsOf: page.routes.filter { !seen.contains($0.id) })
            }
            let merged =
                SearchResponse(
                    query: current.query,
                    stops: stops,
                    routes: routes,
                    stopsTruncated: stopsTruncated && page.stopsTruncated == true,
                    routesTruncated: routesTruncated && page.routesTruncated == true
                )
            searchTimeZone = searchCacheTimeZone(merged)
            phase = .content(merged)
            for stop in stops.prefix(20) where searchNext[stop.id] == nil {
                searchNext[stop.id] = .loading
            }
            for route in routes.prefix(20) where searchRouteNext[route.id] == nil {
                searchRouteNext[route.id] = .loading
            }
            await loadSearchNext(stops)
            await loadSearchRouteNext(routes)
        } catch {
            phase = .content(current)
        }
    }

    @MainActor
    private func loadSearchRouteNext(_ routes: [SearchRouteHit]) async {
        searchNextGeneration += 1
        let generation = searchNextGeneration
        for route in routes.prefix(20) {
            guard generation == searchNextGeneration else { return }
            if case .ready = searchRouteNext[route.id] { continue }
            if case .unavailable = searchRouteNext[route.id] { continue }
            do {
                let fetch = try await ScheduleService.shared.routeDepartures(routeId: route.id)
                guard generation == searchNextGeneration else { return }
                let remaining = remainingRouteDepartures(fetch.data)
                searchRouteNext[route.id] = .ready(
                    remaining.first,
                    fromCache: fetch.source == .cache || fetch.source == .stale,
                    fetchedAtEpochMs: fetch.fetchedAtEpochMs,
                    timeZone: fetch.data.timeZone
                )
            } catch {
                guard generation == searchNextGeneration else { return }
                searchRouteNext[route.id] = .unavailable
            }
        }
    }

    @MainActor
    private func loadSearchNext(_ stops: [SearchStopHit]) async {
        searchNextGeneration += 1
        let generation = searchNextGeneration
        for stop in stops.prefix(20) {
            guard generation == searchNextGeneration else { return }
            if case .ready = searchNext[stop.id] { continue }
            if case .unavailable = searchNext[stop.id] { continue }
            do {
                let fetch = try await ScheduleService.shared.stopDepartures(stopId: stop.id)
                guard generation == searchNextGeneration else { return }
                searchNext[stop.id] = .ready(
                    fetch.data.departures.first,
                    fromCache: fetch.source == .cache || fetch.source == .stale,
                    fetchedAtEpochMs: fetch.fetchedAtEpochMs,
                    timeZone: fetch.data.timeZone
                )
            } catch {
                guard generation == searchNextGeneration else { return }
                searchNext[stop.id] = .unavailable
            }
        }
    }
}

enum SearchStopNext {
    case loading
    case ready(ScheduledDeparture?, fromCache: Bool, fetchedAtEpochMs: Int64, timeZone: String?)
    case unavailable
}

func stopDepartureLine(_ state: SearchStopNext?, serviceDate: String?) -> String? {
    let dated = serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    guard !dated.isEmpty, isAgencyServiceDate(dated) else {
        return searchNextDepartureLine(state)
    }
    switch state {
    case nil:
        return nil
    case .loading:
        return L10n.format("stop_dated_loading", dated)
    case .unavailable:
        return L10n.format("stop_dated_unavailable", dated)
    case .ready(let next, _, _, _):
        guard let next else { return L10n.format("stop_dated_none", dated) }
        let route = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines)
        let routeLabelBase = ((route?.isEmpty ?? true) ? nil : route) ?? next.routeId.split(separator: "/").last.map(String.init) ?? next.routeId
        let headsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
        let routeLabel = [routeLabelBase, publishedModeLabel(next.mode), ((headsign?.isEmpty ?? true) ? nil : headsign)].compactMap { $0 }.joined(separator: " · ")
        return L10n.format("stop_dated_departure", dated, routeLabel, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel)
    }
}

func stopRouteDepartureLine(
    _ state: SearchStopNext?,
    departure: ScheduledDeparture?,
    serviceDate: String?,
    boardComplete: Bool
) -> String? {
    let dated = serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let hasDate = !dated.isEmpty && isAgencyServiceDate(dated)
    switch state {
    case nil:
        return nil
    case .loading:
        return hasDate ? L10n.format("stop_dated_loading", dated) : L10n.t("search_next_loading")
    case .unavailable:
        return hasDate ? L10n.format("stop_dated_unavailable", dated) : L10n.t("search_next_unavailable")
    case .ready:
        guard let departure else {
            if !boardComplete { return L10n.t("stop_route_next_unlisted") }
            return hasDate ? L10n.format("stop_dated_none", dated) : L10n.t("nearby_no_remaining")
        }
        let headsign = departure.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
        let stopHeadsign = departure.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)
        let heading = (!(headsign?.isEmpty ?? true)) ? headsign : ((!(stopHeadsign?.isEmpty ?? true)) ? stopHeadsign : nil)
        let time = favouriteDepartureTimeLabel(departure)
        let detail = [time, publishedModeLabel(departure.mode), heading].compactMap { $0 }.joined(separator: " · ")
        if hasDate {
            return L10n.format("stop_route_dated_departure", dated, detail, ObservationFreshness(raw: departure.freshness).displayLabel)
        }
        return L10n.format("stop_route_next_departure", detail, ObservationFreshness(raw: departure.freshness).displayLabel)
    }
}

func searchRouteNextDepartureLine(_ state: SearchStopNext?) -> String? {
    switch state {
    case nil:
        return nil
    case .loading:
        return L10n.t("search_route_next_loading")
    case .unavailable:
        return L10n.t("search_route_next_unavailable")
    case .ready(let next, _, _, _):
        guard let next else { return L10n.t("nearby_no_remaining") }
        let stop = next.stopName?.trimmingCharacters(in: .whitespacesAndNewlines)
        let stopLabel = ((stop?.isEmpty ?? true) ? nil : stop) ?? next.stopId
        let headsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
        let fromParts = [stopLabel, publishedModeLabel(next.mode), ((headsign?.isEmpty ?? true) ? nil : headsign)].compactMap { $0 }
        let from = fromParts.isEmpty ? next.routeId : fromParts.joined(separator: " · ")
        let line = L10n.format("search_route_next_departure", from, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel)
        guard let platform = publishedPlatformLabel(next.platformCode) else { return line }
        return "\(line) · \(platform)"
    }
}

func searchNextDepartureLine(_ state: SearchStopNext?) -> String? {
    switch state {
    case nil:
        return nil
    case .loading:
        return L10n.t("search_next_loading")
    case .unavailable:
        return L10n.t("search_next_unavailable")
    case .ready(let next, _, _, _):
        guard let next else { return L10n.t("nearby_no_remaining") }
        let route = next.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines)
        let routeLabelBase = ((route?.isEmpty ?? true) ? nil : route) ?? next.routeId.split(separator: "/").last.map(String.init) ?? next.routeId
        let headsign = next.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)
        let routeLabel = [routeLabelBase, publishedModeLabel(next.mode), ((headsign?.isEmpty ?? true) ? nil : headsign)].compactMap { $0 }.joined(separator: " · ")
        return L10n.format("search_next_departure", routeLabel, favouriteDepartureTimeLabel(next), ObservationFreshness(raw: next.freshness).displayLabel)
    }
}

func searchNextTripIdLabel(_ state: SearchStopNext?) -> String? {
    guard case .ready(let next, _, _, _) = state, let next else { return nil }
    let tripId = next.tripId.trimmingCharacters(in: .whitespacesAndNewlines)
    return tripId.isEmpty ? nil : L10n.format("trip_named", tripId)
}

func searchNextRouteIdLabel(_ state: SearchStopNext?) -> String? {
    guard case .ready(let next, _, _, _) = state, let next else { return nil }
    let routeId = next.routeId.trimmingCharacters(in: .whitespacesAndNewlines)
    return routeId.isEmpty ? nil : routeId
}

func searchNextOvernightPlanned(_ state: SearchStopNext?) -> String? {
    guard case .ready(let next, _, _, _) = state else { return nil }
    return publishedOvernightPlanned(next?.departureTime, next?.plannedDepartureAt)
}

private func searchCachedNextLabel(_ state: SearchStopNext?) -> String? {
    guard case .ready(_, let fromCache, let fetchedAt, let timeZone) = state, fromCache, fetchedAt > 0 else {
        return nil
    }
    return L10n.format("search_next_cached", cachedDeparturesTimestampLabel(fetchedAtEpochMs: fetchedAt, timeZone: timeZone))
}

private func searchStopAccessibilityLabel(_ stop: SearchStopHit, next: SearchStopNext?) -> String {
    var parts: [String] = [L10n.format("search_stop_a11y", stop.name)]
    if let nextLine = searchNextDepartureLine(next) { parts.append(nextLine) }
    if let tripId = searchNextTripIdLabel(next) { parts.append(tripId) }
    if let routeId = searchNextRouteIdLabel(next) { parts.append(routeId) }
    if let planned = searchNextOvernightPlanned(next) { parts.append(L10n.format("planned_named", planned)) }
    if let cached = searchCachedNextLabel(next) { parts.append(cached) }
    if let translated = publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName) { parts.append(translated) }
    if let code = publishedStopCodeLabel(stop.stopCode) { parts.append(code) }
    if let platform = publishedPlatformLabel(stop.platformCode) { parts.append(platform) }
    if let timeZone = stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
        parts.append(L10n.format("timezone_value", timeZone))
    }
    parts.append(stop.id)
    if let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
        parts.append(L10n.format("label_external_id_value", externalId))
    }
    if !stop.providerId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
        parts.append(L10n.format("label_provider_value", stop.providerId))
    }
    if !stop.feedId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
        parts.append(L10n.format("label_feed_value", stop.feedId))
    }
    if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
        parts.append(L10n.format("label_snapshot_value", snapshotId))
    }
    return parts.joined(separator: ". ")
}

private func searchRouteAccessibilityLabel(_ route: SearchRouteHit, title: String, next: SearchStopNext?) -> String {
    var parts: [String] = [
        L10n.format("search_route_mode_a11y", title, publishedModeLabel(route.mode) ?? L10n.t("mode_unknown_lower")),
    ]
    if let nextLine = searchRouteNextDepartureLine(next) { parts.append(nextLine) }
    if let tripId = searchNextTripIdLabel(next) { parts.append(tripId) }
    if let routeId = searchNextRouteIdLabel(next) { parts.append(routeId) }
    if let planned = searchNextOvernightPlanned(next) { parts.append(L10n.format("planned_named", planned)) }
    if let cached = searchCachedNextLabel(next) { parts.append(cached) }
    parts.append(route.id)
    if let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
        parts.append(L10n.format("label_external_id_value", externalId))
    }
    if let agencyName = publishedAgencyName(route.agencyName) { parts.append(agencyName) }
    if let agencyUrl = publishedAgencyUrl(route.agencyUrl) { parts.append(L10n.format("agency_url_value", agencyUrl)) }
    if let agencyLang = publishedAgencyLang(route.agencyLang) { parts.append(L10n.format("agency_lang_value", agencyLang)) }
    if let timeZone = route.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
        parts.append(L10n.format("timezone_value", timeZone))
    }
    if !route.providerId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
        parts.append(L10n.format("label_provider_value", route.providerId))
    }
    if !route.feedId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
        parts.append(L10n.format("label_feed_value", route.feedId))
    }
    if let snapshotId = route.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
        parts.append(L10n.format("label_snapshot_value", snapshotId))
    }
    return parts.joined(separator: ". ")
}
