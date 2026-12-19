import SwiftUI

/// Operator disruptions from GTFS-RT service alerts.
/// Empty is not "all clear" when the capability/feed is unavailable — errors and notes stay visible.
struct ServiceAlertsScreen: View {
    @State private var phase: LoadPhase<ServiceAlertsResponse> = .loading

    var body: some View {
        VStack(spacing: 0) {
            DemoBannerView()
            feedCaption
            content
        }
        .navigationTitle("Service alerts")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel("Refresh service alerts")
            }
        }
        .task { await refresh() }
    }

    private var loadedAlertsResponse: ServiceAlertsResponse? {
        if case .content(let response) = phase { return response }
        return nil
    }

    private var feedTitle: String {
        guard let response = loadedAlertsResponse else { return "Disruptions" }
        if response.providerId.hasPrefix("xx-") {
            return "Synthetic disruptions feed"
        }
        if response.providerId == "disruptions" {
            return "Disruptions unavailable"
        }
        return "Loaded disruptions feed"
    }

    private var feedCaptionText: String {
        if let response = loadedAlertsResponse {
            return "\(response.providerId) / \(response.feedId)"
        }
        return "GET /v1/disruptions"
    }

    private var feedCaption: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(feedTitle)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(feedCaptionText)
                .font(.caption)
                .foregroundStyle(.secondary)
                .textSelection(.enabled)
            Text("GET /v1/disruptions. An unloaded feed is unavailable, not all-clear. Live NTA polling is off.")
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.vertical, 8)
        .accessibilityElement(children: .combine)
        .accessibilityLabel("Demo alerts feed \(ApiEnvironment.demoRealtimeProviderId)")
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: "Loading alerts…")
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
        case .content(let response):
            alertsList(response)
        }
    }

    private func alertsList(_ response: ServiceAlertsResponse) -> some View {
        let freshness = ObservationFreshness(raw: response.freshness)
        return List {
            Section {
                HStack {
                    Text("Feed freshness")
                    Spacer()
                    FreshnessBadge(freshness: freshness)
                }
                .accessibilityElement(children: .combine)
                if let source = response.sourceTimestamp {
                    labeledRow("Source timestamp", source)
                }
                if let received = response.receivedAt {
                    labeledRow("Received at", received)
                }
                StaleBannerView(freshness: freshness)
            }
            if let notes = response.notes, !notes.isEmpty {
                Section("Notes") {
                    ForEach(notes, id: \.self) { note in
                        Text(note)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            Section {
                if response.alerts.isEmpty {
                    Text(
                        freshness == .stale
                            ? "STALE feeds withhold alerts. This is not an all-clear signal."
                            : "No structured alerts in this response. Absence is not claimed as all-clear."
                    )
                    .font(.body)
                    .foregroundStyle(.secondary)
                } else {
                    ForEach(response.alerts) { alert in
                        AlertRow(alert: alert)
                    }
                }
            } header: {
                Text("Disruptions (\(response.alerts.count))")
            }
        }
        .listStyle(.insetGrouped)
    }

    private func labeledRow(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(value)
                .font(.footnote)
                .textSelection(.enabled)
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title) \(value)")
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let response = try await RealtimeService.shared.resolvedServiceAlerts()
            // Always show content shell so freshness/notes remain honest when the list is empty.
            phase = .content(response)
        } catch let error as ApiClientError where error.isOffline {
            phase = .offline(error.localizedDescription)
        } catch {
            let ns = error as NSError
            if ns.domain == NSURLErrorDomain {
                phase = .offline(error.localizedDescription)
            } else {
                phase = .error(error.localizedDescription)
            }
        }
    }
}

private struct AlertRow: View {
    let alert: ServiceAlert

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .firstTextBaseline) {
                Text(alert.headerText ?? alert.entityId)
                    .font(.headline)
                Spacer(minLength: 8)
                FreshnessBadge(freshness: ObservationFreshness(raw: alert.freshness))
            }
            if let description = alert.descriptionText, !description.isEmpty {
                Text(description)
                    .font(.body)
                    .foregroundStyle(.secondary)
            }
            HStack(spacing: 8) {
                if let cause = alert.cause, !cause.isEmpty {
                    metaChip(cause)
                }
                if let effect = alert.effect, !effect.isEmpty {
                    metaChip(effect)
                }
            }
            if let routes = alert.routeIds, !routes.isEmpty {
                Text("Routes: \(routes.joined(separator: ", "))")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
            if let stops = alert.stopIds, !stops.isEmpty {
                Text("Stops: \(stops.joined(separator: ", "))")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
            if let start = alert.activeStart {
                Text(activeWindow(start: start, end: alert.activeEnd))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(accessibilitySummary)
    }

    private func metaChip(_ text: String) -> some View {
        Text(text)
            .font(.caption2.weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(Color.secondary.opacity(0.14))
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))
    }

    private func activeWindow(start: String, end: String?) -> String {
        if let end, !end.isEmpty {
            return "Active \(start) → \(end)"
        }
        return "Active from \(start)"
    }

    private var accessibilitySummary: String {
        var parts = [alert.headerText ?? alert.entityId]
        if let description = alert.descriptionText { parts.append(description) }
        if let cause = alert.cause { parts.append(cause) }
        if let effect = alert.effect { parts.append(effect) }
        parts.append(ObservationFreshness(raw: alert.freshness).accessibilityLabel)
        return parts.joined(separator: ", ")
    }
}
