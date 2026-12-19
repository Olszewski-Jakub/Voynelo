import SwiftUI

private enum EndpointTarget: String, Identifiable {
    case from
    case to
    var id: String { rawValue }
}

private struct PlannerStopPicker: View {
    let title: String
    let onPick: (SearchStopHit) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""
    @State private var stops: [SearchStopHit] = []
    @State private var message = "Type at least two characters."
    @State private var searchTask: Task<Void, Never>?

    var body: some View {
        NavigationStack {
            List {
                TextField("Search published stops", text: $query)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .onChange(of: query) { _, newValue in
                        searchTask?.cancel()
                        searchTask = Task { await search(newValue) }
                    }
                if stops.isEmpty {
                    Text(message)
                        .foregroundStyle(.secondary)
                } else {
                    ForEach(stops) { stop in
                        Button {
                            onPick(stop)
                        } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(stop.name)
                                Text(stop.providerId)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .disabled(stop.lat == nil || stop.lon == nil)
                    }
                }
            }
            .navigationTitle(title)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
            }
        }
    }

    @MainActor
    private func search(_ raw: String) async {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else {
            stops = []
            message = "Type at least two characters."
            return
        }
        message = "Searching…"
        do {
            try await Task.sleep(nanoseconds: 250_000_000)
            let response = try await VoyneloApiClient.shared.search(query: trimmed) // pragma: allowlist secret
            stops = response.stops.filter { $0.lat != nil && $0.lon != nil }
            message = stops.isEmpty ? "No published stops matched “\(trimmed)”." : ""
        } catch is CancellationError {
            return
        } catch {
            stops = []
            message = error.localizedDescription
        }
    }
}

private enum PlanWhen: String, CaseIterable, Identifiable {
    case leaveNow = "Leave now"
    case departAt = "Depart at"
    case arriveBy = "Arrive by"

    var id: String { rawValue }
}

struct JourneyPlannerScreen: View {
    @State private var favourites = DeviceFavouritesStore.shared
    @State private var from = ApiEnvironment.demoOrigin
    @State private var to = ApiEnvironment.demoDestination
    @State private var fromNote = "Fixed demo pin — not live GPS."
    @State private var toNote = "Fixed demo pin — not live GPS."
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
            .navigationTitle("Planner")
            .sheet(item: $picking) { target in
                PlannerStopPicker(title: target == .from ? "Choose origin stop" : "Choose destination stop") { stop in
                    guard let lat = stop.lat, let lon = stop.lon else { return }
                    let note = stopNote(stop)
                    let place = DemoCoordinate(
                        lat: lat,
                        lon: lon,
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
                fromNote = "One-shot device fix for this plan only. Not stored as travel history."
                phase = nil
                disruptionNote = nil
                matchedAlerts = []
            }
        }
    }

