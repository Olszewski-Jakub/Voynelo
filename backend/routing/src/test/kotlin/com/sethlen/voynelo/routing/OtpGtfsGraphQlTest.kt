package com.sethlen.voynelo.routing // pragma: allowlist secret

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class OtpGtfsGraphQlTest {
    private val mapper = jacksonObjectMapper()

    @Test
    fun `plan request body embeds coordinates and Dublin-local date`() {
        val body =
            OtpGtfsGraphQl.planRequestBody(
                JourneyPlanRequest(
                    fromLat = 53.34440,
                    fromLon = -6.25970,
                    toLat = 53.34750,
                    toLon = -6.25000,
                    departAt = Instant.parse("2026-03-16T07:50:00Z"),
                ),
                mapper,
            )

        val root = mapper.readTree(body)
        val query = root.path("query").asText()
        assertThat(query).contains("53.3444")
        assertThat(query).contains("-6.2597")
        assertThat(query).contains("53.3475")
        assertThat(query).contains("-6.25")
        assertThat(query).contains("date: \"2026-03-16\"")
        assertThat(query).contains("time: \"07:50:00\"")
        assertThat(query).contains("stop { gtfsId }")
        assertThat(query).contains("trip { gtfsId }")
        assertThat(query).contains("legGeometry { points }")
        assertThat(query).contains("arriveBy: false") // pragma: allowlist secret
        assertThat(query).doesNotContain("fabricate")
    }

    @Test
    fun `parse maps real itinerary legs`() {
        val json =
            """
            {
              "data": {
                "plan": {
                  "itineraries": [
                    {
                      "start": "2026-12-19T09:00:00Z",
                      "end": "2026-12-19T09:15:00Z",
                      "duration": 900,
                      "numberOfTransfers": 0,
                      "legs": [
                        {
                          "mode": "WALK",
                          "startTime": 1797670800000,
                          "endTime": 1797670920000,
                          "duration": 120,
                          "from": {"name": "Origin", "stop": null},
                          "to": {"name": "Aurora College Green", "stop": {"gtfsId": "aurora:aurora:college-green"}},
                          "route": null
                        },
                        {
                          "mode": "BUS",
                          "startTime": 1797670920000,
                          "endTime": 1797671700000,
                          "duration": 780,
                          "from": {"name": "Aurora College Green", "stop": {"gtfsId": "aurora:aurora:college-green"}},
                          "to": {"name": "Aurora Harbour Terminal", "stop": {"gtfsId": "aurora:aurora:harbour"}},
                          "route": {"gtfsId": "aurora:aurora:bus1", "shortName": "B1"},
                          "trip": {"gtfsId": "aurora:aurora:bus1:sa:out"}
                        }
                      ]
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val result = OtpGtfsGraphQl.parsePlanResponse(json, mapper)
        assertThat(result).isInstanceOf(JourneyPlanResult.Itineraries::class.java)
        val itineraries = (result as JourneyPlanResult.Itineraries).itineraries
        assertThat(itineraries).hasSize(1)
        assertThat(itineraries[0].durationSeconds).isEqualTo(900)
        assertThat(itineraries[0].legs).hasSize(2)
        assertThat(itineraries[0].legs[0].mode).isEqualTo("WALK")
        assertThat(itineraries[0].legs[1].mode).isEqualTo("BUS")
        assertThat(itineraries[0].legs[1].fromName).isEqualTo("Aurora College Green")
        assertThat(itineraries[0].startTime).isEqualTo("2026-12-19T09:00:00Z")
        assertThat(itineraries[0].endTime).isEqualTo("2026-12-19T09:15:00Z")
        assertThat(itineraries[0].numberOfTransfers).isEqualTo(0)
        assertThat(itineraries[0].legs[1].routeShortName).isEqualTo("B1")
        assertThat(itineraries[0].legs[1].routeId).isEqualTo("aurora:aurora:bus1")
        assertThat(itineraries[0].legs[1].tripId).isEqualTo("aurora:aurora:bus1:sa:out")
        assertThat(itineraries[0].legs[0].tripId).isNull()
        assertThat(itineraries[0].legs[1].fromStopId).isEqualTo("aurora:aurora:college-green")
        assertThat(itineraries[0].legs[1].toStopId).isEqualTo("aurora:aurora:harbour")
        assertThat(itineraries[0].legs[0].fromStopId).isNull()
        assertThat(itineraries[0].legs[0].startTime).isEqualTo("2026-12-19T09:00:00Z")
        assertThat(itineraries[0].legs[1].endTime).isEqualTo("2026-12-19T09:15:00Z")
        assertThat(itineraries[0].legs[0].geometry).isEmpty()
        assertThat(itineraries[0].legs[1].geometry).isEmpty()
    }

    @Test
    fun `parse decodes OTP leg geometry and leaves missing geometry empty`() {
        val json =
            """
            {
              "data": {
                "plan": {
                  "itineraries": [
                    {
                      "start": "2026-12-19T09:00:00Z",
                      "end": "2026-12-19T09:12:00Z",
                      "duration": 720,
                      "numberOfTransfers": 0,
                      "legs": [
                        {
                          "mode": "WALK",
                          "startTime": 1797670800000,
                          "endTime": 1797671520000,
                          "duration": 720,
                          "from": {"name": "Origin", "stop": null},
                          "to": {"name": "Destination", "stop": null},
                          "route": null,
                          "legGeometry": {"points": "oyqdIbree@oF?{J??{^?w["}
                        },
                        {
                          "mode": "BUS",
                          "startTime": 1797671520000,
                          "endTime": 1797671700000,
                          "duration": 180,
                          "from": {"name": "Aurora College Green", "stop": {"gtfsId": "aurora:aurora:college-green"}},
                          "to": {"name": "Aurora Harbour Terminal", "stop": {"gtfsId": "aurora:aurora:harbour"}},
                          "route": {"gtfsId": "aurora:aurora:bus1", "shortName": "B1"},
                          "legGeometry": {"points": "???"}
                        }
                      ]
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val result = OtpGtfsGraphQl.parsePlanResponse(json, mapper)
        val legs = (result as JourneyPlanResult.Itineraries).itineraries[0].legs
        assertThat(legs[0].geometry).hasSize(5)
        assertThat(legs[0].geometry.first().lat).isEqualTo(53.3444)
        assertThat(legs[0].geometry.first().lon).isEqualTo(-6.2597)
        assertThat(legs[0].geometry.last().lat).isEqualTo(53.3475)
        assertThat(legs[0].geometryTruncated).isFalse() // pragma: allowlist secret
        assertThat(legs[1].geometry).isEmpty()
    }

    @Test
    fun `empty itineraries become NoRoute without fabrication`() {
        val json = """{"data":{"plan":{"itineraries":[]}}}"""
        val result = OtpGtfsGraphQl.parsePlanResponse(json, mapper)
        assertThat(result).isInstanceOf(JourneyPlanResult.NoRoute::class.java)
        assertThat((result as JourneyPlanResult.NoRoute).reason).contains("no itineraries")
    }

    @Test
    fun `graphql errors become Unavailable`() {
        val json = """{"errors":[{"message":"boom"}]}"""
        val result = OtpGtfsGraphQl.parsePlanResponse(json, mapper)
        assertThat(result).isInstanceOf(JourneyPlanResult.Unavailable::class.java)
        assertThat((result as JourneyPlanResult.Unavailable).reason).contains("boom")
    }
}
