import SwiftUI

private enum EndpointTarget: String, Identifiable {
    case from
    case to
    var id: String { rawValue }
}

private struct PlannerStopPicker: View {
    let title: String
    let role: String
    let onPick: (SearchStopHit) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""
    @State private var stops: [SearchStopHit] = []
    @State private var stopsTruncated = false // pragma: allowlist secret
    @State private var fetchedStopCount = 0
    @State private var loadingMore = false // pragma: allowlist secret
    @State private var message = L10n.t("plan_min_chars")
    @State private var searchTask: Task<Void, Never>?
    @State private var searchSource: ScheduleProvenance = .network
    @State private var searchFetchedAtEpochMs: Int64 = 0
    @State private var searchTimeZone: String?
    @State private var selectedStopId: String?
    @State private var pickerNext: [String: SearchStopNext] = [:]

    var body: some View {
        NavigationStack {
            List {
                TextField(L10n.t("plan_search_stops"), text: $query)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .onChange(of: query) { _, newValue in
                        searchTask?.cancel()
                        searchTask = Task { await search(newValue) }
                    }
                if searchSource.isFromCache {
                    ScheduleProvenanceBannerView(source: searchSource, surface: .search)
                    Text(cachedSearchTimestampLabel(fetchedAtEpochMs: searchFetchedAtEpochMs, timeZone: searchTimeZone))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if stops.isEmpty {
                    Text(message)
                        .foregroundStyle(.secondary)
                }
                if stopsTruncated {
                    Text(L10n.t("search_stops_truncated"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    Button(loadingMore ? L10n.t("search_loading") : L10n.t("search_load_more")) {
                        Task { await loadMoreStops() }
                    }
                    .disabled(loadingMore)
                }
                let markers = searchStopMarkers(stops)
                if !markers.isEmpty {
                    SearchStopsMap(markers: markers, selectedStopId: $selectedStopId)
                    Text(L10n.t("plan_map_note"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    if let selected = stops.first(where: { $0.id == selectedStopId }),
                       publishedStopCoordinate(selected.lat, selected.lon) != nil {
                        Text(selected.name)
                            .font(.headline)
                        Button(L10n.format("plan_use_stop_as", selected.name, role)) {
                            onPick(selected)
                        }
                        Button(L10n.t("action_close")) {
                            selectedStopId = nil
                        }
                    }
                }
                if !stops.isEmpty {
                    ForEach(stops) { stop in
                        PlannerStopPickerRow(
                            stop: stop,
                            role: role,
                            next: pickerNext[stop.id],
                            onPick: onPick
                        )
                    }
                }
            }
            .navigationTitle(title)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_cancel")) { dismiss() }
                }
            }
        }
    }

    @MainActor
    private func search(_ raw: String) async {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else {
            stops = []
            pickerNext = [:]
            stopsTruncated = false // pragma: allowlist secret
            fetchedStopCount = 0
            searchSource = .network
            searchFetchedAtEpochMs = 0
            searchTimeZone = nil
            message = L10n.t("plan_min_chars")
            return
        }
        message = L10n.t("search_loading")
        do {
            try await Task.sleep(nanoseconds: 250_000_000)
            let fetch = try await ScheduleService.shared.search(query: trimmed)
            let response = fetch.data
            searchSource = fetch.source
            searchFetchedAtEpochMs = fetch.fetchedAtEpochMs
            searchTimeZone = searchCacheTimeZone(response.stops)
            stops = response.stops.filter { publishedStopCoordinate($0.lat, $0.lon) != nil }
            selectedStopId = nil
            stopsTruncated = response.stopsTruncated == true
            fetchedStopCount = response.stops.count
            pickerNext = Dictionary(uniqueKeysWithValues: stops.prefix(20).map { ($0.id, SearchStopNext.loading) })
            message = stops.isEmpty ? L10n.format("plan_no_stop_match", trimmed) : ""
            await loadPickerNext(stops)
        } catch is CancellationError {
            return
        } catch {
            stops = []
            pickerNext = [:]
            stopsTruncated = false // pragma: allowlist secret
            fetchedStopCount = 0
            searchSource = .network
            searchFetchedAtEpochMs = 0
            searchTimeZone = nil
            message = error.localizedDescription
        }
    }

    @MainActor
    private func loadMoreStops() async {
        guard !loadingMore, stopsTruncated, fetchedStopCount <= 10_000 else { return }
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else { return }
        loadingMore = true
        defer { loadingMore = false } // pragma: allowlist secret
        do {
            let fetch = try await ScheduleService.shared.search(
                query: trimmed,
                stopOffset: fetchedStopCount
            )
            let response = fetch.data
            guard query.trimmingCharacters(in: .whitespacesAndNewlines) == trimmed else { return }
            if fetch.source.isFromCache {
                searchSource = fetch.source
                if searchFetchedAtEpochMs == 0 {
                    searchFetchedAtEpochMs = fetch.fetchedAtEpochMs
                }
            }
            let seen = Set(stops.map(\.id))
            let extra = response.stops.filter { publishedStopCoordinate($0.lat, $0.lon) != nil && !seen.contains($0.id) }
            stops.append(contentsOf: extra)
            searchTimeZone = searchCacheTimeZone(stops)
            fetchedStopCount += response.stops.count
            stopsTruncated = response.stopsTruncated == true
            for stop in stops.prefix(20) where pickerNext[stop.id] == nil {
                pickerNext[stop.id] = .loading
            }
            await loadPickerNext(stops)
            if stops.isEmpty {
                message = L10n.format("plan_no_stop_match", trimmed)
            }
        } catch {
            message = error.localizedDescription
        }
    }

    @MainActor
    private func loadPickerNext(_ stops: [SearchStopHit]) async {
        for stop in stops.prefix(20) {
            if case .ready = pickerNext[stop.id] { continue }
            if case .unavailable = pickerNext[stop.id] { continue }
            do {
                let fetch = try await ScheduleService.shared.stopDepartures(stopId: stop.id)
                pickerNext[stop.id] = .ready(
                    fetch.data.departures.first,
                    fromCache: fetch.source == .cache || fetch.source == .stale,
                    fetchedAtEpochMs: fetch.fetchedAtEpochMs,
                    timeZone: fetch.data.timeZone
                )
            } catch {
                pickerNext[stop.id] = .unavailable
            }
        }
    }
}

private struct PlannerStopPickerRow: View {
    let stop: SearchStopHit
    let role: String
    let next: SearchStopNext?
    let onPick: (SearchStopHit) -> Void

    var body: some View {
        Button {
            onPick(stop)
        } label: {
            PlannerStopPickerLabel(stop: stop, next: next)
        }
        .disabled(publishedStopCoordinate(stop.lat, stop.lon) == nil)
        .accessibilityLabel(accessibilityText)
    }

    private var accessibilityText: String {
        var parts: [String] = [L10n.format("plan_use_stop_as", stop.name, role)]
        if let nextLine = searchNextDepartureLine(next) { parts.append(nextLine) }
        if let tripId = searchNextTripIdLabel(next) { parts.append(tripId) }
        if let routeId = searchNextRouteIdLabel(next) { parts.append(routeId) }
        if let planned = searchNextOvernightPlanned(next) {
            parts.append(L10n.format("planned_named", planned))
        }
        if let translated = publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName) {
            parts.append(translated)
        }
        if let code = publishedStopCodeLabel(stop.stopCode) { parts.append(code) }
        if let platform = publishedPlatformLabel(stop.platformCode) { parts.append(platform) }
        if let timeZone = stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
            parts.append(L10n.format("timezone_value", timeZone))
        }
        if let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
            parts.append(L10n.format("label_external_id_value", externalId))
        }
        if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
            parts.append(L10n.format("label_snapshot_value", snapshotId))
        }
        parts.append(stop.providerId)
        return parts.joined(separator: ". ")
    }
}

