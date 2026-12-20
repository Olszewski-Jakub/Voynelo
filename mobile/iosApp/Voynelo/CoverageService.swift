import Foundation

#if canImport(VoyneloShared) // pragma: allowlist secret
import VoyneloShared // pragma: allowlist secret
#endif

/// Loads coverage from the backend via the shared KMP module when linked.
enum CoverageService {
    static let shared = CoverageServiceBackend()
}

struct CoverageServiceBackend {
    struct AttributionRow: Identifiable, Sendable, Hashable {
        let id: String
        let regionId: String
        let regionName: String
        let providerId: String
        let providerName: String
        let attribution: String?
        let licenseStatus: String?
        let liveFeedsVerified: Bool
    }

    private struct RegionBridge: Sendable {
        let id: String
        let name: String
        let countryCode: String
        let timeZone: String
        let providers: [ProviderBridge]
    }

    private struct ProviderBridge: Sendable {
        let id: String
        let name: String
        let attribution: String?
        let licenseStatus: String?
        let liveFeedsVerified: Bool
        let feedCount: Int
        let livePollingEnabledFeeds: Int
    }

    func loadRegions() async throws -> [CoverageScreen.RegionRow] {
        let regions = try await fetchRegions()
        return regions.map { region in
            CoverageScreen.RegionRow(
                id: region.id,
                title: region.name,
                subtitle: "\(region.countryCode) · \(region.timeZone)",
                providers: region.providers.map { provider in
                    let verified = provider.liveFeedsVerified ? L10n.t("settings_verified") : L10n.t("settings_not_verified")
                    var line = L10n.format("settings_provider_line", provider.name, provider.id)
                    if let licence = provider.licenseStatus?.trimmingCharacters(in: .whitespacesAndNewlines), !licence.isEmpty {
                        line += L10n.format("settings_provider_licence_line", licence)
                    }
                    line += L10n.format("coverage_provider_feeds", provider.feedCount)
                    line += L10n.format("coverage_provider_live_polling", provider.livePollingEnabledFeeds)
                    line += L10n.format("coverage_provider_verified_line", verified)
                    let attribution = provider.attribution?.trimmingCharacters(in: .whitespacesAndNewlines)
                    return CoverageScreen.ProviderLine(
                        summary: line,
                        attribution: attribution.flatMap { $0.isEmpty ? nil : $0 }
                    )
                }
            )
        }
    }

    struct PublishedScheduleRow: Identifiable, Sendable, Hashable {
        let id: String
        let publisherName: String
        let providerId: String
        let feedId: String
        let publisherUrl: String?
        let feedVersion: String?
        let feedLang: String?
        let feedStartDate: String?
        let feedEndDate: String?
    }

