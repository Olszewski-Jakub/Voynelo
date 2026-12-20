package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.JourneyDisruptionMatch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyLeg // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlert // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JourneyDisruptionMatchTest {
    private val harbourAlert =
        ServiceAlert(
            entityId = "aurora:alert:harbour-works",
            headerText = "Harbour works",
            routeIds = listOf("xx-aurora.transit/schedules/aurora:bus1"),
            stopIds = listOf("xx-aurora.transit/schedules/aurora:harbour"),
            freshness = "LIVE_OPERATOR",
        )

    @Test
    fun matchesOtpGraphIdsToCanonicalAlertIds() {
        val legs =
            listOf(
                JourneyLeg(
                    mode = "BUS",
                    fromName = "Aurora College Green",
                    toName = "Aurora Harbour Terminal",
                    durationSeconds = 840,
                    routeShortName = "B1",
                    routeId = "aurora:aurora:bus1",
                    fromStopId = "aurora:aurora:college-green",
                    toStopId = "aurora:aurora:harbour",
                ),
            )
        val matched = JourneyDisruptionMatch.matchingAlerts(listOf(harbourAlert), legs)
        assertEquals(listOf("aurora:alert:harbour-works"), matched.map { it.entityId })
    }

    @Test
    fun selectedStopIdsMatchWhenWalkLegsHaveNoStops() {
        val legs =
            listOf(
                JourneyLeg(
                    mode = "WALK",
                    fromName = "Origin",
                    toName = "Destination",
                    durationSeconds = 736,
                ),
            )
        val matched =
            JourneyDisruptionMatch.matchingAlerts(
                listOf(harbourAlert),
                legs,
                extraStopIds = listOf("xx-aurora.transit/schedules/aurora:harbour"),
            )
        assertEquals(1, matched.size)
    }

    @Test
    fun missingIdsDoNotInventAMatch() {
        val legs =
            listOf(
                JourneyLeg(
                    mode = "WALK",
                    fromName = "Origin",
                    toName = "Destination",
                    durationSeconds = 100,
                ),
            )
        assertTrue(JourneyDisruptionMatch.matchingAlerts(listOf(harbourAlert), legs).isEmpty())
    }
}
