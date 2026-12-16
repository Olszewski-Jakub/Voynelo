import SwiftUI

/// Phase 0 coverage screen. Shared Kotlin framework integration is compiled on macOS CI.
/// On Linux this target is not built; see docs/PROGRESS.md for verification status.
struct CoverageScreen: View {
    @State private var phase: Phase = .loading

    enum Phase {
        case loading
        case empty
        case error(String)
        case content([RegionRow])
    }

    struct RegionRow: Identifiable {
        let id: String
        let title: String
        let subtitle: String
        let providers: [String]
    }

    var body: some View {
        NavigationStack {
            Group {
                switch phase {
                case .loading:
                    LoadingView(message: "Loading coverage…")
                case .empty:
                    EmptyStateView(
                        title: "No coverage configured",
                        detail: "Region manifests did not return any providers."
                    )
                case .error(let message):
                    ErrorStateView(message: message) {
                        Task { await refresh() }
                    }
                case .content(let rows):
                    List(rows) { row in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(row.title).font(.headline)
                            Text(row.subtitle).font(.subheadline).foregroundStyle(.secondary)
                            ForEach(row.providers, id: \.self) { provider in
                                Text(provider).font(.footnote)
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
            }
            .navigationTitle("Voynelo") // pragma: allowlist secret
            .toolbarBackground(.visible, for: .navigationBar)
            .task { await refresh() }
        }
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let rows = try await CoverageService.shared.loadRegions()
            phase = rows.isEmpty ? .empty : .content(rows)
        } catch {
            phase = .error(error.localizedDescription)
        }
    }
}
