package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StructuredRequestLoggingFilterTest {
    @Test
    fun `sanitizePath strips query string to avoid credential leakage`() {
        assertThat(StructuredRequestLoggingFilter.sanitizePath("/v1/coverage?apiKey=secret-value"))
            .isEqualTo("/v1/coverage")
        assertThat(StructuredRequestLoggingFilter.sanitizePath("/v1/stops/nearby?lat=1&lon=2&token=abc"))
            .isEqualTo("/v1/stops/nearby")
        assertThat(StructuredRequestLoggingFilter.sanitizePath(null)).isEqualTo("/")
    }

    @Test
    fun `actuator noisy paths are not access-logged at info`() {
        assertThat(StructuredRequestLoggingFilter.shouldLog("/actuator/health")).isFalse() // pragma: allowlist secret
        assertThat(StructuredRequestLoggingFilter.shouldLog("/actuator/prometheus")).isFalse() // pragma: allowlist secret
        assertThat(StructuredRequestLoggingFilter.shouldLog("/v1/coverage")).isTrue()
    }
}
