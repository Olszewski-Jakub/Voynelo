package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.domain.RegionId // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RealtimeImportRuntimeProperties // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RealtimeImportSource // pragma: allowlist secret
import com.sethlen.voynelo.realtime.LiveRtHttpFetcher // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RealtimeProviderScope // pragma: allowlist secret
import com.sethlen.voynelo.realtime.TrustedRtFeedSource // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.core.annotation.Order
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.ZoneOffset

@Configuration
class RealtimeImportConfiguration {
    @Bean
    fun trustedRtFeedSource(): TrustedRtFeedSource {
        val repoRoot = resolveRepoRoot()
        return TrustedRtFeedSource(TrustedRtFeedSource.defaultTrustedRoots(repoRoot))
    }

    @Bean
    fun realtimeProviderScope(
        properties: VoyneloProperties, // pragma: allowlist secret
        providerRegistry: ProviderRegistry,
    ): RealtimeProviderScope {
        val preferred =
            providerRegistry
                .findRegion(RegionId(properties.defaultRegion))
                ?.providers
                ?.map { it.id.value }
                .orEmpty()
        return RealtimeProviderScope { preferred }
    }

    /** One-shot live HTTP fetcher; continuous polling is not started by this bean. */
    @Bean
    fun liveRtHttpFetcher(properties: VoyneloProperties): LiveRtHttpFetcher = // pragma: allowlist secret
        LiveRtHttpFetcher(livePollingEnabled = properties.enableLivePolling) // pragma: allowlist secret

    /**
     * Fixture demos pin evaluation time near the Aurora pack header so freshness // pragma: allowlist secret
     * checks are deterministic. Live/prod leave evaluationInstant unset and use
     * the wall clock.
     */
    @Bean
    @Primary
    fun realtimeEvaluationClock(properties: VoyneloProperties): Clock { // pragma: allowlist secret
        val override = properties.realtime.evaluationInstant
        return if (override != null) {
            Clock.fixed(override, ZoneOffset.UTC)
        } else {
            Clock.systemUTC()
        }
    }

    @Bean
    @Order(160)
    fun realtimeImportRuntimeProperties(
        properties: VoyneloProperties, // pragma: allowlist secret
        providerRegistry: ProviderRegistry,
    ): RealtimeImportRuntimeProperties {
        val fixtureMode = properties.dataMode.equals("fixture", ignoreCase = true) // pragma: allowlist secret
        val enabled =
            properties.realtime.onStartup &&
                fixtureMode // live polling no longer drops local fixture RT import // pragma: allowlist secret
        val repoRoot = resolveRepoRoot()

        val discovered =
            providerRegistry
                .allRegions()
                .flatMap { it.providers }
                .flatMap { provider ->
                    provider.feeds
                        .filter { it.type == FeedType.GTFS_REALTIME }
                        .mapNotNull { feed ->
                            val url = feed.url ?: return@mapNotNull null
                            if (url.startsWith("http://", ignoreCase = true) ||
                                url.startsWith("https://", ignoreCase = true)
                            ) {
                                return@mapNotNull null
                            }
                            val pathPart =
                                if (url.startsWith("file:", ignoreCase = true)) {
                                    url.removePrefix("file:").removePrefix("//")
                                } else {
                                    url
                                }
                            val resolved =
                                resolvePath(pathPart, repoRoot).toAbsolutePath().normalize().toString()
                            RealtimeImportSource(
                                providerId = provider.id.value,
                                feedId = feed.id,
                                path = resolved,
                                entityType = feed.entityType,
                                staticFeedRef = feed.staticFeedRef,
                                maxAgeSeconds = feed.maxAgeSeconds,
                            )
                        }
                }

        return RealtimeImportRuntimeProperties(
            enabled = enabled,
            sources = discovered,
        )
    }

    private fun resolvePath(
        configured: String,
        repoRoot: Path,
    ): Path {
        val direct = Path.of(configured)
        if (direct.isAbsolute && Files.exists(direct)) return direct
        val fromRoot = repoRoot.resolve(configured)
        if (Files.exists(fromRoot)) return fromRoot
        return direct
    }

    private fun resolveRepoRoot(): Path {
        var cursor = Path.of("").toAbsolutePath()
        repeat(8) {
            if (Files.isDirectory(cursor.resolve("config/regions")) &&
                Files.isDirectory(cursor.resolve("fixtures")) // pragma: allowlist secret
            ) {
                return cursor
            }
            cursor = cursor.parent ?: return@repeat
        }
        return Path.of("").toAbsolutePath()
    }
}
