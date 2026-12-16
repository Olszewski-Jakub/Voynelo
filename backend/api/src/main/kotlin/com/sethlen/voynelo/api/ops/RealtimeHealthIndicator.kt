package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.realtime.RealtimeFeedStore // pragma: allowlist secret
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.actuate.health.Health
import org.springframework.boot.actuate.health.HealthIndicator
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration

/**
 * Honest realtime adapter state. local-demo/local loads are not claimed as live NTA.
 * Never marks DOWN solely because live polling is disabled or no feeds are loaded.
 */
@Component("realtimeHealthIndicator")
class RealtimeHealthIndicator(
    private val store: RealtimeFeedStore,
    private val clock: Clock,
    @Value("\${voynelo.enable-live-polling:false}") // pragma: allowlist secret
    private val enableLivePolling: Boolean,
) : HealthIndicator {
    override fun health(): Health {
        val feeds = store.all()
        val now = clock.instant()
        val ages =
            feeds.mapNotNull { feed ->
                val source = feed.headerTimestamp ?: feed.receivedAt
                Duration.between(source, now).seconds.coerceAtLeast(0)
            }
        val maxAge = ages.maxOrNull()
        val freshnessSummary =
            feeds
                .groupingBy { it.freshness.name }
                .eachCount()

        return Health.up()
            .withDetail("adapter", "gtfs-realtime-local")
            .withDetail("livePollingEnabled", enableLivePolling)
            .withDetail("loadedFeeds", feeds.size)
            .withDetail("freshnessByState", freshnessSummary)
            .withDetail("maxFreshnessAgeSeconds", maxAge ?: -1L)
            .withDetail(
                "note",
                if (enableLivePolling) {
                    "Live polling flag is on — still obey provider quotas; this indicator does not start pollers"
                } else if (feeds.isEmpty()) {
                    "No local GTFS-RT feeds loaded; departures fall back to schedule"
                } else {
                    "Trusted local GTFS-RT observations loaded (not live NTA)"
                },
            )
            .build()
    }
}
