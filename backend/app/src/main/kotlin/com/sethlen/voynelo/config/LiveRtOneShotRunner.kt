package com.sethlen.voynelo.config // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.realtime.LiveRtHttpFetcher // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RealtimeFeedLoader // pragma: allowlist secret
import com.sethlen.voynelo.realtime.RealtimeLoadRequest // pragma: allowlist secret
import com.sethlen.voynelo.registry.ProviderRegistry // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

/**
 * Opt-in one-shot HTTPS GTFS-RT import into the in-memory store. // pragma: allowlist secret
 * // pragma: allowlist secret
 * Requires all of: // pragma: allowlist secret
 * - voynelo.enable-live-polling=true // pragma: allowlist secret
 * - voynelo.realtime.live-one-shot=true // pragma: allowlist secret
 * - NTA_API_KEY in the process environment (for feeds declaring that secretEnv) // pragma: allowlist secret
 * // pragma: allowlist secret
 * Does not flip registry enabledInLiveMode, does not start a continuous poller, // pragma: allowlist secret
 * and skips cleanly (log only) when credentials are missing. // pragma: allowlist secret
 */ // pragma: allowlist secret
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
        if (!properties.realtime.liveOneShot) {
            return
        }
        if (!properties.enableLivePolling) { // pragma: allowlist secret
            log.warn(
                "Live one-shot requested but enable-live-polling is false — skipping HTTPS fetch", // pragma: allowlist secret
            )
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
                            LiveTarget(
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

        targets.forEach { target ->
            val apiKey =
                target.secretEnv
                    ?.takeIf { it.isNotBlank() }
                    ?.let { envName -> System.getenv(envName)?.trim().orEmpty() }
                    .orEmpty()
            if (!target.secretEnv.isNullOrBlank() && apiKey.isEmpty()) {
                log.warn(
                    "Live one-shot NOT RUN for {}/{} — env {} unset",
                    target.providerId,
                    target.feedId,
                    target.secretEnv,
                )
                return@forEach
            }
            try {
                val result =
                    fetcher.fetch(
                        url = target.url,
                        apiKey = apiKey.ifEmpty { null },
                        apiKeyHeader = target.authHeader,
                    )
                if (result.statusCode !in 200..299) {
                    log.error(
                        "Live one-shot HTTP {} for {}/{}",
                        result.statusCode,
                        target.providerId,
                        target.feedId,
                    )
                    return@forEach
                }
                loader.loadBytes(
                    request =
                        RealtimeLoadRequest(
                            providerId = target.providerId,
                            feedId = target.feedId,
                            entityType = target.entityType,
                            staticFeedRef = target.staticFeedRef,
                            sourceUriOrPath = target.url,
                            maxAgeSeconds = target.maxAgeSeconds,
                        ),
                    bytes = result.bytes,
                    sourceUri = result.url,
                )
            } catch (ex: Exception) {
                log.error(
                    "Live one-shot failed for {}/{}: {}",
                    target.providerId,
                    target.feedId,
                    ex.message,
                    ex,
                )
            }
        }
    }

    private data class LiveTarget(
        val providerId: String,
        val feedId: String,
        val url: String,
        val entityType: String?,
        val staticFeedRef: String?,
        val maxAgeSeconds: Int?,
        val secretEnv: String?,
        val authHeader: String?,
    )
}
