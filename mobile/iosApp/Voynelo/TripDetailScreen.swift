import SwiftUI

struct TripDetailScreen: View {
    let tripId: String

    @State private var phase: LoadPhase<TripDetailResponse> = .loading

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            content
        }
        .navigationTitle("Trip")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel("Refresh trip detail")
            }
        }
        .task { await refresh() }
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: "Loading trip…")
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
                    labeled("Canonical id", trip.id)
                    labeled("Route", trip.routeShortName ?? trip.routeId)
                    labeled("Service", "\(trip.serviceId) · \(trip.timeZone)")
                    labeled("Mode", trip.mode ?? "Mode unknown")
                    if let serviceDate = trip.serviceDate, !serviceDate.isEmpty {
                        labeled("Service date", serviceDate)
                    }
                    NavigationLink("Open route") {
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
                            Text("Shape points were truncated at the API bound.")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    } else {
                        Text("No published GTFS shape for this trip. Geometry is not inferred from stop coordinates.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    if trip.stopTimesTruncated == true {
                        Text("Stop times were truncated at the API bound.")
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
                    Text("Schedule snapshot only — \(trip.freshness). Live trip updates are not merged on this screen.")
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
        .accessibilityLabel("\(title): \(value)")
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
