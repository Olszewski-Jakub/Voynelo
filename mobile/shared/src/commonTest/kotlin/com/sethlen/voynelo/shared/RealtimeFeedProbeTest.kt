package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.DisruptionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RealtimeFeedProbe // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertFalse // pragma: allowlist secret
import kotlin.test.assertTrue

class RealtimeFeedProbeTest {
    @Test
    fun `unloaded feed is unknown with no source timestamp and missing-feed note`() {
        val response =
            VehiclePositionsResponse(
                providerId = "ie.nta",
                feedId = "vehicle-positions",
                freshness = "UNKNOWN",
                notes =
                    listOf(
                        "No GTFS-RT vehicle-positions feed loaded for this provider/feed.",
                        "Live NTA polling is disabled; synthetic local packs only.",
                    ),
            )
        assertTrue(RealtimeFeedProbe.isUnloaded(response))
    }

    @Test
    fun `loaded empty feed is not treated as missing`() {
        val response =
            VehiclePositionsResponse(
                providerId = "ie.nta",
                feedId = "vehicle-positions",
                freshness = "LIVE_OPERATOR",
                sourceTimestamp = "2026-03-16T12:00:00Z",
                vehicles = emptyList(),
                notes = listOf("Positions come from trusted local GTFS-RT protobuf only; live coverage is not claimed."),
            )
        assertFalse(RealtimeFeedProbe.isUnloaded(response)) // pragma: allowlist secret
    }

    @Test
    fun `unloaded disruptions stay unavailable rather than all-clear`() {
        val response =
            DisruptionsResponse(
                freshness = "UNKNOWN",
                notes = listOf("No GTFS-RT service-alerts feed loaded. Disruptions are unavailable, not all-clear."),
            )
        assertTrue(RealtimeFeedProbe.isUnloaded(response))
    }
}
