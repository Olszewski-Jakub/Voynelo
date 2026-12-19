import SwiftUI

struct SearchScreen: View {
    @State private var query = ""
    @State private var phase: LoadPhase<SearchResponse>? = nil
    @State private var searchTask: Task<Void, Never>?

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                searchField
                results
            }
            .navigationTitle("Search")
            .navigationDestination(for: SearchStopHit.self) { stop in
                StopDeparturesScreen(stopId: stop.id, stopName: stop.name)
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
            TextField("Stops or routes", text: $query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.search)
                .onSubmit { Task { await runSearch(immediate: true) } }
                .accessibilityLabel("Search stops or routes")
            if !query.isEmpty {
                Button {
                    query = ""
                    phase = nil
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(.secondary)
                }
                .accessibilityLabel("Clear search")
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
                title: "Search the published schedule",
                detail: "Try a stop name, “B1”, or “Harbour” against the published snapshot."
            )
        case .loading:
            LoadingView(message: "Searching…")
        case .empty(let title, let detail):
            EmptyStateView(title: title, detail: detail)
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
                let providerIds = response.stops.map(\.providerId) + response.routes.map(\.providerId)
                if let note = ScheduleHonesty.scheduleSourceNote(providerIds) {
                    Text(note)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .listRowBackground(Color.clear)
                }
                if !response.stops.isEmpty {
                    Section("Stops") {
                        ForEach(response.stops) { stop in
                            NavigationLink(value: stop) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(stop.name).font(.headline)
                                    Text(stop.id)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                        .lineLimit(1)
                                }
                            }
                            .accessibilityLabel("Stop \(stop.name)")
                            .accessibilityHint("Opens departures")
                        }
                    }
                }
                if !response.routes.isEmpty {
                    Section("Routes") {
                        ForEach(response.routes) { route in
                            NavigationLink(value: route) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(routeTitle(route)).font(.headline)
                                    Text(route.id)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                        .lineLimit(1)
                                    Text(routeTypeLabel(route.routeType))
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }
                            }
                            .accessibilityLabel("Route \(routeTitle(route)), \(routeTypeLabel(route.routeType))")
                            .accessibilityHint("Opens route detail")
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

    private func routeTypeLabel(_ type: Int) -> String {
        switch type {
        case 0: return "Tram"
        case 1: return "Metro"
        case 2: return "Rail"
        case 3: return "Bus"
        case 4: return "Ferry"
        default: return "Mode \(type)"
        }
    }

    @MainActor
    private func runSearch(immediate: Bool) async {
        searchTask?.cancel()
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 2 else {
            phase = trimmed.isEmpty ? nil : .empty(
                title: "Keep typing",
                detail: "Enter at least two characters."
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
                let response = try await VoyneloApiClient.shared.search(query: trimmed) // pragma: allowlist secret
                guard !Task.isCancelled else { return }
                await MainActor.run {
                    if response.stops.isEmpty && response.routes.isEmpty {
                        phase = .empty(
                            title: "No matches",
                            detail: "Nothing in the published schedule matched “\(trimmed)”."
                        )
                    } else {
                        phase = .content(response)
                    }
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
}
