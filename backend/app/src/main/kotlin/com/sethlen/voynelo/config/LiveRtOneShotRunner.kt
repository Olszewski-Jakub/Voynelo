package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.realtime.LiveRtHttpFetcher // pragma: allowlist secret
import com.sethlen.voynelo.realtime.LiveRtOneShotImporter // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RealtimeFeedLoader // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

/**
 * Opt-in one-shot HTTPS GTFS-RT import into the in-memory store. // pragma: allowlist secret
 * Requires enable-live-polling + realtime.live-one-shot + feed secret env. // pragma: allowlist secret
 * Does not flip enabledInLiveMode or start a continuous poller. // pragma: allowlist secret
 */
@Component
@Order(260)
class LiveRtOneShotRunner(
    private val properties: VoyneloProperties, // pragma: allowlist secret
    private val providerRegistry: ProviderRegistry,
    private val fetcher: LiveRtHttpFetcher,
    private val loader: RealtimeFeedLoader,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.realtime.liveOneShot) { // pragma: allowlist secret
            return
        }
        if (!properties.enableLivePolling) { // pragma: allowlist secret
            log.warn("Live one-shot requested but enable-live-polling is false — skipping") // pragma: allowlist secret
            return
        }

        val targets =
            providerRegistry
                .allRegions()
                .flatMap { it.providers }
                .flatMap { provider ->
                    provider.feeds
                        .filter { it.type == FeedType.GTFS_REALTIME }
                        .mapNotNull { feed ->
                            val url = feed.url?.trim().orEmpty()
                            if (!url.startsWith("https://", ignoreCase = true)) {
                                return@mapNotNull null
                            }
                            LiveRtOneShotImporter.Target(
                                providerId = provider.id.value,
                                feedId = feed.id,
                                url = url,
                                entityType = feed.entityType,
                                staticFeedRef = feed.staticFeedRef,
                                maxAgeSeconds = feed.maxAgeSeconds,
                                secretEnv = feed.secretEnv,
                                authHeader = feed.authHeader,
                            )
                        }
                }

        if (targets.isEmpty()) {
            log.info("Live one-shot: no HTTPS GTFS-RT feeds declared in registry")
            return
        }

        log.warn(
            "Live one-shot: fetching {} HTTPS GTFS-RT feed(s). Not continuous polling. " +
                "licenceStatus remains verify-before-publication until redistribution is cleared.",
            targets.size,
        )

        val importer =
            LiveRtOneShotImporter(
                fetcher = fetcher,
                loadBytes = { req, bytes, uri -> loader.loadBytes(req, bytes, uri) },
            )
        val outcomes = importer.importAll(targets)
        outcomes.forEach { outcome ->
            log.info(
                "Live one-shot {}/{} -> {} ({})",
                outcome.providerId,
                outcome.feedId,
                outcome.status,
                outcome.detail ?: "${outcome.bytes} bytes",
            )
        }
    }
}
