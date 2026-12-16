package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

data class FeedKey(
    val providerId: String,
    val feedId: String,
)

/**
 * In-memory store for locally loaded GTFS-RT observations.
 * Not a live poller cache — fixture / trusted-file loads only in Phase 2. // pragma: allowlist secret
 */
@Component
class RealtimeFeedStore {
    private val feeds = ConcurrentHashMap<FeedKey, ParsedRtFeed>()

    fun put(feed: ParsedRtFeed) {
        feeds[FeedKey(feed.providerId, feed.feedId)] = feed
    }

    fun get(
        providerId: String,
        feedId: String,
    ): ParsedRtFeed? = feeds[FeedKey(providerId, feedId)]

    fun all(): List<ParsedRtFeed> = feeds.values.toList()

    fun clear() {
        feeds.clear()
    }

    fun tripUpdateFeedsForStatic(
        providerId: String,
        staticFeedId: String,
    ): List<ParsedRtFeed> =
        feeds.values.filter {
            it.providerId == providerId &&
                it.staticFeedRef == staticFeedId &&
                (it.entityType == null || it.entityType.contains("trip", ignoreCase = true))
        }

    fun vehicleFeeds(providerId: String? = null): List<ParsedRtFeed> =
        feeds.values.filter {
            (providerId == null || it.providerId == providerId) &&
                (it.entityType == null || it.entityType.contains("vehicle", ignoreCase = true))
        }

    fun alertFeeds(providerId: String? = null): List<ParsedRtFeed> =
        feeds.values.filter {
            (providerId == null || it.providerId == providerId) &&
                (it.entityType == null || it.entityType.contains("alert", ignoreCase = true))
        }

    fun aggregateFreshness(feeds: List<ParsedRtFeed>): FreshnessState {
        if (feeds.isEmpty()) return FreshnessState.SCHEDULED
        if (feeds.any { it.freshness == FreshnessState.STALE }) return FreshnessState.STALE
        if (feeds.any { it.freshness == FreshnessState.UNKNOWN }) return FreshnessState.UNKNOWN
        if (feeds.any { it.freshness == FreshnessState.LIVE_OPERATOR }) return FreshnessState.LIVE_OPERATOR // pragma: allowlist secret
        return feeds.first().freshness
    }
}
