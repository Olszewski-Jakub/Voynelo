package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class JourneyItineraryEstimateTest {
    @Test
    fun `delayed final leg publishes estimated arrival and duration`() {
        val estimate =
            itineraryEstimate(
                startTime = "2026-12-18T08:00:00Z",
                legs =
                    listOf(
                        leg(mode = "BUS", freshness = "LIVE_OPERATOR", estimatedEndTime = "2026-12-18T08:17:00Z"),
                    ),
            )
        assertThat(estimate?.estimatedEndTime).isEqualTo("2026-12-18T08:17:00Z")
        assertThat(estimate?.estimatedDurationSeconds).isEqualTo(1020)
    }

    @Test
    fun `cancelled final leg stays without an estimate`() {
        val estimate =
            itineraryEstimate(
                startTime = "2026-12-19T09:00:00Z",
                legs =
                    listOf(
                        leg(mode = "BUS", freshness = "CANCELLED", estimatedEndTime = null),
                    ),
            )
        assertThat(estimate).isNull()
    }

    @Test
    fun `final walk does not inherit an earlier transit delay`() {
        val estimate =
            itineraryEstimate(
                startTime = "2026-12-18T08:00:00Z",
                legs =
                    listOf(
                        leg(mode = "BUS", freshness = "LIVE_OPERATOR", estimatedEndTime = "2026-12-18T08:17:00Z"),
                        leg(mode = "WALK", freshness = null, estimatedEndTime = null),
                    ),
            )
        assertThat(estimate).isNull()
    }

    private fun leg(
        mode: String,
        freshness: String?,
        estimatedEndTime: String?,
    ) = JourneyLegHttp(
        mode = mode,
        fromName = "Origin",
        toName = "Destination",
        durationSeconds = 60,
        freshness = freshness,
        estimatedEndTime = estimatedEndTime,
    )
}
