import SwiftUI

struct JourneyPlannerScreen: View {
    @State private var from = ApiEnvironment.demoOrigin
    @State private var to = ApiEnvironment.demoDestination
    @State private var phase: LoadPhase<JourneyPlanResponse>? = nil

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                form
                results
            }
            .navigationTitle("Planner")
        }
    }

    private var form: some View {
        VStack(alignment: .leading, spacing: 12) {
            endpointCard(title: "From", coordinate: from)
            endpointCard(title: "To", coordinate: to)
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
            Text("Uses real OTP itineraries from the synthetic Aurora graph when the local stack has it loaded. Not Ireland routing and not live NTA. Never invents legs.")
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .padding()
    }

    private func endpointCard(title: String, coordinate: DemoCoordinate) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            Text(coordinate.label)
                .font(.subheadline.weight(.medium))
            Text(String(format: "%.5f, %.5f", coordinate.lat, coordinate.lon))
                .font(.caption.monospacedDigit())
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
                    Section {
                        Text("Status: ITINERARIES")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.secondary)
                            .accessibilityLabel("Plan status itineraries")
                    }
                    ForEach(Array(response.itineraries.enumerated()), id: \.offset) { index, itinerary in
                        Section("Option \(index + 1) · \(formatDuration(itinerary.durationSeconds))") {
                            ForEach(itinerary.legs) { leg in
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(leg.mode)
                                        .font(.headline)
                                    Text("\(leg.fromName ?? "Origin") → \(leg.toName ?? "Destination")")
                                        .font(.subheadline)
                                        .foregroundStyle(.secondary)
                                    Text(formatDuration(leg.durationSeconds))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                .accessibilityElement(children: .combine)
                                .accessibilityLabel(
                                    "\(leg.mode) from \(leg.fromName ?? "origin") to \(leg.toName ?? "destination"), \(formatDuration(leg.durationSeconds))"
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
        do {
            let response = try await JourneyService.shared.plan(
                fromLat: from.lat,
                fromLon: from.lon,
                toLat: to.lat,
                toLon: to.lon
            )
            phase = .content(response)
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
