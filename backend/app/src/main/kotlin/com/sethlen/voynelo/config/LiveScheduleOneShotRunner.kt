package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.GtfsSnapshotImporter // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.LiveScheduleHttpFetcher // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.LiveScheduleOneShotImporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import java.nio.file.Files
import java.nio.file.Path

/**
 * Opt-in one-shot HTTPS GTFS Schedule import into PostgreSQL. // pragma: allowlist secret
 * Requires enable-live-polling + realtime.live-one-shot + NTA_API_KEY. // pragma: allowlist secret
 * Does not flip enabledInLiveMode or start a continuous poller. // pragma: allowlist secret
 * Local fixture schedule import still runs first as a fallback. // pragma: allowlist secret
 */
@Component
@Order(210)
class LiveScheduleOneShotRunner(
    private val properties: VoyneloProperties, // pragma: allowlist secret
    private val providerRegistry: ProviderRegistry,
    private val fetcher: LiveScheduleHttpFetcher,
    private val importer: GtfsSnapshotImporter,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.realtime.liveOneShot) { // pragma: allowlist secret
            return
        }
        if (!properties.enableLivePolling) { // pragma: allowlist secret
            log.warn("Live schedule one-shot requested but enable-live-polling is false — skipping") // pragma: allowlist secret
            return
        }

        val targets =
            providerRegistry
                .allRegions()
                .flatMap { it.providers }
                .flatMap { provider ->
                    provider.feeds
                        .filter { it.type == FeedType.GTFS_SCHEDULE }
                        .mapNotNull { feed ->
                            val url = feed.url?.trim().orEmpty()
                            if (!url.startsWith("https://", ignoreCase = true)) {
                                return@mapNotNull null
                            }
                            LiveScheduleOneShotImporter.Target(
                                providerId = provider.id.value,
                                feedId = feed.id,
                                url = url,
                                secretEnv = feed.secretEnv ?: "NTA_API_KEY",
                                authHeader = feed.authHeader,
                            )
                        }
                }

        if (targets.isEmpty()) {
            log.info("Live schedule one-shot: no HTTPS GTFS Schedule feeds declared in registry")
            return
        }

        log.warn(
            "Live schedule one-shot: fetching {} HTTPS GTFS Schedule feed(s). Not continuous polling. " +
                "licenceStatus remains verify-before-publication until redistribution is cleared.",
            targets.size,
        )

        val cacheDir = resolveRepoRoot().resolve("data/live-cache")
        val oneShot =
            LiveScheduleOneShotImporter(
                fetcher = fetcher,
                cacheDir = cacheDir,
                importSnapshot = importer::importSnapshot,
            )
        val outcomes = oneShot.importAll(targets)
        outcomes.forEach { outcome ->
            log.info(
                "Live schedule one-shot {}/{} -> {} ({})",
                outcome.providerId,
                outcome.feedId,
                outcome.status,
                outcome.detail ?: "${outcome.bytes} bytes",
            )
        }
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
