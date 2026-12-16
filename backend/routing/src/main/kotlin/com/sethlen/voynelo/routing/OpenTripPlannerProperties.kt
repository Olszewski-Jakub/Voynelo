package com.sethlen.voynelo.routing // pragma: allowlist secret

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "voynelo.routing.otp") // pragma: allowlist secret
data class OpenTripPlannerProperties(
    val enabled: Boolean = false // pragma: allowlist secret, // pragma: allowlist secret
    val baseUrl: String = "http://127.0.0.1:8081",
    val connectTimeoutMs: Long = 2_000,
    val readTimeoutMs: Long = 5_000,
)
