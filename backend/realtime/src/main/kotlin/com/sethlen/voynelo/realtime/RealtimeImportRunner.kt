package com.sethlen.voynelo.realtime // pragma: allowlist secret

import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

/**
 * Loads trusted local GTFS-RT protobuf files after schedule import.
 * Never performs live HTTP polling.
 */
@Component
@Order(250)
class RealtimeImportRunner(
    private val properties: RealtimeImportRuntimeProperties,
    private val loader: RealtimeFeedLoader,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.enabled) {
            log.info("Realtime GTFS-RT import on startup disabled")
            return
        }
        if (properties.sources.isEmpty()) {
            log.info("No realtime GTFS-RT import sources configured")
            return
        }
        properties.sources.forEach { source ->
            try {
                loader.load(
                    RealtimeLoadRequest(
                        providerId = source.providerId,
                        feedId = source.feedId,
                        entityType = source.entityType,
                        staticFeedRef = source.staticFeedRef,
                        sourceUriOrPath = source.path,
                        maxAgeSeconds = source.maxAgeSeconds,
                    ),
                )
            } catch (ex: Exception) {
                log.error(
                    "Failed to load GTFS-RT for {}/{} from {}: {}",
                    source.providerId,
                    source.feedId,
                    source.path,
                    ex.message,
                    ex,
                )
                throw ex
            }
        }
    }
}

data class RealtimeImportRuntimeProperties(
    val enabled: Boolean,
    val sources: List<RealtimeImportSource>,
)

data class RealtimeImportSource(
    val providerId: String,
    val feedId: String,
    val path: String,
    val entityType: String? = null,
    val staticFeedRef: String? = null,
    val maxAgeSeconds: Int? = null,
)
