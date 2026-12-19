package com.sethlen.voynelo.registry // pragma: allowlist secret

import com.sethlen.voynelo.domain.Capability // pragma: allowlist secret
import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.domain.ProviderId // pragma: allowlist secret
import com.sethlen.voynelo.domain.RegionId // pragma: allowlist secret
import com.sethlen.voynelo.regionconfig.RegionManifest // pragma: allowlist secret
import com.sethlen.voynelo.regionconfig.RegionManifestLoader // pragma: allowlist secret
import java.nio.file.Path

data class RegisteredRegion(
    val id: RegionId,
    val countryCode: String,
    val name: String,
    val timeZone: String,
    val locales: List<String>,
    val currency: String,
    val coveragePolicy: String,
    val providers: List<RegisteredProvider>,
)

data class RegisteredProvider(
    val id: ProviderId,
    val name: String,
    val enabled: Boolean,
    val documentation: String?,
    val attribution: String?,
    val licenseStatus: String?,
    val feeds: List<RegisteredFeed>,
)

data class RegisteredFeed(
    val id: String,
    val type: FeedType,
    val url: String?,
    val entityType: String?,
    val staticFeedRef: String?,
    val enabledInLiveMode: Boolean, // pragma: allowlist secret
    val refreshSeconds: Int?,
    val maxAgeSeconds: Int?,
    val secretEnv: String?,
    val authHeader: String? = null,
    val overlaps: List<String>,
    val capabilities: List<String>,
) {
    /** Freshness threshold from the manifest; null when the feed has no proposed max age. */
    fun freshnessThresholdSeconds(): Int? = maxAgeSeconds
}

data class CoverageSnapshot(
    val regions: List<CoverageRegion>,
    val notes: List<String> =
        listOf(
            "Attribution and licenceStatus are declarative config metadata, not verification proof.",
            "Live provider feeds remain unverified until an explicit opt-in live validation run succeeds.",
            "Synthetic regions are demo-only and must not be treated as production coverage.",
        ),
    /** Published GTFS feed_info from imported schedule snapshots. Empty when none is published. */
    val publishedSchedules: List<PublishedScheduleFeed> = emptyList(),
)

data class PublishedScheduleFeed(
    val providerId: String,
    val feedId: String,
    val publisherName: String,
    /** Published feed_publisher_url when it is http or https. Blank, missing, and other schemes stay null. */
    val publisherUrl: String? = null,
    val feedVersion: String? = null,
    val feedLang: String? = null,
    /** ISO date from published feed_start_date. Invalid or missing stays null. */
    val feedStartDate: String? = null,
    /** ISO date from published feed_end_date. Invalid or missing stays null. */
    val feedEndDate: String? = null,
)

data class CoverageRegion(
    val id: String,
    val countryCode: String,
    val name: String,
    val timeZone: String,
    val locales: List<String>,
    val currency: String,
    val coveragePolicy: String,
    val providers: List<CoverageProvider>,
    val attributions: List<String>,
)

data class CoverageProvider(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val attribution: String?,
    val licenseStatus: String?,
    val liveFeedsVerified: Boolean,
    val feedCount: Int,
    val livePollingEnabledFeeds: Int,
    val feeds: List<CoverageFeed>,
)

data class CoverageFeed(
    val id: String,
    val type: String,
    val capabilities: List<String>,
    val enabledInLiveMode: Boolean, // pragma: allowlist secret
    val freshnessThresholdSeconds: Int?,
    val overlaps: List<String>,
    val liveVerification: String,
)

