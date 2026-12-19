package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.routing.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.routing.JourneyPlanResult // pragma: allowlist secret
import com.sethlen.voynelo.routing.OpenTripPlannerProperties // pragma: allowlist secret
import com.sethlen.voynelo.routing.RoutingEngine // pragma: allowlist secret
import com.sethlen.voynelo.routing.RoutingEngineHealth // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.actuate.health.Status

class OtpAdapterHealthIndicatorTest {
    @Test
    fun `disabled otp stays up with available false`() { // pragma: allowlist secret
        val indicator =
            OtpAdapterHealthIndicator(
                routingEngine = UnavailableEngine,
                otpProperties = OpenTripPlannerProperties(enabled = false), // pragma: allowlist secret
            )
        val health = indicator.health()
        assertThat(health.status).isEqualTo(Status.UP)
        assertThat(health.details["available"]).isEqualTo(false) // pragma: allowlist secret
        assertThat(health.details["enabled"]).isEqualTo(false) // pragma: allowlist secret
    }

    @Test
    fun `enabled unreachable otp is down`() {
        val indicator =
            OtpAdapterHealthIndicator(
                routingEngine = UnavailableEngine,
                otpProperties = OpenTripPlannerProperties(enabled = true, baseUrl = "http://127.0.0.1:18081"), // pragma: allowlist secret
            )
        val health = indicator.health()
        assertThat(health.status).isEqualTo(Status.DOWN)
        assertThat(health.details["available"]).isEqualTo(false) // pragma: allowlist secret
        assertThat(health.details["baseUrlHost"]).isEqualTo("127.0.0.1:18081") // pragma: allowlist secret
    }

    @Test
    fun `sanitizeBaseUrl drops userinfo`() {
        assertThat(OtpAdapterHealthIndicator.sanitizeBaseUrl("http://user:pass@otp.local:8081/otp"))
            .isEqualTo("otp.local:8081")
    }

    private object UnavailableEngine : RoutingEngine {
        override fun health(): RoutingEngineHealth =
            RoutingEngineHealth(available = false, engine = "opentripplanner", detail = "down") // pragma: allowlist secret

        override fun plan(request: JourneyPlanRequest): JourneyPlanResult =
            JourneyPlanResult.Unavailable("down")
    }
}
