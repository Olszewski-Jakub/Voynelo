import MapKit
import SwiftUI

struct RouteDetailScreen: View {
    let routeId: String
    var titleHint: String? = nil

    @State private var phase: LoadPhase<RouteDetailResponse> = .loading
    @State private var routeDate: String
    @State private var dateError: String?

    init(routeId: String, titleHint: String? = nil, serviceDate: String? = nil) {
        self.routeId = routeId
        self.titleHint = titleHint
        let requested = serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        _routeDate = State(initialValue: isAgencyServiceDate(requested) ? requested : "")
    }
    @State private var timetable: RouteDeparturesResponse?
    @State private var loadingMoreDirections = false // pragma: allowlist secret
    @State private var loadingShapeTripId: String?
    @State private var loadingStopsTripId: String?
    @State private var timetableFailed = false // pragma: allowlist secret
    @State private var routeSource: ScheduleProvenance = .network
    @State private var routeFetchedAtEpochMs: Int64 = 0
    @State private var timetableSource: ScheduleProvenance = .network
    @State private var timetableFetchedAtEpochMs: Int64 = 0

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            routeDateControls
            content
        }
        .navigationTitle(titleHint ?? L10n.t("label_route"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel(L10n.t("route_refresh"))
            }
        }
        .task { await refresh() }
    }

    private var routeDateControls: some View {
        VStack(alignment: .leading, spacing: 8) {
            TextField(L10n.t("route_date_label"), text: $routeDate)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .keyboardType(.numbersAndPunctuation)
            Text(dateError ?? L10n.t("route_date_help"))
                .font(.caption)
                .foregroundStyle(dateError == nil ? Color.secondary : Color.red)
            HStack {
                Button(L10n.t("route_show_date")) {
                    Task { await showRouteDate() }
                }
                Button(L10n.t("route_current_date")) {
                    routeDate = ""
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
            LoadingView(message: L10n.t("loading_route"))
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
        case .content(let route):
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack(alignment: .firstTextBaseline, spacing: 12) {
                        RouteBadge(label: route.shortName ?? "—", color: route.color, textColor: route.textColor)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(route.longName ?? route.externalId)
                                .font(.title3.weight(.semibold))
                            Text(routeModeCaption(route.mode, routeType: route.routeType))
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .accessibilityElement(children: .combine)
                    .accessibilityLabel(
                        L10n.format("route_detail_a11y", route.shortName ?? route.externalId, route.longName ?? "", routeModeCaption(route.mode, routeType: route.routeType))
                    )

                    if let description = route.description, !description.isEmpty {
                        Text(description)
                            .font(.body)
                    }

                    labeled(L10n.t("label_canonical_id"), route.id)
                    labeled(L10n.t("label_external_id"), route.externalId)
                    labeled(L10n.t("label_provider"), route.providerId)
                    labeled(L10n.t("label_feed"), route.feedId)
                    if let agencyName = publishedAgencyName(route.agencyName) {
                        labeled(L10n.t("label_agency"), agencyName)
                    } else if let agency = route.agencyId {
                        labeled(L10n.t("label_agency"), agency)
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
                    labeled(L10n.t("label_snapshot"), route.snapshotId)
                    if let serviceDate = route.serviceDate, !serviceDate.isEmpty {
                        labeled(L10n.t("label_service_date"), serviceDate)
                    }
                    if let timeZone = route.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines), !timeZone.isEmpty {
                        labeled(L10n.t("label_timezone"), timeZone)
                    }

                    if routeSource.isFromCache {
                        ScheduleProvenanceBannerView(source: routeSource, surface: .route)
                        Text(cachedRouteTimestampLabel(fetchedAtEpochMs: routeFetchedAtEpochMs, timeZone: route.timeZone))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }

                    routeTimetable(route)
                    routePatterns(route)

                    Text(L10n.t("route_schedule_only"))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                .padding()
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .voyneloScreenBackground() // pragma: allowlist secret
        }
    }


    @ViewBuilder
    private func routeTimetable(_ route: RouteDetailResponse) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L10n.t("route_timetable"))
                .font(.headline)
            if timetableSource.isFromCache {
                ScheduleProvenanceBannerView(source: timetableSource, surface: .departures)
                Text(cachedDeparturesTimestampLabel(fetchedAtEpochMs: timetableFetchedAtEpochMs, timeZone: timetable?.timeZone))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let timetable {
                let freshness = ObservationFreshness(raw: timetable.freshness)
                HStack(spacing: 8) {
                    FreshnessBadge(freshness: freshness)
                    Text(L10n.format("departures_board_line", freshness.accessibilityLabel, timetable.serviceDate, timetable.timeZone))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                StaleBannerView(freshness: freshness)
                if let source = timetable.sourceTimestamp, !source.isEmpty {
                    Text(L10n.format("source_received", source, timetable.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                if let externalId = timetable.externalId?.trimmingCharacters(in: .whitespacesAndNewlines), !externalId.isEmpty {
                    Text(L10n.format("label_external_id_value", externalId))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                if let snapshotId = timetable.snapshotId?.trimmingCharacters(in: .whitespacesAndNewlines), !snapshotId.isEmpty {
                    Text(L10n.format("label_snapshot_value", snapshotId))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                if let providerId = timetable.providerId?.trimmingCharacters(in: .whitespacesAndNewlines), !providerId.isEmpty {
                    Text(L10n.format("label_provider_value", providerId))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                if let feedId = timetable.feedId?.trimmingCharacters(in: .whitespacesAndNewlines), !feedId.isEmpty {
                    Text(L10n.format("label_feed_value", feedId))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
            }
            if timetableFailed || timetable == nil {
                Text(L10n.t("route_timetable_unavailable"))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            } else if let timetable {
                let remainingOnly = routeDate.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                let rows = remainingOnly ? remainingRouteDepartures(timetable) : timetable.departures
                if remainingOnly {
                    Text(L10n.t("route_timetable_remaining"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                if rows.isEmpty {
                    Text(L10n.t(remainingOnly ? "route_timetable_none_remaining" : "route_timetable_empty"))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                } else {
                ForEach(rows) { row in
                    let freshness = ObservationFreshness(raw: row.freshness)
                    NavigationLink {
                        TripDetailScreen(tripId: row.tripId, serviceDate: row.serviceDate ?? route.serviceDate)
                    } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            RouteBadge(label: row.routeShortName ?? row.routeId, color: row.color, textColor: row.textColor)
                            Text(
                                L10n.format(
                                    "route_timetable_row",
                                    departureBoardTimeLabel(row),
                                    (row.headsign?.trimmingCharacters(in: .whitespacesAndNewlines)).flatMap { $0.isEmpty ? nil : $0 } ?? (row.stopHeadsign?.trimmingCharacters(in: .whitespacesAndNewlines)).flatMap { $0.isEmpty ? nil : $0 } ?? row.routeShortName ?? row.tripId,
                                    row.stopName ?? row.stopId ?? ""
                                )
                            )
                            .font(.body)
                            if let countdown = departureCountdownLabel(row) {
                                Text(countdown)
                                    .font(.caption.weight(.semibold))
                            }
                            if let arrival = publishedDistinctArrival(row.arrivalTime, row.departureTime) {
                                Text(L10n.format("arrival_differs", arrival))
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            if let longName = publishedRouteLongName(row.routeLongName) {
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
                            if let stopId = row.stopId?.trimmingCharacters(in: .whitespacesAndNewlines), !stopId.isEmpty {
                                Text(stopId)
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
                            if let label = publishedBikesLabel(row.bikesAllowed) {
                                Text(label)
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
                            FreshnessBadge(freshness: freshness)
                            if let caption = departureInstantCaption(plannedDepartureAt: row.plannedDepartureAt, estimatedDepartureAt: row.estimatedDepartureAt) {
                                Text(caption)
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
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
                            if let translated = publishedTranslatedStopNameLabel(row.stopName, row.translatedStopName) {
                                Text(translated)
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                            if let code = publishedStopCodeLabel(row.stopCode) {
                                Text(code)
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                            if let platform = publishedPlatformLabel(row.platformCode) {
                                Text(platform)
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                        }
                    }
                    .accessibilityLabel(
                        [
                            L10n.format(
                                "route_timetable_row",
                                departureBoardTimeLabel(row),
                                row.headsign ?? row.routeShortName ?? row.tripId,
                                row.stopName ?? row.stopId ?? ""
                            ),
                            freshness.displayLabel,
                            departureCountdownLabel(row),
                            departureInstantCaption(plannedDepartureAt: row.plannedDepartureAt, estimatedDepartureAt: row.estimatedDepartureAt),
                            publishedDistinctArrival(row.arrivalTime, row.departureTime).map { L10n.format("arrival_differs", $0) },
                            publishedRouteLongName(row.routeLongName),
                            publishedAgencyName(row.agencyName),
                            publishedAgencyUrl(row.agencyUrl).map { L10n.format("agency_url_value", $0) },
                            publishedAgencyLang(row.agencyLang).map { L10n.format("agency_lang_value", $0) },
                            publishedTripShortName(row.tripShortName),
                            row.tripId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : L10n.format("trip_named", row.tripId),
                            row.stopId?.trimmingCharacters(in: .whitespacesAndNewlines).flatMap { $0.isEmpty ? nil : $0 },
                            publishedBlockIdLabel(row.blockId),
                            publishedApproximateTimepointLabel(row.timepoint),
                            publishedWheelchairLabel(row.wheelchairAccessible),
                            publishedBikesLabel(row.bikesAllowed),
                            publishedServiceExceptionLabel(row.serviceException),
                            publishedServiceDaysLabel(row.serviceDays),
                            publishedServiceDatesLabel(row.serviceStartDate, row.serviceEndDate),
                            publishedServiceDateList(row.addedServiceDates).map { L10n.format("service_added_dates", $0) },
                            publishedServiceDateList(row.removedServiceDates).map { L10n.format("service_removed_dates", $0) },
                            row.serviceExceptionsTruncated == true ? L10n.t("service_exceptions_truncated") : nil, // pragma: allowlist secret
                            publishedPickupLabel(row.pickupType),
                            row.directionId.map { L10n.format("route_direction", String($0)) },
                            publishedStopHeadsignLabel(row.stopHeadsign),
                            publishedDropOffLabel(row.dropOffType),
                            publishedProvenanceLabel(row.provenance),
                            row.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines).flatMap { $0.isEmpty ? nil : L10n.format("timezone_value", $0) },
                            row.sourceTimestamp?.trimmingCharacters(in: .whitespacesAndNewlines).flatMap { $0.isEmpty ? nil : L10n.format("source_received", $0, row.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")) },
                            publishedTranslatedStopNameLabel(row.stopName, row.translatedStopName),
                            publishedStopCodeLabel(row.stopCode),
                            publishedPlatformLabel(row.platformCode),
                        ]
                        .compactMap { $0 }
                        .joined(separator: ". ")
                    )
                }
                }
            }
        }
    }

    @ViewBuilder
    private func routePatterns(_ route: RouteDetailResponse) -> some View {
        let directions = route.directions ?? []
        if directions.isEmpty {
            Text(L10n.t("route_no_sequence"))
                .font(.footnote)
                .foregroundStyle(.secondary)
        } else {
            if route.directionsTruncated == true {
                Text(L10n.t("route_bounded_patterns"))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                Button(L10n.t("route_directions_load_more")) {
                    Task { await loadMoreDirections(current: route) }
                }
                .disabled(loadingMoreDirections)
            }
            ForEach(directions) { direction in
                VStack(alignment: .leading, spacing: 8) {
                    Text(direction.headsign ?? L10n.format("route_direction", direction.directionId.map(String.init) ?? "—"))
                        .font(.headline)
                    Text(L10n.format("route_sequence_trip", direction.tripId))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                    if let shapeId = direction.shapeId?.trimmingCharacters(in: .whitespacesAndNewlines), !shapeId.isEmpty {
                        Text(L10n.format("label_shape_id_value", shapeId))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let tripName = publishedTripShortName(direction.tripShortName) {
                        Text(tripName)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let block = publishedBlockIdLabel(direction.blockId) {
                        Text(block)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedWheelchairLabel(direction.wheelchairAccessible) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedBikesLabel(direction.bikesAllowed) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceExceptionLabel(direction.serviceException) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceDaysLabel(direction.serviceDays) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let label = publishedServiceDatesLabel(direction.serviceStartDate, direction.serviceEndDate) {
                        Text(label)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dates = publishedServiceDateList(direction.addedServiceDates) {
                        Text(L10n.format("service_added_dates", dates))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let dates = publishedServiceDateList(direction.removedServiceDates) {
                        Text(L10n.format("service_removed_dates", dates))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if direction.serviceExceptionsTruncated == true { // pragma: allowlist secret
                        Text(L10n.t("service_exceptions_truncated"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if direction.operatesOnServiceDate == false { // pragma: allowlist secret
                        Text(L10n.t("route_pattern_not_operating"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let freshness = direction.freshness?.trimmingCharacters(in: .whitespacesAndNewlines), !freshness.isEmpty {
                        FreshnessBadge(freshness: ObservationFreshness(raw: freshness))
                    }
                    if let provenance = publishedProvenanceLabel(direction.provenance) {
                        Text(provenance)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if let source = direction.sourceTimestamp, !source.isEmpty {
                        Text(L10n.format("source_received", source, direction.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                    if let canonicalTripId = direction.canonicalTripId {
                        NavigationLink(L10n.t("open_trip_timetable")) {
                            TripDetailScreen(tripId: canonicalTripId, serviceDate: route.serviceDate)
                        }
                    } else {
                        NavigationLink(L10n.t("open_trip_timetable")) {
                            TripDetailScreen(
                                tripId: "\(route.providerId)/\(route.feedId)/\(direction.tripId)",
                                serviceDate: route.serviceDate
                            )
                        }
                    }
                    let shape = direction.shape ?? []
                    if shape.count >= 2 {
                        RouteShapeMap(shape: shape, stops: direction.stops ?? [], color: route.color, serviceDate: route.serviceDate)
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        if let distance = publishedShapeDistanceText(shape.last?.shapeDistTraveled) {
                            Text(L10n.format(direction.shapeTruncated == true ? "shape_distance_partial" : "shape_distance", distance))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if direction.shapeTruncated == true {
                            Text(L10n.t("shape_truncated"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            Button(L10n.t("shape_load_more")) {
                                Task { await loadMoreShape(current: route, direction: direction) }
                            }
                            .disabled(loadingShapeTripId != nil)
                        }
                    } else {
                        Text(L10n.t("shape_missing"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    ForEach(Array((direction.stops ?? []).enumerated()), id: \.offset) { _, stop in
                        let stopLine = [ "\(stop.stopSequence). \(stop.name)", publishedTranslatedStopNameLabel(stop.name, stop.translatedStopName), publishedStopCodeLabel(stop.stopCode), stop.departureTime ?? stop.arrivalTime, publishedDistinctArrival(stop.arrivalTime, stop.departureTime).map { L10n.format("arrival_differs", $0) }, publishedPlatformLabel(stop.platformCode), stop.id.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : stop.id, stop.externalId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : L10n.format("label_external_id_value", stop.externalId), publishedStopHeadsignLabel(stop.stopHeadsign), publishedPickupLabel(stop.pickupType), publishedDropOffLabel(stop.dropOffType), publishedApproximateTimepointLabel(stop.timepoint) ]
                            .compactMap { $0?.trimmingCharacters(in: .whitespacesAndNewlines) }
                            .filter { !$0.isEmpty }
                            .joined(separator: " · ")
                        NavigationLink {
                            StopDetailScreen(stopId: stop.id, stopName: stop.name, serviceDate: route.serviceDate)
                        } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(stopLine)
                                    .font(.body)
                                if let planned = stop.plannedDepartureAt ?? stop.plannedArrivalAt, !planned.isEmpty {
                                    Text(planned)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                if let countdown = departureCountdownLabel(stop) {
                                    Text(countdown)
                                        .font(.caption.weight(.semibold))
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
                                if let freshness = stop.freshness?.trimmingCharacters(in: .whitespacesAndNewlines), !freshness.isEmpty {
                                    FreshnessBadge(freshness: ObservationFreshness(raw: freshness))
                                }
                                if let provenance = publishedProvenanceLabel(stop.provenance) {
                                    Text(provenance)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                if stop.freshness == "CANCELLED" || direction.freshness == "CANCELLED" {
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
                        }
                        .accessibilityLabel(
                            [
                                L10n.format("search_stop_a11y", stop.name),
                                stopLine,
                                (stop.plannedDepartureAt ?? stop.plannedArrivalAt).flatMap { $0.isEmpty ? nil : $0 },
                                departureCountdownLabel(stop),
                                stop.timeZone?.trimmingCharacters(in: .whitespacesAndNewlines).flatMap { $0.isEmpty ? nil : L10n.format("timezone_value", $0) },
                                stop.sourceTimestamp?.trimmingCharacters(in: .whitespacesAndNewlines).flatMap { $0.isEmpty ? nil : L10n.format("source_received", $0, stop.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")) },
                                stop.freshness.flatMap { $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : ObservationFreshness(raw: $0).displayLabel },
                                publishedProvenanceLabel(stop.provenance),
                                (stop.freshness == "CANCELLED" || direction.freshness == "CANCELLED")
                                    ? L10n.t("trip_stop_cancelled")
                                    : (stop.estimatedDepartureAt ?? stop.estimatedArrivalAt).flatMap { $0.isEmpty ? nil : L10n.format("estimated_named", $0) },
                                (stop.freshness == "CANCELLED" || direction.freshness == "CANCELLED")
                                    ? nil
                                    : stop.delaySeconds.map { L10n.format("trip_stop_delay", $0) },
                            ]
                            .compactMap { $0 }
                            .joined(separator: ". ")
                        )
                    }
                    if direction.stopsTruncated == true {
                        Text(L10n.t("route_stops_truncated"))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Button(L10n.t("trip_stops_load_more")) {
                            Task { await loadMoreStops(current: route, direction: direction) }
                        }
                        .disabled(loadingStopsTripId != nil)
                    }
                }
            }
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

    private func routeModeCaption(_ mode: String?, routeType: Int) -> String {
        if let label = publishedModeLabel(mode) {
            return L10n.format("route_mode_with_type", label, routeType)
        }
        return L10n.format("route_mode_unknown_type", routeType)
    }

    @MainActor
    private func showRouteDate() async {
        let requested = routeDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if requested.isEmpty {
            dateError = nil
            await refresh()
            return
        }
        if !isAgencyServiceDate(requested) {
            dateError = L10n.t("plan_date_invalid")
            return
        }
        routeDate = requested
        dateError = nil
        await refresh()
    }

    @MainActor
    private func refresh() async {
        let requested = routeDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if !requested.isEmpty {
            if !isAgencyServiceDate(requested) {
                dateError = L10n.t("plan_date_invalid")
                return
            }
        }
        phase = .loading
        timetable = nil
        timetableFailed = false // pragma: allowlist secret
        routeSource = .network
        routeFetchedAtEpochMs = 0
        timetableSource = .network
        timetableFetchedAtEpochMs = 0
        do {
            let fetch = try await ScheduleService.shared.routeDetail(
                routeId: routeId,
                serviceDate: requested.isEmpty ? nil : requested
            )
            routeSource = fetch.source
            routeFetchedAtEpochMs = fetch.fetchedAtEpochMs
            do {
                let board = try await ScheduleService.shared.routeDepartures(
                    routeId: routeId,
                    serviceDate: requested.isEmpty ? fetch.data.serviceDate : requested
                )
                timetable = board.data
                timetableSource = board.source
                timetableFetchedAtEpochMs = board.fetchedAtEpochMs
            } catch {
                timetableFailed = true
            }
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
    private func loadMoreDirections(current: RouteDetailResponse) async {
        let shown = current.directions ?? []
        guard current.directionsTruncated == true, !loadingMoreDirections, shown.count < 10_000 else { return }
        loadingMoreDirections = true
        defer { loadingMoreDirections = false } // pragma: allowlist secret
        do {
            let requested = routeDate.trimmingCharacters(in: .whitespacesAndNewlines)
            let page = try await ScheduleService.shared.routeDetail(
                routeId: routeId,
                serviceDate: requested.isEmpty ? nil : requested,
                directionOffset: shown.count
            )
            noteRoutePage(page)
            var seen = Set(shown.map(\.tripId))
            var merged = shown
            for direction in page.data.directions ?? [] where seen.insert(direction.tripId).inserted {
                merged.append(direction)
            }
            let truncated = page.data.directionsTruncated == true && merged.count < 10_000
            phase = .content(current.replacingDirections(merged, truncated: truncated))
        } catch {
            // Keep the patterns already shown. The truncated note stays so the next page can be retried.
        }
    }

    @MainActor
    private func loadMoreShape(current: RouteDetailResponse, direction: RouteDirection) async {
        let shownDirections = current.directions ?? []
        guard let index = shownDirections.firstIndex(where: { $0.tripId == direction.tripId }) else { return }
        let shown = direction.shape ?? []
        guard direction.shapeTruncated == true, loadingShapeTripId == nil, shown.count < 10_000 else { return }
        loadingShapeTripId = direction.tripId
        defer { loadingShapeTripId = nil }
        do {
            let requested = routeDate.trimmingCharacters(in: .whitespacesAndNewlines)
            let page = try await ScheduleService.shared.routeDetail(
                routeId: routeId,
                serviceDate: requested.isEmpty ? nil : requested,
                directionOffset: index,
                shapeOffset: shown.count
            )
            noteRoutePage(page)
            guard let incoming = (page.data.directions ?? []).first(where: { $0.tripId == direction.tripId }) else { return }
            var seen = Set(shown.map(\.sequence))
            var merged = shown
            for point in incoming.shape ?? [] where seen.insert(point.sequence).inserted {
                merged.append(point)
            }
            let truncated = incoming.shapeTruncated == true && merged.count < 10_000
            let updated = shownDirections.map { item in
                item.tripId == direction.tripId ? item.replacingShape(merged, truncated: truncated) : item
            }
            phase = .content(current.replacingDirections(updated, truncated: current.directionsTruncated == true))
        } catch {
            // Keep the shape points already shown.
        }
    }


    @MainActor
    private func noteRoutePage(_ page: ScheduleFetchEnvelope<RouteDetailResponse>) {
        guard page.source.isFromCache else { return }
        if page.source == .stale {
            routeSource = .stale
        } else if routeSource == .network {
            routeSource = .cache
        }
        if routeFetchedAtEpochMs <= 0 {
            routeFetchedAtEpochMs = page.fetchedAtEpochMs
        }
    }

    @MainActor
    private func loadMoreStops(current: RouteDetailResponse, direction: RouteDirection) async {
        let shownDirections = current.directions ?? []
        guard let index = shownDirections.firstIndex(where: { $0.tripId == direction.tripId }) else { return }
        let shown = direction.stops ?? []
        guard direction.stopsTruncated == true, loadingStopsTripId == nil, shown.count < 10_000 else { return }
        loadingStopsTripId = direction.tripId
        defer { loadingStopsTripId = nil }
        do {
            let requested = routeDate.trimmingCharacters(in: .whitespacesAndNewlines)
            let page = try await ScheduleService.shared.routeDetail(
                routeId: routeId,
                serviceDate: requested.isEmpty ? nil : requested,
                directionOffset: index,
                stopOffset: shown.count
            )
            noteRoutePage(page)
            guard let incoming = (page.data.directions ?? []).first(where: { $0.tripId == direction.tripId }) else { return }
            var seen = Set(shown.map(\.stopSequence))
            var merged = shown
            for stop in incoming.stops ?? [] where seen.insert(stop.stopSequence).inserted {
                merged.append(stop)
            }
            let truncated = incoming.stopsTruncated == true && merged.count < 10_000
            let updated = shownDirections.map { item in
                item.tripId == direction.tripId ? item.replacingStops(merged, truncated: truncated) : item
            }
            phase = .content(current.replacingDirections(updated, truncated: current.directionsTruncated == true))
        } catch {
            // Keep the stops already shown.
        }
    }

}

