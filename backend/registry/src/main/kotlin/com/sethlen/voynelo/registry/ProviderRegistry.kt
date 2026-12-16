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
    val capabilities: List<String>,
)

data class CoverageSnapshot(
    val regions: List<CoverageRegion>,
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
)

data class CoverageProvider(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val attribution: String?,
    val feedCount: Int,
    val livePollingEnabledFeeds: Int,
)

class ProviderRegistry(
    private val regions: List<RegisteredRegion>,
) {
    fun allRegions(): List<RegisteredRegion> = regions

    fun findRegion(id: RegionId): RegisteredRegion? = regions.find { it.id == id }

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
                        providers =
                            region.providers.map { provider ->
                                CoverageProvider(
                                    id = provider.id.value,
                                    name = provider.name,
                                    enabled = provider.enabled,
                                    attribution = provider.attribution,
                                    feedCount = provider.feeds.size,
                                    livePollingEnabledFeeds = provider.feeds.count { it.enabledInLiveMode }, // pragma: allowlist secret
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
        )

    fun forRegion(region: RegisteredRegion?): Map<String, Any?> {
        val implemented = phase1Schedule.map { it.name.lowercase() }
        return mapOf(
            "region" to region?.id?.value,
            "implemented" to implemented,
            "planned" to
                Capability.entries
                    .filterNot { it in phase1Schedule }
                    .map { it.name.lowercase() },
            "notes" to
                listOf(
                    "Nearby, search, routes and stop departures use published GTFS schedule snapshots only.",
                    "Live vehicles, disruptions and journey planning are not implemented yet.",
                    "Live provider polling is disabled by default.",
                    "Favourites are local-only on mobile clients; no server-side account store.",
                ),
        )
    }
}
