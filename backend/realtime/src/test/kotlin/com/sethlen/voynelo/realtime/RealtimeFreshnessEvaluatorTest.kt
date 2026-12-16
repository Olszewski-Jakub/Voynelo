package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RealtimeFreshnessEvaluatorTest {
    private val now = Instant.parse("2024-12-16T16:00:30Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    @Test
    fun `fresh within max age is LIVE_OPERATOR`() { // pragma: allowlist secret
        val header = Instant.parse("2024-12-16T16:00:00Z")
        assertThat(RealtimeFreshnessEvaluator.evaluate(header, 120, clock))
            .isEqualTo(FreshnessState.LIVE_OPERATOR) // pragma: allowlist secret
    }

    @Test
    fun `older than max age is STALE`() {
        val header = Instant.parse("2024-12-15T16:00:00Z")
        assertThat(RealtimeFreshnessEvaluator.evaluate(header, 120, clock))
            .isEqualTo(FreshnessState.STALE)
    }

    @Test
    fun `missing header is UNKNOWN`() {
        assertThat(RealtimeFreshnessEvaluator.evaluate(null, 120, clock))
            .isEqualTo(FreshnessState.UNKNOWN)
    }
}
