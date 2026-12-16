package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.routing.JourneyPlanResult // pragma: allowlist secret
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.stereotype.Component

/**
 * Lightweight Micrometer counters for journey plan outcomes.
 */
@Component
class JourneyPlanMetrics(
    meterRegistry: MeterRegistry,
) {
    private val itineraries: Counter =
        Counter.builder(OpsMetricsNames.JOURNEY_PLAN)
            .description("Journey plan outcomes")
            .tag("outcome", "itineraries")
            .register(meterRegistry)

    private val noRoute: Counter =
        Counter.builder(OpsMetricsNames.JOURNEY_PLAN)
            .description("Journey plan outcomes")
            .tag("outcome", "no_route")
            .register(meterRegistry)

    private val unavailable: Counter =
        Counter.builder(OpsMetricsNames.JOURNEY_PLAN)
            .description("Journey plan outcomes")
            .tag("outcome", "unavailable")
            .register(meterRegistry)

    fun record(result: JourneyPlanResult) {
        when (result) {
            is JourneyPlanResult.Itineraries -> itineraries.increment()
            is JourneyPlanResult.NoRoute -> noRoute.increment()
            is JourneyPlanResult.Unavailable -> unavailable.increment()
        }
    }
}