private struct PlannerStopPickerLabel: View {
    let stop: SearchStopHit
    let next: SearchStopNext?

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(stop.name)
            caption(searchNextDepartureLine(next))
            caption(searchNextTripIdLabel(next))
            caption(searchNextRouteIdLabel(next))
            if let planned = searchNextOvernightPlanned(next) {
                caption(L10n.format("planned_named", planned))
            }
            caption(publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName))
            caption(publishedStopCodeLabel(stop.stopCode))
            caption(publishedPlatformLabel(stop.platformCode))
            if let timeZone = stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                caption(L10n.format("timezone_value", timeZone))
            }
            if let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                caption(L10n.format("label_external_id_value", externalId))
            }
            if let snapshotId = stop.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                caption(L10n.format("label_snapshot_value", snapshotId))
            }
            Text(stop.providerId)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
    }

    @ViewBuilder
    private func caption(_ text: String?) -> some View {
        if let text {
            Text(text)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
    }
}

private enum PlanWhen: String, CaseIterable, Identifiable {
    case leaveNow = "Leave now"
    case departAt = "Depart at"
    case arriveBy = "Arrive by"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .leaveNow: return L10n.t("plan_leave_now")
        case .departAt: return L10n.t("plan_depart_at")
        case .arriveBy: return L10n.t("plan_arrive_by")
        }
    }
}

