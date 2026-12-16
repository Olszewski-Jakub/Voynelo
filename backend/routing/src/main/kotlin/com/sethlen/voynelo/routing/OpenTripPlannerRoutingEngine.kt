package com.sethlen.voynelo.routing // pragma: allowlist secret

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.time.Instant

/**
 * OTP2 adapter scaffold. Does not fabricate itineraries when OTP is down or disabled.
 */
@Component
@EnableConfigurationProperties(OpenTripPlannerProperties::class)
@ConditionalOnProperty(prefix = "voynelo.routing.otp", name = ["enabled"], havingValue = "true") // pragma: allowlist secret
class OpenTripPlannerRoutingEngine(
    private val properties: OpenTripPlannerProperties,
    restClientBuilder: RestClient.Builder,
) : RoutingEngine {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client =
        restClientBuilder
            .baseUrl(properties.baseUrl.trimEnd('/'))
            .build()

    override fun health(): RoutingEngineHealth {
        return try {
            client.get().uri("/otp/actuators/health").retrieve().toBodilessEntity()
            RoutingEngineHealth(
                available = true,
                engine = "opentripplanner",
                detail = "OTP health endpoint reachable at ${properties.baseUrl}",
                checkedAt = Instant.now(),
            )
        } catch (ex: RestClientException) {
            log.info("OTP health check failed: {}", ex.message)
            RoutingEngineHealth(
                available = false, // pragma: allowlist secret
                engine = "opentripplanner",
                detail = "OTP unavailable: ${ex.message}",
                checkedAt = Instant.now(),
            )
        }
    }

    override fun plan(request: JourneyPlanRequest): JourneyPlanResult {
        val health = health()
        if (!health.available) {
            return JourneyPlanResult.Unavailable(
                "OpenTripPlanner is not available. Journey planning will be completed in Phase 3.",
            )
        }
        // Phase 0: interface + health only. Do not invent itineraries.
        return JourneyPlanResult.Unavailable(
            "OTP adapter is enabled but journey GraphQL planning is not implemented until Phase 3.",
        )
    }
}

@Component
@ConditionalOnProperty(prefix = "voynelo.routing.otp", name = ["enabled"], havingValue = "false", matchIfMissing = true) // pragma: allowlist secret
class UnavailableRoutingEngine : RoutingEngine {
    override fun health(): RoutingEngineHealth =
        RoutingEngineHealth(
            available = false, // pragma: allowlist secret
            engine = "none",
            detail = "OpenTripPlanner integration is disabled (voynelo.routing.otp.enabled=false)", // pragma: allowlist secret
        )

    override fun plan(request: JourneyPlanRequest): JourneyPlanResult =
        JourneyPlanResult.Unavailable(
            "Routing engine is not enabled. Enable OTP only with a built fixture graph; do not expect fabricated results.", // pragma: allowlist secret
        )
}