    private var form: some View {
        VStack(alignment: .leading, spacing: 12) {
            endpointCard(title: "From", coordinate: from, note: fromNote)
            Button("Choose origin stop") { picking = .from }
            Button("Use my location as origin") { location.requestOneShotLocation() }
            if case .denied = location.status {
                Text("Location permission denied. Origin stays the selected stop or demo pin.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if case .restricted = location.status {
                Text("Location is restricted on this device. Origin stays the selected stop or demo pin.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if case .failed(let message) = location.status {
                Text(message)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            endpointCard(title: "To", coordinate: to, note: toNote)
            Button("Choose destination stop") { picking = .to }
            if let stopId = to.stopId, !stopId.isEmpty {
                Button(favourites.containsDestination(stopId) ? "Remove destination favourite" : "Save destination") {
                    favourites.toggleDestination(
                        id: stopId,
                        name: to.label,
                        stopId: stopId,
                        lat: to.lat,
                        lon: to.lon
                    )
                }
                .accessibilityLabel(
                    favourites.containsDestination(stopId)
                        ? "Remove \(to.label) from destination favourites"
                        : "Save \(to.label) as a destination favourite"
                )
            }
            Button {
                swap(&from, &to)
                swap(&fromNote, &toNote)
                phase = nil
            } label: {
                Label("Swap", systemImage: "arrow.up.arrow.down")
            }
            .accessibilityHint("Swaps the origin and destination")
            Picker("When", selection: $planWhen) {
                ForEach(PlanWhen.allCases) { option in
                    Text(option.rawValue).tag(option)
                }
            }
            .pickerStyle(.segmented)
            .accessibilityLabel("Leave now, depart at, or arrive by")
            if planWhen != .leaveNow {
                DatePicker(
                    "Europe/Dublin time",
                    selection: $when,
                    displayedComponents: [.date, .hourAndMinute]
                )
                .environment(\.timeZone, TimeZone(identifier: "Europe/Dublin") ?? .gmt)
            }
            Button {
                Task { await plan() }
            } label: {
                Label("Plan journey", systemImage: "arrow.triangle.swap")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .tint(VoyneloColors.accent) // pragma: allowlist secret
            .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
            .accessibilityHint("Requests itineraries from \(from.label) to \(to.label)")
            Text("Uses real OTP itineraries from the graph loaded by the local stack. The default graph is the synthetic Aurora demo, not Ireland or live NTA. A stop outside that graph returns no route. Never invents legs.")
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
            Text(coordinate.label)
                .font(.subheadline.weight(.medium))
            Text(String(format: "%.5f, %.5f", coordinate.lat, coordinate.lon))
                .font(.caption.monospacedDigit())
                .foregroundStyle(.secondary)
            Text(note)
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 10, style: .continuous)) // pragma: allowlist secret
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title): \(coordinate.label)")
    }

    @ViewBuilder
    private var results: some View {
        switch phase {
        case nil:
            EmptyStateView(
                title: "Ready to plan",
                detail: "Synthetic Aurora OD presets are pre-filled for the tiny OTP graph."
            )
        case .loading:
            LoadingView(message: "Planning journey…")
        case .empty(let title, let detail):
            EmptyStateView(title: title, detail: detail)
        case .offline(let message):
            OfflineStateView(message: message) {
                Task { await plan() }
            }
        case .error(let message):
            ErrorStateView(title: "Plan failed", message: message) {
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
                    title: "No itineraries",
                    detail: response.reason ?? "API returned ITINERARIES with an empty list."
                )
            } else {
                List {
                    Section("Disruptions") {
                        if let disruptionNote {
                            Text(disruptionNote)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        if matchedAlerts.isEmpty, disruptionNote != nil, disruptionNote?.contains("Loading") != true {
                            Text("Absence is not claimed as all-clear.")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        ForEach(matchedAlerts) { alert in
                            VStack(alignment: .leading, spacing: 2) {
                                Text(alert.headerText ?? alert.entityId)
                                if let effect = alert.effect {
                                    Text("Effect \(effect)")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                    ForEach(Array(response.itineraries.enumerated()), id: \.offset) { index, itinerary in
                        Section(itineraryTitle(index: index, itinerary: itinerary)) {
                            if let window = clockWindow(start: itinerary.startTime, end: itinerary.endTime) {
                                Text(window)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            itineraryGeometry(itinerary)
                            ForEach(itinerary.legs) { leg in
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(legTitle(leg))
                                        .font(.headline)
                                    Text("\(leg.fromName ?? "Origin") → \(leg.toName ?? "Destination")")
                                        .font(.subheadline)
                                        .foregroundStyle(.secondary)
                                    Text(legDetail(leg))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                .accessibilityElement(children: .combine)
                                .accessibilityLabel(
                                    "\(legTitle(leg)) from \(leg.fromName ?? "origin") to \(leg.toName ?? "destination"), \(legDetail(leg))"
                                )
                            }
                        }
                    }
                }
                .listStyle(.insetGrouped)
            }
        case "NO_ROUTE":
            EmptyStateView(
                title: "No route",
                detail: response.reason ?? "OTP found no itinerary for this OD/time."
            )
        case "UNAVAILABLE":
            ErrorStateView(
                title: "Routing unavailable",
                message: response.reason
                    ?? "Backend returned UNAVAILABLE — OTP may be disabled or unreachable.",
                retry: { Task { await plan() } }
            )
        default:
            ErrorStateView(
                title: "Unexpected status",
                message: "status=\(response.status) \(response.reason ?? "")",
                retry: { Task { await plan() } }
            )
        }
    }

    private func itineraryTitle(index: Int, itinerary: JourneyItinerary) -> String {
        let transfers = itinerary.numberOfTransfers.map { " · \($0) transfers" } ?? ""
        return "Option \(index + 1) · \(formatDuration(itinerary.durationSeconds))\(transfers)"
    }

    private func legTitle(_ leg: JourneyLeg) -> String {
        if let route = leg.routeShortName, !route.isEmpty {
            return "\(leg.mode) \(route)"
        }
        return leg.mode
    }

    private func legDetail(_ leg: JourneyLeg) -> String {
        let duration = formatDuration(leg.durationSeconds)
        if let window = clockWindow(start: leg.startTime, end: leg.endTime) {
            return "\(duration) · \(window)"
        }
        return duration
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
            Text("OTP did not return drawable leg geometry. Walking and transit paths are not inferred from stop coordinates.")
                .font(.caption)
                .foregroundStyle(.secondary)
        } else {
            JourneyItineraryMap(itinerary: itinerary)
                .frame(height: 220)
                .listRowInsets(EdgeInsets())
            if itinerary.legs.contains(where: { $0.geometryTruncated == true }) {
                Text("Geometry is bounded at 2000 points per leg. Extra OTP points were omitted.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private func clockWindow(start: String?, end: String?) -> String? {
        guard let startClock = formatClock(start), let endClock = formatClock(end) else {
            return nil
        }
        return "\(startClock)–\(endClock) Europe/Dublin"
    }

    private func formatClock(_ raw: String?) -> String? {
        guard let raw, let date = ISO8601DateFormatter().date(from: raw) else {
            return nil
        }
        let formatter = DateFormatter()
        formatter.timeZone = TimeZone(identifier: "Europe/Dublin")
        formatter.dateFormat = "HH:mm"
        return formatter.string(from: date)
    }

    private func formatDuration(_ seconds: Int64) -> String {
        let total = Int(seconds)
        let minutes = total / 60
        let rem = total % 60
        if minutes >= 60 {
            return String(format: "%dh %dm", minutes / 60, minutes % 60)
        }
        if minutes > 0 {
            return rem == 0 ? "\(minutes) min" : "\(minutes) min \(rem) s"
        }
        return "\(rem) s"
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
        disruptionNote = "Loading disruptions…"
        let providers = [from.providerId, to.providerId].compactMap { $0 }
        let operators = providers.filter { !ScheduleHonesty.looksSyntheticProvider($0) }
        let providerId = operators.count == 1 ? operators[0] : ApiEnvironment.demoRealtimeProviderId
        let feedNote =
            operators.count == 1
            ? "Alerts requested for \(providerId). An unloaded feed is shown as unavailable, not as all-clear."
            : "Labelled Aurora demo alerts. The default Ireland provider has no configured service-alerts feed."
        do {
            let disruptions = try await RealtimeService.shared.disruptions()
            let operatorOnly = operators.count == 1
            let operatorLoaded =
                !operatorOnly || disruptions.feeds.contains { $0.providerId == providerId }
            let alerts = disruptions.asServiceAlertsResponse(
                providerIds: operatorOnly ? [providerId] : nil
            )
            if disruptions.isUnloaded || !operatorLoaded {
                disruptionNote = "No service-alerts feed is loaded for \(providerId). This is not an all-clear."
                matchedAlerts = []
                return
            }
            let extraStops = [from.stopId, to.stopId].compactMap { $0 }
            var seen = Set<String>()
            matchedAlerts = response.itineraries.flatMap { itinerary in
                JourneyDisruptionMatch.matchingAlerts(alerts.alerts, legs: itinerary.legs, extraStopIds: extraStops)
            }.filter { seen.insert($0.entityId).inserted }
            if matchedAlerts.isEmpty {
                disruptionNote =
                    alerts.alerts.isEmpty
                    ? "\(feedNote) Freshness \(alerts.freshness). The loaded feed has no structured alerts."
                    : "\(feedNote) Freshness \(alerts.freshness). No loaded alerts matched this itinerary."
            } else {
                disruptionNote = "\(feedNote) Freshness \(alerts.freshness)."
            }
        } catch {
            disruptionNote = error.localizedDescription
            matchedAlerts = []
        }
    }

    private func stopNote(_ stop: SearchStopHit) -> String {
        let source = ScheduleHonesty.looksSyntheticProvider(stop.providerId)
            ? "Labelled synthetic demo pack. Not a live operator feed."
            : "Published operator schedule. Not live GPS and not a live NTA feed."
        return "Stop coordinates from the published schedule. \(source)"
    }

    private static func defaultPlanDate() -> Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Dublin") ?? .gmt
        let now = Date()
        return calendar.date(bySettingHour: 9, minute: 0, second: 0, of: now) ?? now
    }
}
