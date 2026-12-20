import SwiftUI

/// Phase 0 coverage screen. Shared Kotlin framework integration is compiled on macOS CI.
/// On Linux this target is not built; see docs/PROGRESS.md for verification status.
struct CoverageScreen: View {
    @State private var phase: Phase = .loading

    enum Phase {
        case loading
        case empty
        case offline(String)
        case error(String)
        case content([RegionRow], [CoverageServiceBackend.PublishedScheduleRow])
    }

    struct RegionRow: Identifiable {
        let id: String
        let title: String
        let subtitle: String
        let providers: [ProviderLine]
    }

    struct ProviderLine: Hashable {
        let summary: String
        let attribution: String?
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                Group {
                    switch phase {
                    case .loading:
                        LoadingView(message: L10n.t("coverage_loading"))
                    case .empty:
                        EmptyStateView(
                            title: L10n.t("coverage_empty_title"),
                            detail: L10n.t("coverage_empty_body")
                        )
                    case .offline(let message):
                        OfflineStateView(message: message) {
                            Task { await refresh() }
                        }
                    case .error(let message):
                        ErrorStateView(message: message) {
                            Task { await refresh() }
                        }
                    case .content(let rows, let feeds):
                        List {
                            ForEach(rows) { row in
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(row.title).font(.headline)
                                    Text(row.subtitle).font(.subheadline).foregroundStyle(.secondary)
                                    ForEach(row.providers, id: \.self) { provider in
                                        Text(provider.summary).font(.footnote)
                                        if let attribution = provider.attribution {
                                            Text(attribution)
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                        }
                                    }
                                }
                                .padding(.vertical, 4)
                                .accessibilityElement(children: .combine)
                                .accessibilityLabel(
                                    (
                                        [row.title, row.subtitle]
                                            + row.providers.flatMap { provider in
                                                [provider.summary, provider.attribution].compactMap { $0 }
                                            }
                                    )
                                    .joined(separator: ". ")
                                )
                            }
                            if !feeds.isEmpty {
                                Section {
                                    Text(L10n.t("settings_published_schedules_body"))
                                        .font(.footnote)
                                        .foregroundStyle(.secondary)
                                    ForEach(feeds) { feed in
                                        VStack(alignment: .leading, spacing: 4) {
                                            Text(L10n.format("settings_published_schedule_line", feed.publisherName, feed.providerId, feed.feedId))
                                                .font(.body)
                                            if let url = feed.publisherUrl {
                                                Text(L10n.format("agency_url_value", url))
                                                    .font(.caption)
                                                    .foregroundStyle(.secondary)
                                            }
                                            if let version = feed.feedVersion {
                                                Text(L10n.format("settings_published_feed_version", version))
                                                    .font(.caption)
                                                    .foregroundStyle(.secondary)
                                            }
                                            if let lang = feed.feedLang {
                                                Text(L10n.format("settings_published_feed_lang", lang))
                                                    .font(.caption)
                                                    .foregroundStyle(.secondary)
                                            }
                                            if feed.feedStartDate != nil || feed.feedEndDate != nil {
                                                Text(
                                                    L10n.format(
                                                        "settings_published_feed_dates",
                                                        feed.feedStartDate ?? L10n.t("freshness_unknown"),
                                                        feed.feedEndDate ?? L10n.t("freshness_unknown")
                                                    )
                                                )
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                            }
                                        }
                                    }
                                } header: {
                                    Text(L10n.t("settings_published_schedules"))
                                }
                            }
                        }
                    }
                }
            }
            .navigationTitle(L10n.t("live_coverage"))
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink {
                        SettingsScreen()
                    } label: {
                        Image(systemName: "gearshape")
                    }
                    .accessibilityLabel(L10n.t("coverage_settings_a11y"))
                }
            }
            .task { await refresh() }
        }
    }

    @MainActor
    private func refresh() async {
        phase = .loading
        do {
            let rows = try await CoverageService.shared.loadRegions()
            let feeds = (try? await CoverageService.shared.loadPublishedSchedules()) ?? []
            phase = rows.isEmpty ? .empty : .content(rows, feeds)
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
