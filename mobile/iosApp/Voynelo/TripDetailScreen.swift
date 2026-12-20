import SwiftUI

struct TripDetailScreen: View {
    let tripId: String
    var serviceDate: String? = nil

    @State private var phase: LoadPhase<TripDetailResponse> = .loading
    @State private var tripDate: String
    @State private var dateError: String?
    @State private var loadingMoreShape = false // pragma: allowlist secret
    @State private var loadingMoreStops = false // pragma: allowlist secret
    @State private var tripSource: ScheduleProvenance = .network
    @State private var tripFetchedAtEpochMs: Int64 = 0

    init(tripId: String, serviceDate: String? = nil) {
        self.tripId = tripId
        self.serviceDate = serviceDate
        _tripDate = State(initialValue: serviceDate ?? "")
    }

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            tripDateControls
            content
        }
        .navigationTitle(L10n.t("trip_title"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel(L10n.t("trip_refresh"))
            }
        }
        .task { await refresh() }
    }


    private var tripDateControls: some View {
        VStack(alignment: .leading, spacing: 8) {
            TextField(L10n.t("trip_date_label"), text: $tripDate)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .keyboardType(.numbersAndPunctuation)
            Text(dateError ?? L10n.t("trip_date_help"))
                .font(.caption)
                .foregroundStyle(dateError == nil ? Color.secondary : Color.red)
            HStack {
                Button(L10n.t("trip_show_date")) {
                    Task { await showTripDate() }
                }
                Button(L10n.t("trip_current_date")) {
                    tripDate = ""
                    dateError = nil
                    Task { await refresh() }
                }
            }
        }
        .padding(.horizontal)
        .padding(.vertical, 8)
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: L10n.t("loading_trip"))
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
        case .content(let trip):
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if tripSource.isFromCache {
                        ScheduleProvenanceBannerView(source: tripSource, surface: .trip)
                        Text(cachedTripTimestampLabel(fetchedAtEpochMs: tripFetchedAtEpochMs, timeZone: trip.timeZone))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Text(trip.headsign ?? trip.routeLongName ?? trip.externalId)
                        .font(.title2.weight(.semibold))
                    if let longName = trip.routeLongName?.trimmingCharacters(in: .whitespacesAndNewlines), !longName.isEmpty {
                        Text(longName)
                            .font(.body)
                    }
                    if let tripName = trip.tripShortName?.trimmingCharacters(in: .whitespacesAndNewlines), !tripName.isEmpty {
                        Text(tripName)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let block = publishedBlockIdLabel(trip.blockId) {
                        Text(block)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedWheelchairLabel(trip.wheelchairAccessible) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedBikesLabel(trip.bikesAllowed) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceExceptionLabel(trip.serviceException) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceDaysLabel(trip.serviceDays) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceDatesLabel(trip.serviceStartDate, trip.serviceEndDate) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dates = publishedServiceDateList(trip.addedServiceDates) {
                        Text(L10n.format("service_added_dates", dates))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dates = publishedServiceDateList(trip.removedServiceDates) {
                        Text(L10n.format("service_removed_dates", dates))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if trip.serviceExceptionsTruncated == true { // pragma: allowlist secret
                        Text(L10n.t("service_exceptions_truncated"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let agencyName = publishedAgencyName(trip.agencyName) {
                        Text(agencyName)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let agencyUrl = publishedAgencyUrl(trip.agencyUrl) {
                        Text(L10n.format("agency_url_value", agencyUrl))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let agencyLang = publishedAgencyLang(trip.agencyLang) {
                        Text(L10n.format("agency_lang_value", agencyLang))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    labeled(L10n.t("label_canonical_id"), trip.id)
                    if !trip.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_external_id"), trip.externalId)
                    }
                    if !trip.providerId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_provider"), trip.providerId)
                    }
                    if !trip.feedId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_feed"), trip.feedId)
                    }
                    if !trip.snapshotId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_snapshot"), trip.snapshotId)
                    }
                    if let shapeId = trip.shapeId?.trimmingCharacters(in: .whitespacesAndNewlines), !shapeId.isEmpty {
                        labeled(L10n.t("label_shape_id"), shapeId)
                    }
                    if !trip.routeId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        labeled(L10n.t("label_route"), trip.routeId)
                    }
                    if let routeExternalId = trip.routeExternalId?.trimmingCharacters(in: .whitespacesAndNewlines), !routeExternalId.isEmpty {
                        Text(L10n.format("label_external_id_value", routeExternalId))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    RouteBadge(label: trip.routeShortName ?? trip.routeId, color: trip.color, textColor: trip.textColor)
                    labeled(L10n.t("label_route"), trip.routeShortName ?? trip.routeId)
                    labeled(L10n.t("label_service"), "\(trip.serviceId) · \(trip.timeZone)")
                    labeled(L10n.t("label_mode"), publishedModeLabel(trip.mode) ?? L10n.t("mode_unknown"))
                    if let serviceDate = trip.serviceDate, !serviceDate.isEmpty {
                        labeled(L10n.t("label_service_date"), serviceDate)
                    }
                    if let directionId = trip.directionId {
                        Text(L10n.format("route_direction", String(directionId)))
                            .font(.body)
                    }
                    NavigationLink(L10n.t("trip_open_route")) {
                        RouteDetailScreen(routeId: trip.routeId, titleHint: trip.routeShortName, serviceDate: trip.serviceDate)
                    }
                    let shape = trip.shape ?? []
                    if shape.count >= 2 {
                        RouteShapeMap(
                            shape: shape,
                            stops: (trip.stopTimes ?? []).map {
                                RouteStopCall(
                                    id: $0.id,
                                    externalId: $0.externalId,
                                    name: $0.name,
                                    lat: $0.lat,
                                    lon: $0.lon,
                                    stopSequence: $0.stopSequence
                                )
                            },
                            color: trip.color,
                            serviceDate: trip.serviceDate
                        )
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        if let distance = publishedShapeDistanceText(shape.last?.shapeDistTraveled) {
                            Text(L10n.format(trip.shapeTruncated == true ? "shape_distance_partial" : "shape_distance", distance))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if trip.shapeTruncated == true {
                            Text(L10n.t("shape_truncated"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            Button(L10n.t("shape_load_more")) {
                                Task { await loadMoreShape(current: trip) }
                            }
                            .disabled(loadingMoreShape)
                        }
                    } else {
                        Text(L10n.t("shape_missing"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if trip.stopTimesTruncated == true {
                        Text(L10n.t("stop_times_truncated"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Button(L10n.t("trip_stops_load_more")) {
                            Task { await loadMoreStops(current: trip) }
                        }
                        .disabled(loadingMoreStops)
                    }
                    ForEach(Array((trip.stopTimes ?? []).enumerated()), id: \.offset) { _, stop in
                        NavigationLink {
                            StopDetailScreen(stopId: stop.id, stopName: stop.name, serviceDate: trip.serviceDate)
                        } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("\(stop.stopSequence). \(stop.name)")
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
                                    if !stop.id.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                        Text(stop.id)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if !stop.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                        Text(L10n.format("label_external_id_value", stop.externalId))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let headsign = publishedStopHeadsignLabel(stop.stopHeadsign) {
                                        Text(headsign)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timepoint = publishedApproximateTimepointLabel(stop.timepoint) {
                                        Text(timepoint)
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
                                    if let freshness = stop.freshness?.trimmingCharacters(in: .whitespacesAndNewlines), !freshness.isEmpty {
                                        FreshnessBadge(freshness: ObservationFreshness(raw: freshness))
                                    }
                                    if let provenance = publishedProvenanceLabel(stop.provenance) {
                                        Text(provenance)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let timeZone = stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                                        Text(L10n.format("timezone_value", timeZone))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let source = stop.sourceTimestamp?.trimmingCharacters(in: .whitespacesAndNewlines), !source.isEmpty {
                                        Text(L10n.format("source_received", source, stop.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if let planned = stop.plannedDepartureAt ?? stop.plannedArrivalAt, !planned.isEmpty {
                                        Text(planned)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                    if stop.freshness == "CANCELLED" || trip.freshness == "CANCELLED" {
                                        Text(L10n.t("trip_stop_cancelled"))
                                            .font(.caption)
                                            .foregroundStyle(.red)
                                    } else if let estimated = stop.estimatedDepartureAt ?? stop.estimatedArrivalAt, !estimated.isEmpty {
                                        Text(L10n.format("estimated_named", estimated))
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                        if let delay = stop.delaySeconds {
                                            Text(L10n.format("trip_stop_delay", delay))
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                        }
                                    }
                                }
                                Spacer()
                                if let countdown = departureCountdownLabel(stop, tripFreshness: trip.freshness) {
                                    Text(countdown)
                                        .font(.caption.weight(.semibold))
                                }
                                Text(stop.departureTime ?? stop.arrivalTime ?? "—")
                                    .monospacedDigit()
                                if let arrival = publishedDistinctArrival(stop.arrivalTime, stop.departureTime) {
                                    Text(L10n.format("arrival_differs", arrival))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                    Text(tripUpdateNote(trip))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    if let provenance = publishedProvenanceLabel(trip.provenance) {
                        Text(provenance)
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                    if let source = trip.sourceTimestamp, !source.isEmpty {
                        Text(L10n.format("source_received", source, trip.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                }
                .padding()
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .voyneloScreenBackground() // pragma: allowlist secret
        }
    }

    private func tripUpdateNote(_ trip: TripDetailResponse) -> String {
        if trip.operatesOnServiceDate == false { // pragma: allowlist secret
            return L10n.t("trip_not_operating")
        }
        switch trip.freshness {
        case "LIVE_OPERATOR":
            return L10n.t("trip_updates_live")
        case "CANCELLED":
            return L10n.t("trip_updates_cancelled")
        case "STALE":
            return L10n.t("trip_updates_stale")
        default:
            return L10n.t("trip_updates_scheduled")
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
        .accessibilityLabel(L10n.format("labelled_value_a11y", title, value))
    }

    @MainActor
    private func showTripDate() async {
        let requested = tripDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if requested.isEmpty {
            dateError = nil
            await refresh()
            return
        }
        if !isAgencyServiceDate(requested) {
            dateError = L10n.t("plan_date_invalid")
            return
        }
        tripDate = requested
        dateError = nil
        await refresh()
    }

    @MainActor
    private func refresh() async {
        let requested = tripDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if !requested.isEmpty {
            if !isAgencyServiceDate(requested) {
                dateError = L10n.t("plan_date_invalid")
                return
            }
        }
        phase = .loading
        tripSource = .network
        tripFetchedAtEpochMs = 0
        do {
            let fetch = try await ScheduleService.shared.tripDetail(
                tripId: tripId,
                serviceDate: requested.isEmpty ? nil : requested
            )
            tripSource = fetch.source
            tripFetchedAtEpochMs = fetch.fetchedAtEpochMs
            phase = .content(fetch.data)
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
    private func loadMoreStops(current: TripDetailResponse) async {
        let shown = current.stopTimes ?? []
        guard current.stopTimesTruncated == true, !loadingMoreStops, shown.count < 10_000 else { return }
        loadingMoreStops = true
        defer { loadingMoreStops = false } // pragma: allowlist secret
        do {
            let requested = tripDate.trimmingCharacters(in: .whitespacesAndNewlines)
            let page = try await ScheduleService.shared.tripDetail(
                tripId: tripId,
                serviceDate: requested.isEmpty ? nil : requested,
                stopOffset: shown.count
            )
            noteTripPage(page)
            var seen = Set(shown.map(\.stopSequence))
            var merged = shown
            for stop in page.data.stopTimes ?? [] where seen.insert(stop.stopSequence).inserted {
                merged.append(stop)
            }
            let truncated = page.data.stopTimesTruncated == true && merged.count < 10_000
            phase = .content(current.replacingStopTimes(merged, truncated: truncated))
        } catch {
            // Keep the stops already shown. The truncated note stays so the next page can be retried.
        }
    }

    @MainActor
    private func loadMoreShape(current: TripDetailResponse) async {
        let shown = current.shape ?? []
        guard current.shapeTruncated == true, !loadingMoreShape, shown.count < 10_000 else { return }
        loadingMoreShape = true
        defer { loadingMoreShape = false } // pragma: allowlist secret
        do {
            let requested = tripDate.trimmingCharacters(in: .whitespacesAndNewlines)
            let page = try await ScheduleService.shared.tripDetail(
                tripId: tripId,
                serviceDate: requested.isEmpty ? nil : requested,
                shapeOffset: shown.count
            )
            noteTripPage(page)
            var seen = Set(shown.map(\.sequence))
            var merged = shown
            for point in page.data.shape ?? [] where seen.insert(point.sequence).inserted {
                merged.append(point)
            }
            let truncated = page.data.shapeTruncated == true && merged.count < 10_000
            phase = .content(current.replacingShape(merged, truncated: truncated))
        } catch {
            // Keep the shape points already shown.
        }
    }

    @MainActor
    private func noteTripPage(_ page: ScheduleFetchEnvelope<TripDetailResponse>) {
        guard page.source.isFromCache else { return }
        if page.source == .stale {
            tripSource = .stale
        } else if tripSource == .network {
            tripSource = .cache
        }
        if tripFetchedAtEpochMs <= 0 {
            tripFetchedAtEpochMs = page.fetchedAtEpochMs
        }
    }
}
