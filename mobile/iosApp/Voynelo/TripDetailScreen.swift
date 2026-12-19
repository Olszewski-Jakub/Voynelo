import SwiftUI

struct TripDetailScreen: View {
    let tripId: String

    @State private var phase: LoadPhase<TripDetailResponse> = .loading

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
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
                    Text(trip.headsign ?? trip.routeLongName ?? trip.externalId)
                        .font(.title2.weight(.semibold))
                    labeled(L10n.t("label_canonical_id"), trip.id)
                    labeled(L10n.t("label_route"), trip.routeShortName ?? trip.routeId)
                    labeled(L10n.t("label_service"), "\(trip.serviceId) · \(trip.timeZone)")
                    labeled(L10n.t("label_mode"), trip.mode ?? L10n.t("mode_unknown"))
                    if let serviceDate = trip.serviceDate, !serviceDate.isEmpty {
                        labeled(L10n.t("label_service_date"), serviceDate)
                    }
                    NavigationLink(L10n.t("trip_open_route")) {
                        RouteDetailScreen(routeId: trip.routeId, titleHint: trip.routeShortName)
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
                            }
                        )
                        .frame(height: 220)
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        if trip.shapeTruncated == true {
                            Text(L10n.t("shape_truncated"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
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
                    }
                    ForEach(Array((trip.stopTimes ?? []).enumerated()), id: \.offset) { _, stop in
                        NavigationLink {
                            StopDetailScreen(stopId: stop.id, stopName: stop.name)
                        } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("\(stop.stopSequence). \(stop.name)")
                                    if let planned = stop.plannedDepartureAt ?? stop.plannedArrivalAt, !planned.isEmpty {
                                        Text(planned)
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                                Spacer()
                                Text(stop.departureTime ?? stop.arrivalTime ?? "—")
                                    .monospacedDigit()
                            }
                        }
                    }
                    Text(L10n.format("schedule_only_live_updates", trip.freshness))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                .padding()
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .voyneloScreenBackground() // pragma: allowlist secret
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
    private func refresh() async {
        phase = .loading
        do {
            let detail = try await VoyneloApiClient.shared.tripDetail(tripId: tripId) // pragma: allowlist secret
            phase = .content(detail)
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            phase = .error(error.localizedDescription)
        }
    }
}