struct JourneyPlannerScreen: View {
    @State private var favourites = DeviceFavouritesStore.shared
    @State private var from = ApiEnvironment.demoOrigin
    @State private var to = ApiEnvironment.demoDestination
    @State private var fromNote = L10n.t("nearby_demo_pin_note")
    @State private var toNote = L10n.t("nearby_demo_pin_note")
    @State private var planWhen: PlanWhen = .leaveNow
    @State private var when = JourneyPlannerScreen.defaultPlanDate()
    @State private var phase: LoadPhase<JourneyPlanResponse>? = nil
    @State private var picking: EndpointTarget?
    @State private var disruptionNote: String?
    @State private var matchedAlerts: [ServiceAlert] = []
    @StateObject private var location = LocationPermissionModel()

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                ScrollView {
                    form
                }
                results
            }
            .navigationTitle(L10n.t("plan_title_short"))
            .sheet(item: $picking) { target in
                PlannerStopPicker(
                    title: target == .from ? L10n.t("plan_choose_origin") : L10n.t("plan_choose_destination"),
                    role: target == .from ? L10n.t("plan_from_label") : L10n.t("plan_to_label")
                ) { stop in
                    guard let coordinate = publishedStopCoordinate(stop.lat, stop.lon) else { return }
                    let note = stopNote(stop)
                    let place = DemoCoordinate(
                        lat: coordinate.0,
                        lon: coordinate.1,
                        label: stop.name,
                        stopId: stop.id,
                        providerId: stop.providerId
                    )
                    if target == .from {
                        from = place
                        fromNote = note
                    } else {
                        to = place
                        toNote = note
                    }
                    phase = nil
                    picking = nil
                }
            }
            .onChange(of: location.deviceOrigin) { _, origin in
                guard let origin else { return }
                from = origin
                fromNote = L10n.t("plan_oneshot_note")
                phase = nil
                disruptionNote = nil
                matchedAlerts = []
            }
        }
    }

    private var form: some View {
        VStack(alignment: .leading, spacing: 12) {
            endpointCard(title: L10n.t("plan_from_label"), coordinate: from, note: fromNote)
            Button(L10n.t("plan_choose_origin")) { picking = .from }
            Button(L10n.t("plan_use_location_origin")) { location.requestOneShotLocation() }
            if case .denied = location.status {
                Text(L10n.t("plan_location_denied"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if case .restricted = location.status {
                Text(L10n.t("plan_location_restricted"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if case .failed(let message) = location.status {
                Text(localizedKnownCopy(message))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            endpointCard(title: L10n.t("plan_to_label"), coordinate: to, note: toNote)
            Button(L10n.t("plan_choose_destination")) { picking = .to }
            if let stopId = to.stopId, !stopId.isEmpty, publishedStopCoordinate(to.lat, to.lon) != nil {
                Button(favourites.containsDestination(stopId) ? L10n.t("stop_remove_destination") : L10n.t("stop_save_destination")) {
                    favourites.toggleDestination(
                        id: stopId,
                        name: to.label,
                        stopId: stopId,
                        lat: publishedStopCoordinate(to.lat, to.lon)?.0,
                        lon: publishedStopCoordinate(to.lat, to.lon)?.1
                    )
                }
                .accessibilityLabel(
                    favourites.containsDestination(stopId)
                        ? L10n.format("remove_destination_named", to.label)
                        : L10n.format("save_destination_named", to.label)
                )
            }
            Button {
                swap(&from, &to)
                swap(&fromNote, &toNote)
                phase = nil
            } label: {
                Label(L10n.t("plan_swap"), systemImage: "arrow.up.arrow.down")
            }
            .accessibilityHint(L10n.t("plan_swap_a11y"))
            Picker(L10n.t("plan_when"), selection: $planWhen) {
                ForEach(PlanWhen.allCases) { option in
                    Text(option.title).tag(option)
                }
            }
            .pickerStyle(.segmented)
            .accessibilityLabel(L10n.t("plan_when_a11y"))
            if planWhen != .leaveNow {
                DatePicker(
                    L10n.t("plan_clock_label"),
                    selection: $when,
                    displayedComponents: [.date, .hourAndMinute]
                )
                .environment(\.timeZone, TimeZone(identifier: "Europe/Dublin") ?? .gmt)
            }
            Button {
                Task { await plan() }
            } label: {
                Label(L10n.t("plan_journey"), systemImage: "arrow.triangle.swap")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(VoyneloColors.accent) // pragma: allowlist secret
            .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
            .accessibilityHint(L10n.format("plan_journey_a11y", from.label, to.label))
            Text(L10n.t("plan_intro_ios"))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .padding()
    }

    private func endpointCard(title: String, coordinate: DemoCoordinate, note: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(localizedKnownCopy(coordinate.label))
                .font(.subheadline.weight(.medium))
            Text(String(format: "%.5f, %.5f", coordinate.lat, coordinate.lon))
                .font(.caption.monospacedDigit())
                .foregroundStyle(.secondary)
            Text(localizedKnownCopy(note))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 10, style: .continuous)) // pragma: allowlist secret
        .accessibilityElement(children: .combine)
            .accessibilityLabel(
                [
                    "\(title): \(localizedKnownCopy(coordinate.label))",
                    String(format: "%.5f, %.5f", coordinate.lat, coordinate.lon),
                    localizedKnownCopy(note),
                ]
                .joined(separator: ". ")
            )
    }

    @ViewBuilder
    private var results: some View {
        switch phase {
        case nil:
            EmptyStateView(
                title: L10n.t("plan_ready_title"),
                detail: L10n.t("plan_ready_detail")
            )
        case .loading:
            LoadingView(message: L10n.t("plan_loading"))
        case .empty(let title, let detail):
            EmptyStateView(title: title, detail: detail)
        case .offline(let message):
            OfflineStateView(message: message) {
                Task { await plan() }
            }
        case .error(let message):
            ErrorStateView(title: L10n.t("plan_failed"), message: localizedKnownCopy(message)) {
                Task { await plan() }
            }
        case .content(let response):
            planResultList(response)
        }
    }

    @ViewBuilder
    private func planResultList(_ response: JourneyPlanResponse) -> some View {
        switch response.status.uppercased() {
        case "ITINERARIES":
            if response.itineraries.isEmpty {
                EmptyStateView(
                    title: L10n.t("plan_no_itineraries"),
                    detail: response.reason ?? L10n.t("plan_empty_itineraries")
                )
            } else {
                List {
                    Section(L10n.t("plan_disruptions")) {
                        if let disruptionNote {
                            Text(disruptionNote)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if matchedAlerts.isEmpty, disruptionNote != nil, disruptionNote != L10n.t("plan_loading_disruptions") {
                            Text(L10n.t("plan_absence_not_clear"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        ForEach(matchedAlerts) { alert in
                            VStack(alignment: .leading, spacing: 2) {
                                Text(alert.headerText ?? alert.entityId)
                                if !alert.routeDisplayLabels.isEmpty {
                                    Text(L10n.format("routes_list", alert.routeDisplayLabels.joined(separator: ", ")))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach((alert.informedRoutes ?? []).compactMap { route -> String? in
                                    let name = route.longName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                                    return name.isEmpty ? nil : name
                                }, id: \.self) { longName in
                                    Text(longName)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach((alert.informedRoutes ?? []).compactMap { route -> String? in
                                    publishedAgencyName(route.agencyName)
                                }, id: \.self) { agencyName in
                                    Text(agencyName)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach((alert.informedRoutes ?? []).compactMap { route -> String? in
                                    publishedAgencyUrl(route.agencyUrl)
                                }, id: \.self) { agencyUrl in
                                    Text(L10n.format("agency_url_value", agencyUrl))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach((alert.informedRoutes ?? []).compactMap { route -> String? in
                                    publishedAgencyLang(route.agencyLang)
                                }, id: \.self) { agencyLang in
                                    Text(L10n.format("agency_lang_value", agencyLang))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach((alert.informedRoutes ?? []).compactMap { route -> String? in
                                    let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                                    return externalId.isEmpty ? nil : externalId
                                }, id: \.self) { externalId in
                                    Text(L10n.format("label_external_id_value", externalId))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                if !alert.stopDisplayLabels.isEmpty {
                                    Text(L10n.format("stops_list", alert.stopDisplayLabels.joined(separator: ", ")))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach((alert.informedStops ?? []).compactMap { stop -> String? in
                                    let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                                    return externalId.isEmpty ? nil : externalId
                                }, id: \.self) { externalId in
                                    Text(L10n.format("label_external_id_value", externalId))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                ForEach(alert.informedRoutes ?? [], id: \.id) { route in
                                    let routeId = route.id.trimmingCharacters(in: .whitespacesAndNewlines)
                                    if !routeId.isEmpty {
                                        NavigationLink {
                                            RouteDetailScreen(routeId: routeId, titleHint: route.shortName)
                                        } label: {
                                            Text(L10n.format("alert_open_route", {
                                                let shortName = route.shortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                                                return shortName.isEmpty ? routeId : shortName
                                            }()))
                                        }
                                    }
                                }
                                ForEach(alert.informedStops ?? [], id: \.id) { stop in
                                    let stopId = stop.id.trimmingCharacters(in: .whitespacesAndNewlines)
                                    if !stopId.isEmpty {
                                        let stopName = {
                                            let name = stop.name?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                                            return name.isEmpty ? stopId : name
                                        }()
                                        NavigationLink {
                                            StopDetailScreen(stopId: stopId, stopName: stopName)
                                        } label: {
                                            Text(L10n.format("alert_open_stop", stopName))
                                        }
                                    }
                                }
                                if let effect = publishedAlertEffectLabel(alert.effect) {
                                    Text(L10n.format("plan_effect", effect))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                if let source = alert.sourceTimestamp, !source.isEmpty {
                                    Text(L10n.format("source_received", source, alert.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }
                                if let provenance = publishedProvenanceLabel(alert.provenance) {
                                    Text(provenance)
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                    ForEach(Array(response.itineraries.enumerated()), id: \.offset) { index, itinerary in
                        Section(itineraryTitle(index: index, itinerary: itinerary)) {
                            if let window = clockWindow(start: itinerary.startTime, end: itinerary.endTime, timeZone: itineraryClockTimeZone(itinerary)) {
                                Text(window)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            if let planned = isoWindow(start: itinerary.startTime, end: itinerary.endTime) {
                                Text(L10n.format("plan_planned_iso", planned.0, planned.1))
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            if !itinerary.legs.contains(where: { $0.freshness == "CANCELLED" }),
                               let estimatedEnd = itinerary.estimatedEndTime,
                               let estimatedClock = formatClock(estimatedEnd, timeZone: itineraryClockTimeZone(itinerary)),
                               let estimatedDuration = itinerary.estimatedDurationSeconds {
                                Text(L10n.format("plan_estimated_arrival", estimatedClock, formatDuration(estimatedDuration)))
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            if !itinerary.legs.contains(where: { $0.freshness == "CANCELLED" }),
                               let estimatedEnd = itinerary.estimatedEndTime?.trimmingCharacters(in: .whitespacesAndNewlines),
                               !estimatedEnd.isEmpty {
                                Text(L10n.format("plan_estimated_arrival_iso", estimatedEnd))
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            if itinerary.estimatedMissesArriveBy == true {
                                Text(L10n.t("plan_estimated_misses_arrive_by"))
                                    .font(.caption)
                                    .foregroundStyle(.red)
                            }
                            itineraryGeometry(itinerary)
                            if itinerary.legs.contains(where: { $0.freshness == "CANCELLED" }) {
                                Text(L10n.t("plan_itinerary_cancelled"))
                                    .font(.subheadline)
                                    .foregroundStyle(.red)
                            }
                            ForEach(itinerary.legs) { leg in
                                VStack(alignment: .leading, spacing: 4) {
                                    if let shortName = leg.routeShortName?.trimmingCharacters(in: .whitespacesAndNewlines), !shortName.isEmpty {
                                        RouteBadge(label: shortName, color: leg.color, textColor: leg.textColor)
                                    }
                                    Text(legTitle(leg))
                                        .font(.headline)
                                    Text("\(leg.fromName ?? L10n.t("plan_leg_origin")) → \(leg.toName ?? L10n.t("plan_leg_destination"))")
                                        .font(.subheadline)
                                        .foregroundStyle(.secondary)
                                    if let headsign = leg.headsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
                                        Text(headsign)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let longName = publishedRouteLongName(leg.routeLongName) {
                                        Text(longName)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyName = publishedAgencyName(leg.agencyName) {
                                        Text(agencyName)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyUrl = publishedAgencyUrl(leg.agencyUrl) {
                                        Text(L10n.format("agency_url_value", agencyUrl))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let agencyLang = publishedAgencyLang(leg.agencyLang) {
                                        Text(L10n.format("agency_lang_value", agencyLang))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let tripName = publishedTripShortName(leg.tripShortName) {
                                        Text(tripName)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let block = publishedBlockIdLabel(leg.blockId) {
                                        Text(block)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let label = publishedWheelchairLabel(leg.wheelchairAccessible) {
                                        Text(label)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let label = publishedBikesLabel(leg.bikesAllowed) {
                                        Text(label)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let label = publishedServiceExceptionLabel(leg.serviceException) {
                                        Text(label)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let label = publishedServiceDaysLabel(leg.serviceDays) {
                                        Text(label)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let label = publishedServiceDatesLabel(leg.serviceStartDate, leg.serviceEndDate) {
                                        Text(label)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let dates = publishedServiceDateList(leg.addedServiceDates) {
                                        Text(L10n.format("service_added_dates", dates))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let dates = publishedServiceDateList(leg.removedServiceDates) {
                                        Text(L10n.format("service_removed_dates", dates))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if leg.serviceExceptionsTruncated == true { // pragma: allowlist secret
                                        Text(L10n.t("service_exceptions_truncated"))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let provenance = publishedProvenanceLabel(leg.provenance) {
                                        Text(provenance)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timeZone = leg.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                                        Text(L10n.format("timezone_value", timeZone))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if leg.operatesOnServiceDate == false { // pragma: allowlist secret
                                        Text(L10n.t("trip_not_operating"))
                                            .font(.caption)
                                            .foregroundStyle(.red)
                                    }
                                    if let platform = leg.fromPlatformCode?.trimmingCharacters(in: .whitespacesAndNewlines), !platform.isEmpty {
                                        Text(L10n.format("plan_board_platform", platform))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let platform = leg.toPlatformCode?.trimmingCharacters(in: .whitespacesAndNewlines), !platform.isEmpty {
                                        Text(L10n.format("plan_alight_platform", platform))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let code = publishedStopCodeLabel(leg.fromStopCode) {
                                        Text(code)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let code = publishedStopCodeLabel(leg.toStopCode) {
                                        Text(code)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let stopId = leg.fromCanonicalStopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
                                        Text(stopId)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let stopId = leg.toCanonicalStopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
                                        Text(stopId)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let routeId = leg.canonicalRouteId?.trimmingCharacters(in: .whitespacesAndNewlines), !routeId.isEmpty {
                                        Text(routeId)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let externalId = leg.routeExternalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                                        Text(L10n.format("label_external_id_value", externalId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let providerId = leg.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
                                        Text(L10n.format("label_provider_value", providerId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let feedId = leg.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
                                        Text(L10n.format("label_feed_value", feedId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let tripId = leg.canonicalTripId?.trimmingCharacters(in: .whitespacesAndNewlines), !tripId.isEmpty {
                                        Text(tripId)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let headsign = leg.fromStopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
                                        Text(L10n.format("plan_board_stop_headsign", headsign))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let headsign = leg.toStopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
                                        Text(L10n.format("plan_alight_stop_headsign", headsign))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let arrival = publishedDistinctArrival(leg.fromArrivalTime, leg.fromDepartureTime) {
                                        Text(L10n.format("plan_board_arrives", arrival))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let arrival = publishedDistinctArrival(leg.toArrivalTime, leg.toDepartureTime) {
                                        Text(L10n.format("plan_alight_arrives", arrival))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let planned = publishedDistinctPlanned(leg.fromPlannedDepartureAt, leg.startTime) {
                                        Text(L10n.format("plan_board_planned", planned))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let planned = publishedDistinctPlanned(leg.toPlannedArrivalAt, leg.endTime) {
                                        Text(L10n.format("plan_alight_planned", planned))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if leg.intermediateStopsTruncated == true {
                                        Text(L10n.t("plan_intermediate_truncated"))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let translated = publishedTranslatedStopNameLabel(leg.fromName, leg.fromTranslatedStopName) {
                                        Text(translated)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let translated = publishedTranslatedStopNameLabel(leg.toName, leg.toTranslatedStopName) {
                                        Text(translated)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let directionId = leg.directionId {
                                        Text(L10n.format("route_direction", String(directionId)))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let pickup = publishedPickupLabel(leg.fromPickupType) {
                                        Text(L10n.format("plan_board_pickup", pickup))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let dropOff = publishedDropOffLabel(leg.fromDropOffType) {
                                        Text(L10n.format("plan_board_drop_off", dropOff))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let dropOff = publishedDropOffLabel(leg.toDropOffType) {
                                        Text(L10n.format("plan_alight_drop_off", dropOff))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let pickup = publishedPickupLabel(leg.toPickupType) {
                                        Text(L10n.format("plan_alight_pickup", pickup))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timepoint = publishedApproximateTimepointLabel(leg.fromTimepoint) {
                                        Text(L10n.format("plan_board_timepoint", timepoint))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timepoint = publishedApproximateTimepointLabel(leg.toTimepoint) {
                                        Text(L10n.format("plan_alight_timepoint", timepoint))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    Text(legDetail(leg))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                    if let countdown = plannerLegCountdownLabel(leg) {
                                        Text(countdown)
                                            .font(.caption)
                                    }
                                    if let planned = isoWindow(start: leg.startTime, end: leg.endTime) {
                                        Text(L10n.format("plan_planned_iso", planned.0, planned.1))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let freshness = leg.freshness?.trimmingCharacters(in: .whitespacesAndNewlines), !freshness.isEmpty {
                                        FreshnessBadge(freshness: ObservationFreshness(raw: freshness))
                                    }
                                    if leg.freshness == "CANCELLED" {
                                        Text(L10n.format("plan_leg_cancelled", legDetail(leg)))
                                            .font(.caption)
                                            .foregroundStyle(.red)
                                    } else if let estimated = estimatedWindow(leg), let delay = leg.delaySeconds, delay > 0 {
                                        Text(L10n.format("plan_leg_delayed", estimated, (delay + 59) / 60))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if leg.freshness != "CANCELLED",
                                       let estimated = isoWindow(start: leg.estimatedStartTime, end: leg.estimatedEndTime) {
                                        Text(L10n.format("plan_estimated_iso", estimated.0, estimated.1))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let source = leg.sourceTimestamp, !source.isEmpty {
                                        Text(L10n.format("source_received", source, leg.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                                .accessibilityElement(children: .combine)
                                .accessibilityLabel(legAccessibilityLabel(leg))
                                if let stopId = leg.fromCanonicalStopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
                                    NavigationLink {
                                        StopDetailScreen(
                                            stopId: stopId,
                                            stopName: leg.fromName,
                                            serviceDate: leg.serviceDate ?? planServiceDate(itineraryStart: leg.startTime ?? itinerary.startTime, timeZone: leg.timeZone ?? itineraryClockTimeZone(itinerary))
                                        )
                                    } label: {
                                        Text(L10n.t("plan_open_board_stop"))
                                    }
                                }
                                ForEach(leg.intermediateStops ?? [], id: \.stopSequence) { stop in
                                    intermediateStopRow(
                                        stop,
                                        timeZone: leg.timeZone,
                                        serviceDate: leg.serviceDate ?? planServiceDate(itineraryStart: leg.startTime ?? itinerary.startTime, timeZone: leg.timeZone ?? itineraryClockTimeZone(itinerary))
                                    )
                                }
                                if let stopId = leg.toCanonicalStopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
                                    NavigationLink {
                                        StopDetailScreen(
                                            stopId: stopId,
                                            stopName: leg.toName,
                                            serviceDate: leg.serviceDate ?? planServiceDate(itineraryStart: leg.startTime ?? itinerary.startTime, timeZone: leg.timeZone ?? itineraryClockTimeZone(itinerary))
                                        )
                                    } label: {
                                        Text(L10n.t("plan_open_alight_stop"))
                                    }
                                }
                                if let routeId = leg.canonicalRouteId?.trimmingCharacters(in: .whitespacesAndNewlines), !routeId.isEmpty {
                                    NavigationLink {
                                        RouteDetailScreen(
                                            routeId: routeId,
                                            titleHint: leg.routeShortName,
                                            serviceDate: leg.serviceDate ?? planServiceDate(itineraryStart: leg.startTime ?? itinerary.startTime, timeZone: leg.timeZone ?? itineraryClockTimeZone(itinerary))
                                        )
                                    } label: {
                                        Text(L10n.t("plan_open_route"))
                                    }
                                }
                                if let canonicalTripId = leg.canonicalTripId, !canonicalTripId.isEmpty {
                                    NavigationLink {
                                        TripDetailScreen(
                                            tripId: canonicalTripId,
                                            serviceDate: leg.serviceDate ?? planServiceDate(itineraryStart: leg.startTime ?? itinerary.startTime, timeZone: leg.timeZone ?? itineraryClockTimeZone(itinerary))
                                        )
                                    } label: {
                                        Text(L10n.t("plan_open_trip"))
                                    }
                                }
                            }
                        }
                    }
                }
                .listStyle(.insetGrouped)
            }
        case "NO_ROUTE":
            EmptyStateView(
                title: L10n.t("plan_no_route"),
                detail: response.reason ?? L10n.t("plan_no_route_body")
            )
        case "UNAVAILABLE":
            ErrorStateView(
                title: L10n.t("plan_unavailable"),
                message: response.reason
                    ?? L10n.t("plan_unavailable_body"),
                retry: { Task { await plan() } }
            )
        default:
            ErrorStateView(
                title: L10n.t("plan_unexpected"),
                message: L10n.format("plan_unexpected_status", response.status, response.reason ?? ""),
                retry: { Task { await plan() } }
            )
        }
    }

    private func itineraryTitle(index: Int, itinerary: JourneyItinerary) -> String {
        let transfers = itinerary.numberOfTransfers.map { L10n.format("plan_transfers", $0) } ?? ""
        return L10n.format("plan_option", index + 1, formatDuration(itinerary.durationSeconds), transfers)
    }

    private func legTitle(_ leg: JourneyLeg) -> String {
        let mode = publishedModeLabel(leg.mode) ?? leg.mode
        if let route = leg.routeShortName, !route.isEmpty {
            return "\(mode) \(route)"
        }
        return mode
    }

    private func planServiceDate(itineraryStart: String?, timeZone: String? = nil) -> String {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: plannerDisplayTimeZone(timeZone)) ?? .gmt
        formatter.dateFormat = "yyyy-MM-dd"
        if let itineraryStart, let start = ISO8601DateFormatter().date(from: itineraryStart) {
            return formatter.string(from: start)
        }
        if planWhen == .leaveNow {
            return formatter.string(from: Date())
        }
        return formatter.string(from: when)
    }


    @ViewBuilder
    private func intermediateStopRow(_ stop: JourneyIntermediateStop, timeZone: String?, serviceDate: String?) -> some View {
        let clock = publishedIntermediateClock(stop)
        if let clock {
            Text(L10n.format("plan_intermediate_stop", stop.name, clock))
                .font(.caption)
                .foregroundStyle(.secondary)
        } else {
            Text(L10n.format("plan_intermediate_stop_name", stop.name))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let arrival = publishedDistinctArrival(stop.arrivalTime, stop.departureTime) {
            Text(L10n.format("arrival_differs", arrival))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let planned = publishedOvernightPlanned(stop.departureTime ?? stop.arrivalTime, stop.plannedDepartureAt ?? stop.plannedArrivalAt) {
            Text(L10n.format("plan_intermediate_planned", planned))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let code = publishedStopCodeLabel(stop.stopCode) {
            Text(code)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if !stop.id.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            Text(stop.id)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let pickup = publishedPickupLabel(stop.pickupType) {
            Text(pickup)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let dropOff = publishedDropOffLabel(stop.dropOffType) {
            Text(dropOff)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let timepoint = publishedApproximateTimepointLabel(stop.timepoint) {
            Text(timepoint)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let translated = publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName) {
            Text(translated)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let headsign = stop.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
            Text(L10n.format("stop_headsign_value", headsign))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let countdown = plannerIntermediateCountdownLabel(stop) {
            Text(countdown)
                .font(.caption)
        }
        if let estimated = stop.estimatedDepartureAt ?? stop.estimatedArrivalAt,
           let clock = formatClock(estimated, timeZone: timeZone) {
            Text(L10n.format("plan_intermediate_estimated", clock))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let freshness = stop.freshness?.trimmingCharacters(in: .whitespacesAndNewlines), !freshness.isEmpty {
            FreshnessBadge(freshness: ObservationFreshness(raw: freshness))
        }
        if let provenance = publishedProvenanceLabel(stop.provenance) {
            Text(provenance)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        if let source = stop.sourceTimestamp?.trimmingCharacters(in: .whitespacesAndNewlines), !source.isEmpty {
            Text(L10n.format("source_received", source, stop.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        let stopId = stop.id.trimmingCharacters(in: .whitespacesAndNewlines)
        if !stopId.isEmpty {
            NavigationLink {
                StopDetailScreen(stopId: stopId, stopName: stop.name, serviceDate: serviceDate)
            } label: {
                Text(L10n.format("plan_open_intermediate_stop", stop.name))
            }
        }
    }

    private func publishedIntermediateClock(_ stop: JourneyIntermediateStop) -> String? {
        let departure = stop.departureTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        if !departure.isEmpty { return departure } // pragma: allowlist secret
        let arrival = stop.arrivalTime?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        if !arrival.isEmpty { return arrival } // pragma: allowlist secret
        return nil
    }

    private func legDetail(_ leg: JourneyLeg) -> String {
        let duration = formatDuration(leg.durationSeconds)
        if let window = clockWindow(start: leg.startTime, end: leg.endTime, timeZone: leg.timeZone) {
            return "\(duration) · \(window)"
        }
        return duration
    }

    private func legAccessibilityLabel(_ leg: JourneyLeg) -> String {
        var parts = [
            L10n.format(
                "plan_leg_a11y",
                legTitle(leg),
                leg.fromName ?? L10n.t("plan_leg_origin"),
                leg.toName ?? L10n.t("plan_leg_destination"),
                legDetail(leg)
            )
        ]
        if let headsign = leg.headsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
            parts.append(headsign)
        }
        if let longName = publishedRouteLongName(leg.routeLongName) { parts.append(longName) }
        if let agencyName = publishedAgencyName(leg.agencyName) { parts.append(agencyName) }
        if let agencyUrl = publishedAgencyUrl(leg.agencyUrl) {
            parts.append(L10n.format("agency_url_value", agencyUrl))
        }
        if let agencyLang = publishedAgencyLang(leg.agencyLang) {
            parts.append(L10n.format("agency_lang_value", agencyLang))
        }
        if let tripName = publishedTripShortName(leg.tripShortName) { parts.append(tripName) }
        if let block = publishedBlockIdLabel(leg.blockId) { parts.append(block) }
        if let label = publishedWheelchairLabel(leg.wheelchairAccessible) { parts.append(label) }
        if let label = publishedBikesLabel(leg.bikesAllowed) { parts.append(label) }
        if let label = publishedServiceExceptionLabel(leg.serviceException) { parts.append(label) }
        if let label = publishedServiceDaysLabel(leg.serviceDays) { parts.append(label) }
        if let label = publishedServiceDatesLabel(leg.serviceStartDate, leg.serviceEndDate) { parts.append(label) }
        if let dates = publishedServiceDateList(leg.addedServiceDates) {
            parts.append(L10n.format("service_added_dates", dates))
        }
        if let dates = publishedServiceDateList(leg.removedServiceDates) {
            parts.append(L10n.format("service_removed_dates", dates))
        }
        if leg.serviceExceptionsTruncated == true { // pragma: allowlist secret
            parts.append(L10n.t("service_exceptions_truncated"))
        }
        if let provenance = publishedProvenanceLabel(leg.provenance) { parts.append(provenance) }
        if let timeZone = leg.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
            parts.append(L10n.format("timezone_value", timeZone))
        }
        if leg.operatesOnServiceDate == false { // pragma: allowlist secret
            parts.append(L10n.t("trip_not_operating"))
        }
        if let platform = leg.fromPlatformCode?.trimmingCharacters(in: .whitespacesAndNewlines), !platform.isEmpty {
            parts.append(L10n.format("plan_board_platform", platform))
        }
        if let platform = leg.toPlatformCode?.trimmingCharacters(in: .whitespacesAndNewlines), !platform.isEmpty {
            parts.append(L10n.format("plan_alight_platform", platform))
        }
        if let code = publishedStopCodeLabel(leg.fromStopCode) { parts.append(code) }
        if let code = publishedStopCodeLabel(leg.toStopCode) { parts.append(code) }
        if let stopId = leg.fromCanonicalStopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
            parts.append(stopId)
        }
        if let stopId = leg.toCanonicalStopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
            parts.append(stopId)
        }
        if let routeId = leg.canonicalRouteId?.trimmingCharacters(in: .whitespacesAndNewlines), !routeId.isEmpty {
            parts.append(routeId)
        }
        if let externalId = leg.routeExternalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
            parts.append(L10n.format("label_external_id_value", externalId))
        }
        if let providerId = leg.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
            parts.append(L10n.format("label_provider_value", providerId))
        }
        if let feedId = leg.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
            parts.append(L10n.format("label_feed_value", feedId))
        }
        if let tripId = leg.canonicalTripId?.trimmingCharacters(in: .whitespacesAndNewlines), !tripId.isEmpty {
            parts.append(tripId)
        }
        if let headsign = leg.fromStopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
            parts.append(L10n.format("plan_board_stop_headsign", headsign))
        }
        if let headsign = leg.toStopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines), !headsign.isEmpty {
            parts.append(L10n.format("plan_alight_stop_headsign", headsign))
        }
        if let arrival = publishedDistinctArrival(leg.fromArrivalTime, leg.fromDepartureTime) {
            parts.append(L10n.format("plan_board_arrives", arrival))
        }
        if let arrival = publishedDistinctArrival(leg.toArrivalTime, leg.toDepartureTime) {
            parts.append(L10n.format("plan_alight_arrives", arrival))
        }
        if let planned = publishedDistinctPlanned(leg.fromPlannedDepartureAt, leg.startTime) {
            parts.append(L10n.format("plan_board_planned", planned))
        }
        if let planned = publishedDistinctPlanned(leg.toPlannedArrivalAt, leg.endTime) {
            parts.append(L10n.format("plan_alight_planned", planned))
        }
        if leg.intermediateStopsTruncated == true {
            parts.append(L10n.t("plan_intermediate_truncated"))
        }
        if let translated = publishedTranslatedStopNameLabel(leg.fromName, leg.fromTranslatedStopName) {
            parts.append(translated)
        }
        if let translated = publishedTranslatedStopNameLabel(leg.toName, leg.toTranslatedStopName) {
            parts.append(translated)
        }
        if let directionId = leg.directionId {
            parts.append(L10n.format("route_direction", String(directionId)))
        }
        if let pickup = publishedPickupLabel(leg.fromPickupType) {
            parts.append(L10n.format("plan_board_pickup", pickup))
        }
        if let dropOff = publishedDropOffLabel(leg.fromDropOffType) {
            parts.append(L10n.format("plan_board_drop_off", dropOff))
        }
        if let dropOff = publishedDropOffLabel(leg.toDropOffType) {
            parts.append(L10n.format("plan_alight_drop_off", dropOff))
        }
        if let pickup = publishedPickupLabel(leg.toPickupType) {
            parts.append(L10n.format("plan_alight_pickup", pickup))
        }
        if let timepoint = publishedApproximateTimepointLabel(leg.fromTimepoint) {
            parts.append(L10n.format("plan_board_timepoint", timepoint))
        }
        if let timepoint = publishedApproximateTimepointLabel(leg.toTimepoint) {
            parts.append(L10n.format("plan_alight_timepoint", timepoint))
        }
        if let countdown = plannerLegCountdownLabel(leg) { parts.append(countdown) }
        if let planned = isoWindow(start: leg.startTime, end: leg.endTime) {
            parts.append(L10n.format("plan_planned_iso", planned.0, planned.1))
        }
        if let freshness = leg.freshness?.trimmingCharacters(in: .whitespacesAndNewlines), !freshness.isEmpty {
            parts.append(ObservationFreshness(raw: freshness).accessibilityLabel)
        }
        if leg.freshness == "CANCELLED" {
            parts.append(L10n.format("plan_leg_cancelled", legDetail(leg)))
        } else {
            if let estimated = estimatedWindow(leg), let delay = leg.delaySeconds, delay > 0 {
                parts.append(L10n.format("plan_leg_delayed", estimated, (delay + 59) / 60))
            }
            if let estimated = isoWindow(start: leg.estimatedStartTime, end: leg.estimatedEndTime) {
                parts.append(L10n.format("plan_estimated_iso", estimated.0, estimated.1))
            }
        }
        if let source = leg.sourceTimestamp, !source.isEmpty {
            parts.append(L10n.format("source_received", source, leg.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
        }
        return parts.joined(separator: ", ")
    }

    private func estimatedWindow(_ leg: JourneyLeg) -> String? {
        clockWindow(start: leg.estimatedStartTime, end: leg.estimatedEndTime, timeZone: leg.timeZone)
    }

    private func isoWindow(start: String?, end: String?) -> (String, String)? {
        let startIso = start?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let endIso = end?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard !startIso.isEmpty, !endIso.isEmpty else { return nil }
        return (startIso, endIso)
    }

    @ViewBuilder
    private func itineraryGeometry(_ itinerary: JourneyItinerary) -> some View {
        let drawableLegs = itinerary.legs.filter { leg in
            leg.publishedGeometry.filter { point in
                point.lat.isFinite && point.lon.isFinite
                    && (-90.0 ... 90.0).contains(point.lat)
                    && (-180.0 ... 180.0).contains(point.lon)
            }.count >= 2
        }
        if drawableLegs.isEmpty {
            Text(L10n.t("plan_geometry_missing"))
                .font(.caption)
                .foregroundStyle(.secondary)
        } else {
            JourneyItineraryMap(itinerary: itinerary)
                .listRowInsets(EdgeInsets())
            if itinerary.legs.contains(where: { $0.geometryTruncated == true }) {
                Text(L10n.t("plan_geometry_bounded"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if itinerary.legs.contains(where: { leg in
                publishedStopCoordinate(leg.fromLat, leg.fromLon) != nil
                    || publishedStopCoordinate(leg.toLat, leg.toLon) != nil
                    || (leg.intermediateStops ?? []).contains { publishedStopCoordinate($0.lat, $0.lon) != nil }
            }) {
                Text(L10n.t("plan_stop_markers"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private func clockWindow(start: String?, end: String?, timeZone: String?) -> String? {
        guard let startClock = formatClock(start, timeZone: timeZone), let endClock = formatClock(end, timeZone: timeZone) else {
            return nil
        }
        return L10n.format("plan_window", startClock, endClock, plannerDisplayTimeZone(timeZone))
    }

    private func formatClock(_ raw: String?, timeZone: String? = nil) -> String? {
        guard let raw, let date = ISO8601DateFormatter().date(from: raw) else {
            return nil
        }
        let formatter = DateFormatter()
        formatter.timeZone = TimeZone(identifier: plannerDisplayTimeZone(timeZone))
        formatter.dateFormat = "HH:mm"
        return formatter.string(from: date)
    }

    private func formatDuration(_ seconds: Int64) -> String {
        let total = Int(seconds)
        let minutes = total / 60
        let rem = total % 60
        if minutes >= 60 {
            return L10n.format("duration_hours_minutes", minutes / 60, minutes % 60)
        }
        if minutes > 0 {
            return rem == 0
                ? L10n.format("duration_minutes", minutes)
                : L10n.format("duration_minutes_seconds", minutes, rem)
        }
        return L10n.format("duration_seconds", rem)
    }

    @MainActor
    private func plan() async {
        phase = .loading
        disruptionNote = nil
        matchedAlerts = []
        let instant = planWhen == .leaveNow ? nil : ISO8601DateFormatter().string(from: when)
        do {
            let response = try await JourneyService.shared.plan(
                fromLat: from.lat,
                fromLon: from.lon,
                toLat: to.lat,
                toLon: to.lon,
                departAt: planWhen == .departAt ? instant : nil,
                arriveBy: planWhen == .arriveBy ? instant : nil
            )
            phase = .content(response)
            if response.status.uppercased() == "ITINERARIES" {
                await loadDisruptions(response)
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
    private func loadDisruptions(_ response: JourneyPlanResponse) async {
        disruptionNote = L10n.t("plan_loading_disruptions")
        let providers = [from.providerId, to.providerId].compactMap { $0 }
        let operators = providers.filter { !ScheduleHonesty.looksSyntheticProvider($0) }
        let providerId = operators.count == 1 ? operators[0] : ApiEnvironment.demoRealtimeProviderId
        let feedNote =
            operators.count == 1
            ? L10n.format("plan_alerts_requested", providerId)
            : L10n.t("plan_demo_alerts")
        do {
            let disruptions = try await RealtimeService.shared.disruptions()
            let operatorOnly = operators.count == 1
            let operatorLoaded =
                !operatorOnly || disruptions.feeds.contains { $0.providerId == providerId }
            let alerts = disruptions.asServiceAlertsResponse(
                providerIds: operatorOnly ? [providerId] : nil
            )
            if disruptions.isUnloaded || !operatorLoaded {
                disruptionNote = L10n.format("plan_alerts_unloaded", providerId)
                matchedAlerts = []
                return
            }
            let extraStops = [from.stopId, to.stopId].compactMap { $0 }
            var seen = Set<String>()
            matchedAlerts = response.itineraries.flatMap { itinerary in
                JourneyDisruptionMatch.matchingAlerts(alerts.alerts, legs: itinerary.legs, extraStopIds: extraStops)
            }.filter { seen.insert($0.entityId).inserted }
            let freshnessNote = L10n.format(
                "plan_feed_freshness",
                feedNote,
                ObservationFreshness(raw: alerts.freshness).displayLabel
            )
            if matchedAlerts.isEmpty {
                disruptionNote =
                    alerts.alerts.isEmpty
                    ? "\(freshnessNote) \(L10n.t("plan_alerts_empty_feed"))"
                    : "\(freshnessNote) \(L10n.t("plan_alerts_unmatched"))"
            } else {
                disruptionNote = freshnessNote
            }
        } catch {
            disruptionNote = error.localizedDescription
            matchedAlerts = []
        }
    }

    private func stopNote(_ stop: SearchStopHit) -> String {
        let source = ScheduleHonesty.looksSyntheticProvider(stop.providerId)
            ? L10n.t("plan_synthetic_pack")
            : L10n.t("plan_operator_schedule")
        return L10n.format("plan_stop_coords", source)
    }

    private static func defaultPlanDate() -> Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Dublin") ?? .gmt
        let now = Date()
        return calendar.date(bySettingHour: 9, minute: 0, second: 0, of: now) ?? now
    }
}
