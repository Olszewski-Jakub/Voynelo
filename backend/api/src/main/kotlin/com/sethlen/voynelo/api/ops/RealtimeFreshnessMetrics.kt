package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.realtime.RealtimeFeedStore // pragma: allowlist secret
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration

/**
 * Gauges for loaded RT feed count and max freshness age (seconds since source timestamp).
 */
@Component
class RealtimeFreshnessMetrics(
    private val store: RealtimeFeedStore,
    private val clock: Clock,
    meterRegistry: MeterRegistry,
) {
    init {
        meterRegistry.gauge(OpsMetricsNames.RT_FEEDS_LOADED, this) { metrics ->
            metrics.store.all().size.toDouble()
        }
        meterRegistry.gauge(OpsMetricsNames.RT_FRESHNESS_AGE_SECONDS, this) { metrics ->
            val feeds = metrics.store.all()
            if (feeds.isEmpty()) {
                0.0
            } else {
                val now = metrics.clock.instant()
                feeds.maxOf { feed ->
                    val source = feed.headerTimestamp ?: feed.receivedAt
                    Duration.between(source, now).seconds.coerceAtLeast(0).toDouble()
                }
            }
        }
    }
}
