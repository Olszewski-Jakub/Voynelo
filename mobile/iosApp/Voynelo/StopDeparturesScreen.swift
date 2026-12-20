import SwiftUI

struct StopDeparturesScreen: View {
    let stopId: String
    let stopName: String

    @State private var phase: LoadPhase<DeparturesScheduleBoard> = .loading
    @State private var favourites = DeviceFavouritesStore.shared
    @State private var boardDate: String
    @State private var dateError: String?

    init(stopId: String, stopName: String, serviceDate: String? = nil) {
        self.stopId = stopId
        self.stopName = stopName
        let requested = serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        _boardDate = State(initialValue: isAgencyServiceDate(requested) ? requested : "")
    }
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    /// Departures board plus SharedSdk schedule provenance (NETWORK / CACHE / STALE).
    struct DeparturesScheduleBoard: Sendable {
        let board: StopDeparturesResponse
        let source: ScheduleProvenance
        let fetchedAtEpochMs: Int64
    }

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            departureDateControls
            content
        }
        .navigationTitle(stopName)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    favourites.toggle(id: stopId, name: stopName)
                } label: {
                    Image(systemName: favourites.contains(stopId) ? "star.fill" : "star")
                }
                .accessibilityLabel(
                    favourites.contains(stopId)
                        ? L10n.format("remove_named_favourite", stopName)
                        : L10n.format("add_named_favourite", stopName)
                )
            }
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel(L10n.t("departures_refresh"))
            }
        }
        .task { await refresh() }
    }

    private var departureDateControls: some View {
        VStack(alignment: .leading, spacing: 8) {
            TextField(L10n.t("departures_date_label"), text: $boardDate)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .keyboardType(.numbersAndPunctuation)
            Text(dateError ?? L10n.t("departures_date_help"))
                .font(.caption)
                .foregroundStyle(dateError == nil ? Color.secondary : Color.red)
            HStack {
                Button(L10n.t("departures_show_date")) {
                    Task { await showBoardDate() }
                }
                Button(L10n.t("departures_current_board")) {
                    boardDate = ""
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
            LoadingView(message: L10n.t("loading_departures"))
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
        case .content(let payload):
            let board = remainingDeparturesBoard(payload.board)
            let boardFreshness = ObservationFreshness(raw: board.freshness)
            VStack(spacing: 0) {
                ScheduleProvenanceBannerView(source: payload.source, surface: .departures)
                if payload.source.isFromCache {
                    Text(cachedDeparturesTimestampLabel(
                        fetchedAtEpochMs: payload.fetchedAtEpochMs,
                        timeZone: board.timeZone
                    ))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .padding(.horizontal)
                    .accessibilityLabel(
                        cachedDeparturesTimestampLabel(
                            fetchedAtEpochMs: payload.fetchedAtEpochMs,
                            timeZone: board.timeZone
                        )
                    )
                }
                boardHeader(board, freshness: boardFreshness)
                StaleBannerView(freshness: boardFreshness)
                if board.departures.isEmpty {
                    EmptyStateView(
                        title: L10n.t("no_departures"),
                        detail: L10n.format("departures_empty_body", board.serviceDate)
                    )
                } else {
                    List(board.departures) { row in
                        VStack(alignment: .leading, spacing: 6) {
                            NavigationLink {
                                TripDetailScreen(tripId: row.tripId, serviceDate: row.serviceDate ?? board.serviceDate)
                            } label: {
                                departureRow(row)
                            }
                            if !row.routeId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                NavigationLink {
                                    RouteDetailScreen(
                                        routeId: row.routeId,
                                        titleHint: row.routeShortName,
                                        serviceDate: row.serviceDate ?? board.serviceDate
                                    )
                                } label: {
                                    Text(L10n.format("trip_open_route_named", row.routeShortName ?? row.routeId))
                                }
                            }
                        }
                    }
                    .listStyle(.plain)
                }
            }
        }
    }

    private func boardHeader(_ board: StopDeparturesResponse, freshness: ObservationFreshness) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(board.stopName)
                    .font(.headline)
                Spacer()
                FreshnessBadge(freshness: freshness)
            }
            if let timeZone = board.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                Text(L10n.format("service_date_named", "\(board.serviceDate) · \(timeZone)"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            } else {
                Text(board.serviceDate)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            Text(board.stopId)
                .font(.caption2)
                .foregroundStyle(.secondary)
                .lineLimit(1)
            if let externalId = board.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                Text(L10n.format("label_external_id_value", externalId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let snapshotId = board.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                Text(L10n.format("label_snapshot_value", snapshotId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let providerId = board.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
                Text(L10n.format("label_provider_value", providerId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let feedId = board.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
                Text(L10n.format("label_feed_value", feedId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let translated = publishedTranslatedStopNameLabel(board.stopName, board.translatedStopName) {
                Text(translated)
                    .font(.caption)
            }
            if let platform = publishedPlatformLabel(board.platformCode) {
                Text(platform)
                    .font(.caption)
            }
            if let code = publishedStopCodeLabel(board.stopCode) {
                Text(code)
                    .font(.caption)
            }
            if let source = board.sourceTimestamp, !source.isEmpty {
                Text(L10n.format("source_received", source, board.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
        .padding()
        .accessibilityElement(children: .combine)
        .accessibilityLabel(boardHeaderAccessibilityLabel(board, freshness: freshness))
    }

    private func boardHeaderAccessibilityLabel(_ board: StopDeparturesResponse, freshness: ObservationFreshness) -> String {
        var parts: [String] = [
            L10n.format("departures_header_a11y", board.stopName, freshness.accessibilityLabel, board.serviceDate),
        ]
        if let timeZone = board.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
            parts.append(L10n.format("timezone_value", timeZone))
        }
        parts.append(board.stopId)
        if let externalId = board.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
            parts.append(L10n.format("label_external_id_value", externalId))
        }
        if let snapshotId = board.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
            parts.append(L10n.format("label_snapshot_value", snapshotId))
        }
        if let providerId = board.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
            parts.append(L10n.format("label_provider_value", providerId))
        }
        if let feedId = board.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
            parts.append(L10n.format("label_feed_value", feedId))
        }
        if let translated = publishedTranslatedStopNameLabel(board.stopName, board.translatedStopName) {
            parts.append(translated)
        }
        if let platform = publishedPlatformLabel(board.platformCode) { parts.append(platform) }
        if let code = publishedStopCodeLabel(board.stopCode) { parts.append(code) }
        if let source = board.sourceTimestamp, !source.isEmpty {
            let received = board.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")
            parts.append(L10n.format("source_received", source, received))
        }
        return parts.joined(separator: ", ")
    }

    private func departureRow(_ row: ScheduledDeparture) -> some View {
        let freshness = ObservationFreshness(raw: row.freshness)
        let accessibilitySize = dynamicTypeSize.isAccessibilitySize
        let lineLayout = accessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 4))
            : AnyLayout(HStackLayout(alignment: .firstTextBaseline))
        return VStack(alignment: .leading, spacing: 6) {
            lineLayout {
                RouteBadge(label: row.routeShortName ?? "—", color: row.color, textColor: row.textColor)
                    .accessibilityLabel(L10n.format("route_named", row.routeShortName ?? L10n.t("unknown")))
                if let mode = publishedModeLabel(row.mode) {
                    Text(mode)
                        .font(.subheadline.weight(.semibold))
                        .accessibilityLabel(L10n.format("mode_named", mode))
                }
                Text((row.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)).flatMap { $0.isEmpty ? nil : $0 } ?? (row.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)).flatMap { $0.isEmpty ? nil : $0 } ?? row.routeLongName ?? "")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(accessibilitySize ? nil : 2)
                if let arrival = publishedDistinctArrival(row.arrivalTime, row.departureTime) {
                    Text(L10n.format("arrival_differs", arrival))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let longName = publishedRouteLongName(row.routeLongName), longName != (row.headsign ?? "") {
                    Text(longName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let agencyName = publishedAgencyName(row.agencyName) {
                    Text(agencyName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let agencyUrl = publishedAgencyUrl(row.agencyUrl) {
                    Text(L10n.format("agency_url_value", agencyUrl))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let agencyLang = publishedAgencyLang(row.agencyLang) {
                    Text(L10n.format("agency_lang_value", agencyLang))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let tripName = publishedTripShortName(row.tripShortName) {
                    Text(tripName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if !row.tripId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Text(L10n.format("trip_named", row.tripId))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if !row.routeId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Text(row.routeId)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let block = publishedBlockIdLabel(row.blockId) {
                    Text(block)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let timepoint = publishedApproximateTimepointLabel(row.timepoint) {
                    Text(timepoint)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let label = publishedWheelchairLabel(row.wheelchairAccessible) {
                    Text(label)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let label = publishedBikesLabel(row.bikesAllowed) {
                    Text(label)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let label = publishedServiceExceptionLabel(row.serviceException) {
                    Text(label)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let label = publishedServiceDaysLabel(row.serviceDays) {
                    Text(label)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let label = publishedServiceDatesLabel(row.serviceStartDate, row.serviceEndDate) {
                    Text(label)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let dates = publishedServiceDateList(row.addedServiceDates) {
                    Text(L10n.format("service_added_dates", dates))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let dates = publishedServiceDateList(row.removedServiceDates) {
                    Text(L10n.format("service_removed_dates", dates))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if row.serviceExceptionsTruncated == true { // pragma: allowlist secret
                    Text(L10n.t("service_exceptions_truncated"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let pickup = publishedPickupLabel(row.pickupType) {
                    Text(pickup)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let directionId = row.directionId {
                    Text(L10n.format("route_direction", String(directionId)))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let stopHeadsign = publishedStopHeadsignLabel(row.stopHeadsign) {
                    Text(stopHeadsign)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if let dropOff = publishedDropOffLabel(row.dropOffType) {
                    Text(dropOff)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if !accessibilitySize {
                    Spacer()
                }
                if let countdown = departureCountdownLabel(row) {
                    Text(countdown)
                        .font(.subheadline.weight(.semibold))
                }
                Text(departureBoardTimeLabel(row))
                    .font(.title3.monospacedDigit().weight(.semibold))
                    .accessibilityLabel(
                        freshness == .cancelled
                            ? departureBoardTimeLabel(row)
                            : L10n.format("departs_label", departureBoardTimeLabel(row))
                    )
            }
            lineLayout {
                FreshnessBadge(freshness: freshness)
                if freshness == .scheduled {
                    Text(L10n.t("schedule_only_not_live_eta"))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
            }
            if let caption = departureInstantCaption(
                plannedDepartureAt: row.plannedDepartureAt,
                estimatedDepartureAt: row.estimatedDepartureAt
            ) {
                Text(caption)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .accessibilityLabel(caption)
            }
            if let provenance = publishedProvenanceLabel(row.provenance) {
                Text(provenance)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            if let timeZone = row.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                Text(L10n.format("timezone_value", timeZone))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            if let source = row.sourceTimestamp?.trimmingCharacters(in: .whitespacesAndNewlines), !source.isEmpty {
                Text(L10n.format("source_received", source, row.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }

    @MainActor
    private func showBoardDate() async {
        let requested = boardDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if requested.isEmpty {
            dateError = nil
            await refresh()
            return
        }
        if !isAgencyServiceDate(requested) {
            dateError = L10n.t("plan_date_invalid")
            return
        }
        boardDate = requested
        dateError = nil
        await refresh()
    }

    @MainActor
    private func refresh() async {
        let requested = boardDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if !requested.isEmpty {
            if !isAgencyServiceDate(requested) {
                dateError = L10n.t("plan_date_invalid")
                return
            }
        }
        phase = .loading
        do {
            let requested = boardDate.trimmingCharacters(in: .whitespacesAndNewlines)
            let fetch = try await ScheduleService.shared.stopDepartures(
                stopId: stopId,
                serviceDate: requested.isEmpty ? nil : requested
            )
            phase = .content(
                DeparturesScheduleBoard(
                    board: fetch.data,
                    source: fetch.source,
                    fetchedAtEpochMs: fetch.fetchedAtEpochMs
                )
            )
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
}