class ProviderRegistry(
    private val regions: List<RegisteredRegion>,
) {
    fun allRegions(): List<RegisteredRegion> = regions

    fun findRegion(id: RegionId): RegisteredRegion? = regions.find { it.id == id }

    fun findFeed(
        providerId: ProviderId,
        feedId: String,
    ): RegisteredFeed? =
        regions.asSequence()
            .flatMap { it.providers.asSequence() }
            .firstOrNull { it.id == providerId }
            ?.feeds
            ?.firstOrNull { it.id == feedId }

    fun coverage(): CoverageSnapshot =
        CoverageSnapshot(
            regions =
                regions.map { region ->
                    CoverageRegion(
                        id = region.id.value,
                        countryCode = region.countryCode,
                        name = region.name,
                        timeZone = region.timeZone,
                        locales = region.locales,
                        currency = region.currency,
                        coveragePolicy = region.coveragePolicy,
                        attributions =
                            region.providers
                                .mapNotNull { it.attribution?.takeIf(String::isNotBlank) }
                                .distinct(),
                        providers =
                            region.providers.map { provider ->
                                val liveVerified =
                                    provider.licenseStatus?.equals("verified", ignoreCase = true) == true &&
                                        provider.feeds.any { it.enabledInLiveMode } // pragma: allowlist secret
                                CoverageProvider(
                                    id = provider.id.value,
                                    name = provider.name,
                                    enabled = provider.enabled,
                                    attribution = provider.attribution,
                                    licenseStatus = provider.licenseStatus,
                                    liveFeedsVerified = liveVerified,
                                    feedCount = provider.feeds.size,
                                    livePollingEnabledFeeds =
                                        provider.feeds.count { it.enabledInLiveMode }, // pragma: allowlist secret
                                    feeds =
                                        provider.feeds.map { feed ->
                                            CoverageFeed(
                                                id = feed.id,
                                                type = feed.type.name.lowercase(),
                                                capabilities = feed.capabilities,
                                                enabledInLiveMode = feed.enabledInLiveMode, // pragma: allowlist secret
                                                freshnessThresholdSeconds = feed.freshnessThresholdSeconds(),
                                                overlaps = feed.overlaps,
                                                liveVerification =
                                                    when {
                                                        !feed.enabledInLiveMode -> "live-disabled" // pragma: allowlist secret
                                                        liveVerified -> "verified"
                                                        else -> "unverified"
                                                    },
                                            )
                                        },
                                )
                            },
                    )
                },
        )

    companion object {
        fun fromManifests(manifests: List<RegionManifest>): ProviderRegistry {
            val regionIds = mutableSetOf<String>()
            val registered =
                manifests.map { manifest ->
                    if (!regionIds.add(manifest.region.id)) {
                        error("Duplicate region id '${manifest.region.id}' across manifests")
                    }
                    RegisteredRegion(
                        id = RegionId(manifest.region.id),
                        countryCode = manifest.region.countryCode,
                        name = manifest.region.name,
                        timeZone = manifest.region.timeZone,
                        locales = manifest.region.locales,
                        currency = manifest.region.currency,
                        coveragePolicy = manifest.region.coveragePolicy,
                        providers =
                            manifest.providers.map { provider ->
                                RegisteredProvider(
                                    id = ProviderId(provider.id),
                                    name = provider.name,
                                    enabled = provider.enabled,
                                    documentation = provider.documentation,
                                    attribution = provider.attribution,
                                    licenseStatus = provider.licenseStatus,
                                    feeds =
                                        provider.feeds.map { feed ->
                                            RegisteredFeed(
                                                id = feed.id,
                                                type = FeedType.fromConfig(feed.type),
                                                url = feed.url,
                                                entityType = feed.entityType,
                                                staticFeedRef = feed.staticFeedRef,
                                                enabledInLiveMode = feed.enabledInLiveMode, // pragma: allowlist secret
                                                refreshSeconds = feed.proposedRefreshSeconds,
                                                maxAgeSeconds = feed.proposedMaxAgeSeconds,
                                                secretEnv = feed.authentication?.secretEnv,
                                                authHeader = feed.authentication?.header,
                                                overlaps = feed.overlaps,
                                                capabilities = feed.capabilities,
                                            )
                                        },
                                )
                            },
                    )
                }
            return ProviderRegistry(registered)
        }

        fun loadFromDirectory(directory: Path): ProviderRegistry {
            val manifests = RegionManifestLoader().loadDirectory(directory)
            return fromManifests(manifests)
        }
    }
}

object ImplementedCapabilities {
    /** Honest capability surface — only what is actually implemented. */
    val phase1Schedule: Set<Capability> =
        setOf(
            Capability.COVERAGE,
            Capability.FAVOURITES_LOCAL,
            Capability.NEARBY_STOPS,
            Capability.SEARCH,
            Capability.DEPARTURES,
            Capability.JOURNEY_PLANNING,
        )

    /** Phase 2 local GTFS-RT merge (synthetic packs); not live NTA verification. */
    val phase2Realtime: Set<Capability> =
        phase1Schedule +
            setOf(
                Capability.LIVE_VEHICLES,
                Capability.DISRUPTIONS,
            )

    fun forRegion(region: RegisteredRegion?): Map<String, Any?> {
        val implemented = phase2Realtime.map { it.name.lowercase() }
        return mapOf(
            "region" to region?.id?.value,
            "implemented" to implemented,
            "planned" to
                Capability.entries
                    .filterNot { it in phase2Realtime }
                    .map { it.name.lowercase() },
            "attributions" to region?.providers?.mapNotNull { it.attribution }?.distinct().orEmpty(),
            "licenseStatuses" to
                region?.providers?.mapNotNull { provider ->
                    provider.licenseStatus?.let { status ->
                        mapOf(
                            "providerId" to provider.id.value,
                            "licenseStatus" to status,
                            "liveFeedsVerified" to
                                (
                                    status.equals("verified", ignoreCase = true) &&
                                        provider.feeds.any { it.enabledInLiveMode } // pragma: allowlist secret
                                ),
                        )
                    }
                }.orEmpty(),
            "notes" to
                listOf(
                    "Nearby, search and routes use published GTFS schedule snapshots.",
                    "Departures and trip detail merge schedule with trusted local GTFS-RT trip updates when fresh; STALE falls back to schedule.",
                    "Journey planning is available via OTP when the routing engine is enabled; otherwise UNAVAILABLE.",
                    "Vehicle positions and service alerts use local GTFS-RT only; missing GPS omits markers (never invent GPS or ETAs).",
                    "Live provider polling is disabled; live feeds remain unverified.",
                    "Licence/attribution strings are config metadata; synthetic packs are demo-only.",
                    "Favourites are local-only on mobile clients; no server-side account store.",
                ),
        )
    }
}
