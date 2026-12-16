package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.routing.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.routing.JourneyPlanResult // pragma: allowlist secret
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class JourneyPlanMetricsTest {
    @Test
    fun `records itineraries no_route and unavailable separately`() {
        val registry = SimpleMeterRegistry()
        val metrics = JourneyPlanMetrics(registry)

        metrics.record(JourneyPlanResult.Itineraries(listOf(JourneyItinerary(60, emptyList()))))
        metrics.record(JourneyPlanResult.NoRoute("none"))
        metrics.record(JourneyPlanResult.Unavailable("otp down"))
        metrics.record(JourneyPlanResult.Unavailable("otp down"))

        assertThat(registry.counter(OpsMetricsNames.JOURNEY_PLAN, "outcome", "itineraries").count()).isEqualTo(1.0)
        assertThat(registry.counter(OpsMetricsNames.JOURNEY_PLAN, "outcome", "no_route").count()).isEqualTo(1.0)
        assertThat(registry.counter(OpsMetricsNames.JOURNEY_PLAN, "outcome", "unavailable").count()).isEqualTo(2.0)
    }
}
