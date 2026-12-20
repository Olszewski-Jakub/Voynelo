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
        .navigationTitle(L10n.t("live_alerts"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { await refresh() }
                } label: {
                    Image(systemName: "arrow.clockwise")
                }
                .accessibilityLabel(L10n.t("alerts_refresh_ios"))
            }
        }
        .task { await refresh() }
    }

    private var loadedAlertsResponse: ServiceAlertsResponse? {
        if case .content(let response) = phase { return response }
        return nil
    }

    private var feedTitle: String {
        guard let response = loadedAlertsResponse else { return L10n.t("alerts_feed_title") }
        if response.providerId.hasPrefix("xx-") {
            return L10n.t("alerts_synthetic_feed")
        }
        if response.providerId == "disruptions" {
            return L10n.t("alerts_unavailable")
        }
        return L10n.t("alerts_loaded_feed")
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
            Text(L10n.t("alerts_unavailable_note"))
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal)
        .padding(.vertical, 8)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(L10n.format("synthetic_feed", ApiEnvironment.demoRealtimeProviderId))
    }

    @ViewBuilder
    private var content: some View {
        switch phase {
        case .loading:
            LoadingView(message: L10n.t("loading_alerts_ios"))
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
                    Text(L10n.t("feed_freshness"))
                    Spacer()
                    FreshnessBadge(freshness: freshness)
                }
                .accessibilityElement(children: .combine)
                if let source = response.sourceTimestamp {
                    labeledRow(L10n.t("source_timestamp"), source)
                }
                if let received = response.receivedAt {
                    labeledRow(L10n.t("received_at"), received)
                }
                StaleBannerView(freshness: freshness)
            }
            if let notes = response.notes, !notes.isEmpty {
                Section(L10n.t("notes")) {
                    ForEach(notes, id: \.self) { note in
                        Text(localizedKnownCopy(note))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            Section {
                if response.alerts.isEmpty {
                    Text(
                        freshness == .stale
                            ? L10n.t("alerts_stale_withhold")
                            : L10n.t("alerts_empty_not_clear")
                    )
                    .font(.body)
                    .foregroundStyle(.secondary)
                } else {
                    ForEach(response.alerts) { alert in
                        AlertRow(alert: alert)
                    }
                }
            } header: {
                Text(L10n.format("alerts_disruptions_count", response.alerts.count))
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
        .accessibilityLabel(L10n.format("labelled_value_a11y", title, value))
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
                if let cause = publishedAlertCauseLabel(alert.cause) {
                    metaChip(cause)
                }
                if let effect = publishedAlertEffectLabel(alert.effect) {
                    metaChip(effect)
                }
            }
            let informedRoutes = alert.informedRoutes ?? []
            if !informedRoutes.isEmpty {
                HStack(spacing: 8) {
                    ForEach(informedRoutes, id: \.id) { route in
                        let shortName = route.shortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                        if !shortName.isEmpty {
                            RouteBadge(label: shortName, color: route.color, textColor: route.textColor)
                        } else {
                            Text(route.id)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
                ForEach(informedRoutes.compactMap { route -> String? in
                    let name = route.longName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                    return name.isEmpty ? nil : name
                }, id: \.self) { longName in
                    Text(longName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                ForEach(informedRoutes.compactMap { route -> String? in
                    publishedAgencyName(route.agencyName)
                }, id: \.self) { agencyName in
                    Text(agencyName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                ForEach(informedRoutes.compactMap { route -> String? in
                    publishedAgencyUrl(route.agencyUrl)
                }, id: \.self) { agencyUrl in
                    Text(L10n.format("agency_url_value", agencyUrl))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                ForEach(informedRoutes.compactMap { route -> String? in
                    publishedAgencyLang(route.agencyLang)
                }, id: \.self) { agencyLang in
                    Text(L10n.format("agency_lang_value", agencyLang))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                ForEach(informedRoutes.compactMap { route -> String? in
                    let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                    return externalId.isEmpty ? nil : externalId
                }, id: \.self) { externalId in
                    Text(L10n.format("label_external_id_value", externalId))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            } else if !alert.routeDisplayLabels.isEmpty {
                Text(L10n.format("routes_list", alert.routeDisplayLabels.joined(separator: ", ")))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
            if !alert.stopDisplayLabels.isEmpty {
                Text(L10n.format("stops_list", alert.stopDisplayLabels.joined(separator: ", ")))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }
            ForEach((alert.informedStops ?? []).compactMap { stop -> String? in
                let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                return externalId.isEmpty ? nil : externalId
            }, id: \.self) { externalId in
                Text(L10n.format("label_external_id_value", externalId))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if let start = alert.activeStart {
                Text(activeWindow(start: start, end: alert.activeEnd))
                    .font(.caption2)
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
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(accessibilitySummary)
        ForEach(alert.informedRoutes ?? [], id: \.id) { route in
            let routeId = route.id.trimmingCharacters(in: .whitespacesAndNewlines)
            if !routeId.isEmpty {
                let shortName = route.shortName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                NavigationLink {
                    RouteDetailScreen(routeId: routeId, titleHint: route.shortName)
                } label: {
                    Text(L10n.format("alert_open_route", shortName.isEmpty ? routeId : shortName))
                }
            }
        }
        ForEach(alert.informedStops ?? [], id: \.id) { stop in
            let stopId = stop.id.trimmingCharacters(in: .whitespacesAndNewlines)
            if !stopId.isEmpty {
                let trimmedName = stop.name?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                let stopName = trimmedName.isEmpty ? stopId : trimmedName
                NavigationLink {
                    StopDetailScreen(stopId: stopId, stopName: stopName)
                } label: {
                    Text(L10n.format("alert_open_stop", stopName))
                }
            }
        }
        }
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
            return L10n.format("active_window", start, end)
        }
        return L10n.format("active_from", start)
    }

    private var accessibilitySummary: String {
        var parts = [alert.headerText ?? alert.entityId]
        if let description = alert.descriptionText { parts.append(description) }
        if let cause = publishedAlertCauseLabel(alert.cause) { parts.append(cause) }
        if let effect = publishedAlertEffectLabel(alert.effect) { parts.append(effect) }
        if !alert.routeDisplayLabels.isEmpty {
            parts.append(L10n.format("routes_list", alert.routeDisplayLabels.joined(separator: ", ")))
        }
        for route in alert.informedRoutes ?? [] {
            let externalId = route.externalId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            if !externalId.isEmpty {
                parts.append(L10n.format("label_external_id_value", externalId))
            }
        }
        if !alert.stopDisplayLabels.isEmpty {
            parts.append(L10n.format("stops_list", alert.stopDisplayLabels.joined(separator: ", ")))
        }
        for stop in alert.informedStops ?? [] {
            let externalId = stop.externalId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            if !externalId.isEmpty {
                parts.append(L10n.format("label_external_id_value", externalId))
            }
        }
        if let start = alert.activeStart {
            parts.append(activeWindow(start: start, end: alert.activeEnd))
        }
        if let source = alert.sourceTimestamp, !source.isEmpty {
            parts.append(L10n.format("source_received", source, alert.receivedAt.flatMap { $0.isEmpty ? nil : $0 } ?? L10n.t("freshness_unknown")))
        }
        if let provenance = publishedProvenanceLabel(alert.provenance) {
            parts.append(provenance)
        }
        parts.append(ObservationFreshness(raw: alert.freshness).accessibilityLabel)
        return parts.joined(separator: ", ")
    }
}
