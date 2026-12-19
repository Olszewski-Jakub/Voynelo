package com.sethlen.voynelo.api.v1 // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.NearbyStopsResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleNotFoundException // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.StopDeparturesResponse // pragma: allowlist secret
import com.sethlen.voynelo.realtime.DeparturesMergeService // pragma: allowlist secret
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class NearbyDeparturesEnricherTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-19T16:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `attaches the next remaining departure and countdown`() {
        val merge = mockk<DeparturesMergeService>()
        every {
            merge.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                limit = 5,
                clock = clock,
            )
        } returns
            StopDeparturesResponse(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                stopName = "Aurora College Green",
                serviceDate = LocalDate.of(2026, 12, 19),
                timeZone = "UTC",
                freshness = "SCHEDULED",
                departures =
                    listOf(
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            routeLongName = "College Green City Loop",
                            headsign = "Harbour Night Owl (>24:00)",
                            departureTime = "23:45:00",
                            departureTimeSeconds = 23 * 3600 + 45 * 60,
                            arrivalTime = "23:42:00",
                            arrivalTimeSeconds = 23 * 3600 + 42 * 60,
                            stopSequence = 1,
                            serviceId = "aurora:overnight",
                            freshness = "SCHEDULED",
                            platformCode = "CG1",
                            color = "1F6FEB",
                            textColor = "FFFFFF",
                            agencyName = "Aurora Transit (SYNTHETIC DEMO)",
                            agencyUrl = "https://example.invalid/aurora",
                            agencyLang = "en",
                            tripShortName = "SYN-OWL",
                            dropOffType = 0,
                            directionId = 0,
                            wheelchairAccessible = 1,
                            bikesAllowed = 1,
                            serviceDays = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday"),
                            serviceStartDate = "2026-01-01",
                            serviceEndDate = "2026-12-31",
                            removedServiceDates = listOf("2026-03-28"),
                        ),
                    ),
            )

        val enriched = NearbyDeparturesEnricher(merge).enrich(nearby(), clock)
        val next = enriched.stops.single().nextDeparture
        assertThat(next).isNotNull
        assertThat(next!!.routeShortName).isEqualTo("B1")
        assertThat(next.departureTime).isEqualTo("23:45:00")
        assertThat(next.arrivalTime).isEqualTo("23:42:00")
        assertThat(next.arrivalTimeSeconds).isEqualTo(23 * 3600 + 42 * 60)
        assertThat(next.minutesUntil).isEqualTo(7 * 60 + 45)
        assertThat(next.freshness).isEqualTo("SCHEDULED")
        assertThat(next.serviceDate).isEqualTo("2026-12-19")
        assertThat(next.sourceTimestamp).isNull()
        assertThat(next.receivedAt).isNull()
        assertThat(next.platformCode).isEqualTo("CG1")
        assertThat(next.color).isEqualTo("1F6FEB")
        assertThat(next.textColor).isEqualTo("FFFFFF")
        assertThat(next.agencyName).isEqualTo("Aurora Transit (SYNTHETIC DEMO)")
        assertThat(next.agencyUrl).isEqualTo("https://example.invalid/aurora")
        assertThat(next.agencyLang).isEqualTo("en")
        assertThat(next.tripShortName).isEqualTo("SYN-OWL")
        assertThat(next.wheelchairAccessible).isEqualTo(1)
        assertThat(next.bikesAllowed).isEqualTo(1)
        assertThat(next.dropOffType).isEqualTo(0)
        assertThat(next.directionId).isEqualTo(0)
        assertThat(next.serviceDays).containsExactly("monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
        assertThat(next.serviceStartDate).isEqualTo("2026-01-01")
        assertThat(next.serviceEndDate).isEqualTo("2026-12-31")
        assertThat(next.addedServiceDates).isNull()
        assertThat(next.removedServiceDates).containsExactly("2026-03-28")
        assertThat(next.stopHeadsign).isNull()
    }

    @Test
    fun `cancelled soonest departure stays visible on nearby`() {
        val merge = mockk<DeparturesMergeService>()
        every { merge.stopDepartures(any(), any(), any(), any(), any()) } returns
            StopDeparturesResponse(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                stopName = "Aurora College Green",
                serviceDate = LocalDate.of(2026, 12, 19),
                timeZone = "UTC",
                freshness = "SCHEDULED",
                departures =
                    listOf(
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            routeLongName = "Loop",
                            headsign = "Harbour",
                            departureTime = "16:08:00",
                            departureTimeSeconds = 16 * 3600 + 8 * 60,
                            arrivalTime = "16:08:00",
                            arrivalTimeSeconds = 16 * 3600 + 8 * 60,
                            stopSequence = 1,
                            serviceId = "saturday",
                            freshness = "CANCELLED",
                            sourceTimestamp = Instant.parse("2024-12-16T16:00:00Z"),
                            receivedAt = Instant.parse("2024-12-16T16:00:30Z"),
                        ),
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            routeLongName = "Loop",
                            headsign = "Harbour Night Owl (>24:00)",
                            departureTime = "23:45:00",
                            departureTimeSeconds = 23 * 3600 + 45 * 60,
                            arrivalTime = "23:45:00",
                            arrivalTimeSeconds = 23 * 3600 + 45 * 60,
                            stopSequence = 1,
                            serviceId = "overnight",
                            freshness = "SCHEDULED",
                        ),
                    ),
            )

        val next = NearbyDeparturesEnricher(merge).enrich(nearby(), clock).stops.single().nextDeparture
        assertThat(next!!.tripId).endsWith("aurora:bus1:sa:out")
        assertThat(next.freshness).isEqualTo("CANCELLED")
        assertThat(next.departureTime).isEqualTo("16:08:00")
        assertThat(next.sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(next.receivedAt).isEqualTo(Instant.parse("2024-12-16T16:00:30Z"))
    }

    @Test
    fun `missing stop board leaves next departure null`() {
        val merge = mockk<DeparturesMergeService>()
        every { merge.stopDepartures(any(), any(), any(), any(), any()) } throws
            ScheduleNotFoundException("missing")

        val enriched = NearbyDeparturesEnricher(merge).enrich(nearby(), clock)
        assertThat(enriched.stops.single().nextDeparture).isNull()
    }

    @Test
    fun `previous overnight departure stays visible after midnight`() {
        val merge = mockk<DeparturesMergeService>()
        val afterMidnight = Clock.fixed(Instant.parse("2026-12-20T00:30:00Z"), ZoneOffset.UTC)
        every {
            merge.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:harbour",
                limit = 5,
                clock = afterMidnight,
            )
        } returns
            harbourOwlBoard().copy(
                serviceDate = LocalDate.of(2026, 12, 20),
                departures =
                    harbourOwlBoard().departures.map {
                        it.copy(serviceDate = LocalDate.of(2026, 12, 19))
                    },
            )

        val next =
            NearbyDeparturesEnricher(merge)
                .enrich(
                    NearbyStopsResponse(
                        lat = 53.35,
                        lon = -6.26,
                        radiusM = 800,
                        stops =
                            listOf(
                                NearbyStop(
                                    id = "xx-aurora.transit/schedules/aurora:harbour",
                                    externalId = "aurora:harbour",
                                    name = "Aurora Harbour Terminal",
                                    lat = 53.35,
                                    lon = -6.26,
                                    distanceM = 10.0,
                                    providerId = "xx-aurora.transit",
                                    feedId = "schedules",
                                    timeZone = "UTC",
                                ),
                            ),
                    ),
                    afterMidnight,
                ).stops
                .single()
                .nextDeparture
        assertThat(next!!.departureTime).isEqualTo("25:15:00")
        assertThat(next.serviceDate).isEqualTo("2026-12-19")
        assertThat(next.minutesUntil).isEqualTo(45)
    }

    @Test
    fun `overnight GTFS seconds stay on the service date`() {
        val merge = mockk<DeparturesMergeService>()
        every { merge.stopDepartures(any(), any(), any(), any(), any()) } returns
            harbourOwlBoard()

        val next =
            NearbyDeparturesEnricher(merge)
                .enrich(
                    NearbyStopsResponse(
                        lat = 53.35,
                        lon = -6.26,
                        radiusM = 800,
                        stops =
                            listOf(
                                NearbyStop(
                                    id = "xx-aurora.transit/schedules/aurora:harbour",
                                    externalId = "aurora:harbour",
                                    name = "Aurora Harbour Terminal",
                                    lat = 53.35,
                                    lon = -6.26,
                                    distanceM = 10.0,
                                    providerId = "xx-aurora.transit",
                                    feedId = "schedules",
                                    timeZone = "UTC",
                                ),
                            ),
                    ),
                    clock,
                ).stops
                .single()
                .nextDeparture
        assertThat(next!!.departureTime).isEqualTo("25:15:00")
        assertThat(next.minutesUntil).isEqualTo(9 * 60 + 15)
        assertThat(next.platformCode).isNull()
    }

    private fun nearby() =
        NearbyStopsResponse(
            lat = 53.34440,
            lon = -6.25970,
            radiusM = 800,
            stops =
                listOf(
                    NearbyStop(
                        id = "xx-aurora.transit/schedules/aurora:college-green",
                        externalId = "aurora:college-green",
                        name = "Aurora College Green",
                        lat = 53.34440,
                        lon = -6.25970,
                        distanceM = 0.0,
                        providerId = "xx-aurora.transit",
                        feedId = "schedules",
                        timeZone = "UTC",
                    ),
                ),
        )

    private fun harbourOwlBoard() =
        StopDeparturesResponse(
            stopId = "xx-aurora.transit/schedules/aurora:harbour",
            stopName = "Aurora Harbour Terminal",
            serviceDate = LocalDate.of(2026, 12, 19),
            timeZone = "UTC",
            freshness = "SCHEDULED",
            departures =
                listOf(
                    ScheduledDeparture(
                        tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                        routeId = "xx-aurora.transit/schedules/aurora:bus1",
                        routeShortName = "B1",
                        routeLongName = null,
                        headsign = "Harbour Night Owl (>24:00)",
                        departureTime = "25:15:00",
                        departureTimeSeconds = 25 * 3600 + 15 * 60,
                        arrivalTime = "25:15:00",
                        arrivalTimeSeconds = 25 * 3600 + 15 * 60,
                        stopSequence = 4,
                        serviceId = "aurora:overnight",
                    ),
                ),
        )
}
