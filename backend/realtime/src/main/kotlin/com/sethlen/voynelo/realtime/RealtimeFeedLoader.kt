package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.VehicleHistoryRecorder // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Clock

data class RealtimeLoadRequest(
    val providerId: String,
    val feedId: String,
    val entityType: String?,
    val staticFeedRef: String?,
    val sourceUriOrPath: String,
    val maxAgeSeconds: Int?,
)

@Service
class RealtimeFeedLoader(
    private val source: TrustedRtFeedSource,
    private val parser: GtfsRtFeedParser,
    private val store: RealtimeFeedStore,
    private val reporter: FeedImportStatusReporter,
    private val clock: Clock,
    private val vehicleHistory: VehicleHistoryRecorder,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun load(request: RealtimeLoadRequest): ParsedRtFeed {
        reporter.recordStarted(request.providerId, request.feedId)
        val receivedAt = clock.instant()
        return try {
            val (path, bytes) = source.readBytes(request.sourceUriOrPath)
            val parsed =
                parser.parse(
                    bytes = bytes,
                    providerId = request.providerId,
                    feedId = request.feedId,
                    entityType = request.entityType,
                    staticFeedRef = request.staticFeedRef,
                    sourceUri = path.toUri().toString(),
                    maxAgeSeconds = request.maxAgeSeconds,
                    receivedAt = receivedAt,
                )
            store.put(parsed)
            vehicleHistory.record(parsed.toHistorySamples())
            reporter.recordSucceeded(
                providerId = request.providerId,
                feedId = request.feedId,
                sourceTimestamp = parsed.headerTimestamp,
                receivedAt = receivedAt,
            )
            log.info(
                "Loaded GTFS-RT {}/{} freshness={} headerTs={} tripUpdates={} vehicles={} alerts={}",
                request.providerId,
                request.feedId,
                parsed.freshness,
                parsed.headerTimestamp,
                parsed.tripUpdates.size,
                parsed.vehicles.size,
                parsed.alerts.size,
            )
            parsed
        } catch (ex: Exception) {
            reporter.recordFailed(
                providerId = request.providerId,
                feedId = request.feedId,
                errorMessage = ex.message ?: ex.javaClass.simpleName,
                receivedAt = receivedAt,
            )
            throw ex
        }
    }

    fun loadAll(requests: List<RealtimeLoadRequest>): List<ParsedRtFeed> = requests.map { load(it) }

    /**
     * Parse and store already-fetched bytes (e.g. opt-in live one-shot).
     * [sourceUri] is recorded for provenance — must not invent GPS or freshness.
     */
    fun loadBytes(
        request: RealtimeLoadRequest,
        bytes: ByteArray,
        sourceUri: String,
    ): ParsedRtFeed {
        reporter.recordStarted(request.providerId, request.feedId)
        val receivedAt = clock.instant()
        return try {
            val parsed =
                parser.parse(
                    bytes = bytes,
                    providerId = request.providerId,
                    feedId = request.feedId,
                    entityType = request.entityType,
                    staticFeedRef = request.staticFeedRef,
                    sourceUri = sourceUri,
                    maxAgeSeconds = request.maxAgeSeconds,
                    receivedAt = receivedAt,
                )
            store.put(parsed)
            vehicleHistory.record(parsed.toHistorySamples())
            reporter.recordSucceeded(
                providerId = request.providerId,
                feedId = request.feedId,
                sourceTimestamp = parsed.headerTimestamp,
                receivedAt = receivedAt,
            )
            log.info(
                "Loaded GTFS-RT bytes {}/{} freshness={} headerTs={} tripUpdates={} vehicles={} alerts={} source={}",
                request.providerId,
                request.feedId,
                parsed.freshness,
                parsed.headerTimestamp,
                parsed.tripUpdates.size,
                parsed.vehicles.size,
                parsed.alerts.size,
                sourceUri,
            )
            parsed
        } catch (ex: Exception) {
            reporter.recordFailed(
                providerId = request.providerId,
                feedId = request.feedId,
                errorMessage = ex.message ?: ex.javaClass.simpleName,
                receivedAt = receivedAt,
            )
            throw ex
        }
    }
}