    /// Published GTFS feed_info from coverage. Missing publisher rows stay absent.
    func loadPublishedSchedules() async throws -> [PublishedScheduleRow] {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let useCase = SharedSdkHost.coverageUseCase()
        return try await withCheckedThrowingContinuation { continuation in
            CoverageIosFacade().fetchPublishedSchedules(useCase: useCase) { feeds, error in
                if let error {
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 1,
                            userInfo: [NSLocalizedDescriptionKey: String(describing: error)]
                        )
                    )
                    return
                }
                let rows = (feeds ?? []).compactMap { feed -> PublishedScheduleRow? in
                    let name = feed.publisherName.trimmingCharacters(in: .whitespacesAndNewlines)
                    guard !name.isEmpty else { return nil }
                    return PublishedScheduleRow(
                        id: "\(feed.providerId)/\(feed.feedId)",
                        publisherName: name,
                        providerId: feed.providerId,
                        feedId: feed.feedId,
                        publisherUrl: publishedAgencyUrl(feed.publisherUrl),
                        feedVersion: Self.blankToNil(feed.feedVersion),
                        feedLang: Self.blankToNil(feed.feedLang),
                        feedStartDate: Self.blankToNil(feed.feedStartDate),
                        feedEndDate: Self.blankToNil(feed.feedEndDate)
                    )
                }
                continuation.resume(returning: rows)
            }
        }
        #else
        throw NSError(domain: "Voynelo", code: 1, userInfo: [ // pragma: allowlist secret
            NSLocalizedDescriptionKey: "VoyneloShared framework is not linked in this build configuration" // pragma: allowlist secret
        ])
        #endif
    }

    struct CapabilityLicenseRow: Identifiable, Sendable, Hashable {
        let id: String
        let providerId: String
        let licenseStatus: String
        let liveFeedsVerified: Bool
    }

    struct CapabilityRow: Identifiable, Sendable, Hashable {
        let id: String
        let regionId: String
        let implemented: [String]
        let planned: [String]
        let licenseStatuses: [CapabilityLicenseRow]
        let notes: [String]
    }

    struct CapabilityLoad: Sendable {
        let rows: [CapabilityRow]
        let warnings: [String]
    }

    /// Capabilities for each coverage region. A failed region stays a warning, not an all-clear.
    func loadCapabilities() async -> CapabilityLoad {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        let regions: [RegionBridge]
        do {
            regions = try await fetchRegions()
        } catch {
            return CapabilityLoad(rows: [], warnings: [error.localizedDescription])
        }
        var rows: [CapabilityRow] = []
        var warnings: [String] = []
        let useCase = SharedSdkHost.capabilitiesUseCase()
        for region in regions {
            do {
                let snapshot = try await fetchCapabilities(useCase: useCase, regionId: region.id)
                let regionId = snapshot.region?.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty ?? region.id
                rows.append(
                    CapabilityRow(
                        id: regionId,
                        regionId: regionId,
                        implemented: snapshot.implemented.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty },
                        planned: snapshot.planned.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty },
                        licenseStatuses: snapshot.licenseStatuses.map { status in
                            CapabilityLicenseRow(
                                id: "\(regionId)/\(status.providerId)",
                                providerId: status.providerId,
                                licenseStatus: status.licenseStatus,
                                liveFeedsVerified: status.liveFeedsVerified
                            )
                        },
                        notes: snapshot.notes.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
                    )
                )
            } catch {
                warnings.append("Capabilities for \(region.id) unavailable (\(error.localizedDescription)).")
            }
        }
        return CapabilityLoad(rows: rows, warnings: warnings)
        #else
        return CapabilityLoad(
            rows: [],
            warnings: ["VoyneloShared framework is not linked in this build configuration"] // pragma: allowlist secret
        )
        #endif
    }

    #if canImport(VoyneloShared) // pragma: allowlist secret
    private func fetchCapabilities(
        useCase: GetCapabilitiesUseCase,
        regionId: String
    ) async throws -> CapabilitiesSnapshot {
        try await withCheckedThrowingContinuation { continuation in
            CapabilitiesIosFacade().fetch(useCase: useCase, regionId: regionId) { snapshot, error in
                if let error {
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 1,
                            userInfo: [NSLocalizedDescriptionKey: String(describing: error)]
                        )
                    )
                    return
                }
                guard let snapshot else {
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 1,
                            userInfo: [NSLocalizedDescriptionKey: "Capabilities response was empty"]
                        )
                    )
                    return
                }
                continuation.resume(returning: snapshot)
            }
        }
    }
    #endif

    /// Provider attribution + licenceStatus from coverage API (config metadata, not live proof).
    func loadAttributions() async throws -> [AttributionRow] {
        let regions = try await fetchRegions()
        return regions.flatMap { region in
            region.providers.map { provider in
                AttributionRow(
                    id: "\(region.id)/\(provider.id)",
                    regionId: region.id,
                    regionName: region.name,
                    providerId: provider.id,
                    providerName: provider.name,
                    attribution: provider.attribution,
                    licenseStatus: provider.licenseStatus,
                    liveFeedsVerified: provider.liveFeedsVerified
                )
            }
        }
    }

    private static func blankToNil(_ raw: String?) -> String? {
        let value = raw?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return value.isEmpty ? nil : value
    }

    private func fetchRegions() async throws -> [RegionBridge] {
        #if canImport(VoyneloShared) // pragma: allowlist secret
        // Room-backed SharedSdk (favouritesDatabaseBuilder) — same host as favourites/journey.
        let useCase = SharedSdkHost.coverageUseCase()
        return try await withCheckedThrowingContinuation { continuation in
            CoverageIosFacade().fetch(useCase: useCase) { regions, error in
                if let error {
                    // Kotlin Exception types are not always Swift Error-convertible on newer Xcode.
                    continuation.resume(
                        throwing: NSError(
                            domain: "VoyneloShared", // pragma: allowlist secret
                            code: 1,
                            userInfo: [NSLocalizedDescriptionKey: String(describing: error)]
                        )
                    )
                    return
                }
                let bridged = (regions ?? []).map { region in
                    RegionBridge(
                        id: region.id,
                        name: region.name,
                        countryCode: region.countryCode,
                        timeZone: region.timeZone,
                        providers: region.providers.map { provider in
                            ProviderBridge(
                                id: provider.id,
                                name: provider.name,
                                attribution: provider.attribution,
                                licenseStatus: provider.licenseStatus,
                                liveFeedsVerified: provider.liveFeedsVerified,
                                feedCount: Int(provider.feedCount),
                                livePollingEnabledFeeds: Int(provider.livePollingEnabledFeeds)
                            )
                        }
                    )
                }
                continuation.resume(returning: bridged)
            }
        }
        #else
        throw NSError(domain: "Voynelo", code: 1, userInfo: [ // pragma: allowlist secret
            NSLocalizedDescriptionKey: "VoyneloShared framework is not linked in this build configuration" // pragma: allowlist secret
        ])
        #endif
    }
}

private extension String {
    var nilIfEmpty: String? {
        isEmpty ? nil : self
    }
}
