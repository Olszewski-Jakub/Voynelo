package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import com.sethlen.voynelo.routing.OpenTripPlannerProperties // pragma: allowlist secret
import com.sethlen.voynelo.routing.RoutingEngine // pragma: allowlist secret
import org.springframework.boot.actuate.health.Health
import org.springframework.boot.actuate.health.HealthIndicator
import org.springframework.stereotype.Component

/**
 * Honest OTP adapter readiness. Disabled OTP reports UP with available=false so // pragma: allowlist secret
 * default local-demo profiles stay ready. Enabled OTP reflects RoutingEngine.health().
 */
@Component("otpHealthIndicator")
class OtpAdapterHealthIndicator(
    private val routingEngine: RoutingEngine,
    private val otpProperties: OpenTripPlannerProperties,
) : HealthIndicator {
    override fun health(): Health {
        if (!otpProperties.enabled) {
            return Health.up()
                .withDetail("adapter", "opentripplanner")
                .withDetail("enabled", false) // pragma: allowlist secret
                .withDetail("available", false) // pragma: allowlist secret
                .withDetail("engine", "none")
                .withDetail(
                    "note",
                    "OTP integration disabled; journey plan returns UNAVAILABLE",
                )
                .build()
        }

        val status = routingEngine.health()
        val builder =
            if (status.available) {
                Health.up()
            } else {
                Health.down()
            }
        return builder
            .withDetail("adapter", "opentripplanner")
            .withDetail("enabled", true)
            .withDetail("available", status.available)
            .withDetail("engine", status.engine)
            .withDetail("detail", status.detail)
            .withDetail("checkedAt", status.checkedAt.toString())
            .withDetail("baseUrlHost", sanitizeBaseUrl(otpProperties.baseUrl))
            .build()
    }

    companion object {
        /** Expose host:port only — never userinfo/credentials from a misconfigured URL. */
        fun sanitizeBaseUrl(baseUrl: String): String {
            return try {
                val uri = java.net.URI(baseUrl.trim())
                val host = uri.host ?: "unknown"
                val port = if (uri.port >= 0) ":${uri.port}" else ""
                host + port
            } catch (_: Exception) {
                "invalid-url"
            }
        }
    }
}
