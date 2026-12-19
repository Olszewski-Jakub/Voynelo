package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.JourneyIntermediateStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyItinerary // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyLeg // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.journeyStopMarkers // pragma: allowlist secret
import org.junit.Assert.assertEquals // pragma: allowlist secret
import org.junit.Assert.assertNull // pragma: allowlist secret
import org.junit.Test // pragma: allowlist secret

class JourneyItineraryMapModelTest {
    @Test
    fun markersKeepCanonicalIdsAndOmitMissingCoordinates() {
        val itinerary =
            JourneyItinerary(
                durationSeconds = 600,
                startTime = "2026-12-19T09:00:00Z",
                legs =
                    listOf(
                        JourneyLeg(
                            mode = "WALK",
                            durationSeconds = 120,
                            fromName = "Origin",
                            toName = "Aurora College Green",
                            fromStopId = "walk-origin",
                            toStopId = "aurora:aurora:college-green",
                        ),
                        JourneyLeg(
                            mode = "BUS",
                            durationSeconds = 480,
                            fromName = "Aurora College Green",
                            toName = "Aurora Harbour Terminal",
                            fromStopId = "aurora:aurora:college-green",
                            toStopId = "aurora:aurora:harbour",
                            fromCanonicalStopId = "xx-aurora.transit/schedules/aurora:college-green",
                            toCanonicalStopId = "xx-aurora.transit/schedules/aurora:harbour",
                            fromLat = 53.3444,
                            fromLon = -6.2597,
                            toLat = 53.3475,
                            toLon = -6.25,
                            serviceDate = "2026-12-19",
                            intermediateStops =
                                listOf(
                                    JourneyIntermediateStop(
                                        id = "xx-aurora.transit/schedules/aurora:trinity",
                                        name = "Aurora Trinity Gate",
                                        stopSequence = 2,
                                        lat = 53.3439,
                                        lon = -6.2546,
                                    ),
                                    JourneyIntermediateStop(
                                        id = "xx-aurora.transit/schedules/aurora:missing",
                                        name = "Missing coordinates",
                                        stopSequence = 3,
                                    ),
                                ),
                        ),
                        JourneyLeg(
                            mode = "BUS",
                            durationSeconds = 60,
                            fromName = "Unmatched stop",
                            fromStopId = "aurora:aurora:unmatched",
                            fromLat = 53.3400,
                            fromLon = -6.2600,
                            startTime = "2026-12-19T09:20:00Z",
                            timeZone = "Europe/Dublin",
                        ),
                    ),
            )

        val markers = journeyStopMarkers(itinerary)

        assertEquals(
            listOf(
                "xx-aurora.transit/schedules/aurora:college-green",
                "xx-aurora.transit/schedules/aurora:trinity",
                "xx-aurora.transit/schedules/aurora:harbour",
                "Unmatched stop-53.34--6.26",
            ),
            markers.map { it.key },
        )
        assertEquals("xx-aurora.transit/schedules/aurora:college-green", markers[0].stopId)
        assertEquals("2026-12-19", markers[0].serviceDate)
        assertEquals("xx-aurora.transit/schedules/aurora:trinity", markers[1].stopId)
        assertNull(markers[3].stopId)
        assertEquals("2026-12-19", markers[3].serviceDate)
    }
}
