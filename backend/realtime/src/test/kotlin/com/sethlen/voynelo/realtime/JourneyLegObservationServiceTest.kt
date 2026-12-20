package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripStopTime // pragma: allowlist secret
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class JourneyLegObservationServiceTest {
    private val schedule = mockk<ScheduleQueryService>()
    private val merge = mockk<TripDetailMergeService>()
    private val service = JourneyLegObservationService(schedule, merge)

    @Test
    fun `cancelled saturday trip marks the planner leg`() {
        val tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out"
        every { schedule.tripById(tripId, null) } returns trip(serviceDate = LocalDate.parse("2026-12-19"), freshness = "SCHEDULED")
        every { merge.tripById(tripId, LocalDate.parse("2026-12-19")) } returns
            trip(
                serviceDate = LocalDate.parse("2026-12-19"),
                freshness = "CANCELLED",
                operates = true,
                sourceTimestamp = Instant.parse("2024-12-16T16:00:00Z"),
                receivedAt = Instant.parse("2024-12-16T16:00:30Z"),
                provenance = "gtfs-rt-trip-update",
                serviceDays = listOf("saturday"),
                serviceStartDate = "2026-01-01",
                serviceEndDate = "2026-12-31",
                removedServiceDates = listOf("2026-03-28"),
                stops =
                    listOf(
                        stop("aurora:college-green", 1, delay = null, estimatedDeparture = null, platformCode = "CG1", stopCode = "SYN-CG", pickupType = 0, dropOffType = 1, timepoint = 0, translatedStopName = "Coláiste Aurora (SYNTHETIC)", arrivalTime = "09:00:00", departureTime = "09:00:00", plannedArrivalAt = Instant.parse("2026-12-19T09:00:00Z"), plannedDepartureAt = Instant.parse("2026-12-19T09:00:00Z"), lat = 53.3444, lon = -6.2597),
                        stop("aurora:trinity", 2, delay = null, translatedStopName = "Geata na Tríonóide Aurora (SYNTHETIC)", stopHeadsign = "Harbour via Trinity (SYNTHETIC STOP)", arrivalTime = "09:06:00", departureTime = "09:06:00", stopCode = "SYN-TRINITY", pickupType = 0, dropOffType = 0, timepoint = 1, plannedArrivalAt = Instant.parse("2026-12-19T09:06:00Z"), plannedDepartureAt = Instant.parse("2026-12-19T09:06:00Z"), lat = 53.3439, lon = -6.2546, freshness = "CANCELLED", provenance = "gtfs-rt-trip-update", sourceTimestamp = Instant.parse("2024-12-16T16:00:00Z"), receivedAt = Instant.parse("2024-12-16T16:00:30Z")),
                        stop("aurora:harbour", 3, delay = null, estimatedArrival = null, stopCode = "SYN-HARBOUR", pickupType = 0, dropOffType = 0, timepoint = 1, translatedStopName = "Críochfort Cuain Aurora (SYNTHETIC)", stopHeadsign = "Harbour via Trinity (SYNTHETIC STOP)", arrivalTime = "09:12:00", departureTime = "09:14:00", plannedArrivalAt = Instant.parse("2026-12-19T09:12:00Z"), plannedDepartureAt = Instant.parse("2026-12-19T09:14:00Z"), lat = 53.3475, lon = -6.25),
                    ),
            )

        val observation =
            service.observe(
                canonicalTripId = tripId,
                startTime = "2026-12-19T09:00:00Z",
                fromStopId = "aurora:aurora:college-green",
                toStopId = "aurora:aurora:harbour",
            )

        assertThat(observation?.freshness).isEqualTo("CANCELLED")
        assertThat(observation?.serviceDate).isEqualTo("2026-12-19")
        assertThat(observation?.delaySeconds).isNull()
        assertThat(observation?.estimatedStartTime).isNull()
        assertThat(observation?.sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(observation?.receivedAt).isEqualTo(Instant.parse("2024-12-16T16:00:30Z"))
        assertThat(observation?.fromPlatformCode).isEqualTo("CG1")
        assertThat(observation?.toPlatformCode).isNull()
        assertThat(observation?.fromStopCode).isEqualTo("SYN-CG")
        assertThat(observation?.toStopCode).isEqualTo("SYN-HARBOUR")
        assertThat(observation?.fromLat).isEqualTo(53.3444)
        assertThat(observation?.fromLon).isEqualTo(-6.2597)
        assertThat(observation?.toLat).isEqualTo(53.3475)
        assertThat(observation?.toLon).isEqualTo(-6.25)
        assertThat(observation?.fromCanonicalStopId).isEqualTo("xx-aurora.transit/schedules/aurora:college-green")
        assertThat(observation?.toCanonicalStopId).isEqualTo("xx-aurora.transit/schedules/aurora:harbour")
        assertThat(observation?.canonicalRouteId).isEqualTo("xx-aurora.transit/schedules/aurora:bus1")
        assertThat(observation?.routeExternalId).isEqualTo("aurora:bus1")
        assertThat(observation?.providerId).isEqualTo("xx-aurora.transit")
        assertThat(observation?.feedId).isEqualTo("schedules")
        assertThat(observation?.fromStopHeadsign).isNull()
        assertThat(observation?.toStopHeadsign).isEqualTo("Harbour via Trinity (SYNTHETIC STOP)")
        assertThat(observation?.fromArrivalTime).isEqualTo("09:00:00")
        assertThat(observation?.fromDepartureTime).isEqualTo("09:00:00")
        assertThat(observation?.toArrivalTime).isEqualTo("09:12:00")
        assertThat(observation?.toDepartureTime).isEqualTo("09:14:00")
        assertThat(observation?.fromPlannedArrivalAt).isEqualTo(Instant.parse("2026-12-19T09:00:00Z"))
        assertThat(observation?.fromPlannedDepartureAt).isEqualTo(Instant.parse("2026-12-19T09:00:00Z"))
        assertThat(observation?.toPlannedArrivalAt).isEqualTo(Instant.parse("2026-12-19T09:12:00Z"))
        assertThat(observation?.toPlannedDepartureAt).isEqualTo(Instant.parse("2026-12-19T09:14:00Z"))
        assertThat(observation?.fromTranslatedStopName).isEqualTo("Coláiste Aurora (SYNTHETIC)")
        assertThat(observation?.toTranslatedStopName).isEqualTo("Críochfort Cuain Aurora (SYNTHETIC)")
        assertThat(observation?.headsign).isEqualTo("Harbour")
        assertThat(observation?.routeLongName).isEqualTo("Harbour")
        assertThat(observation?.provenance).isEqualTo("gtfs-rt-trip-update")
        assertThat(observation?.timeZone).isEqualTo("Europe/Dublin")
        assertThat(observation?.color).isEqualTo("1F6FEB")
        assertThat(observation?.textColor).isEqualTo("FFFFFF")
        assertThat(observation?.agencyName).isEqualTo("Aurora Transit (SYNTHETIC DEMO)")
        assertThat(observation?.agencyUrl).isEqualTo("https://example.invalid/aurora")
        assertThat(observation?.agencyLang).isEqualTo("en")
        assertThat(observation?.tripShortName).isEqualTo("SYN-SA-OUT")
        assertThat(observation?.directionId).isEqualTo(0)
        assertThat(observation?.fromPickupType).isEqualTo(0)
        assertThat(observation?.fromDropOffType).isEqualTo(1)
        assertThat(observation?.toPickupType).isEqualTo(0)
        assertThat(observation?.toDropOffType).isEqualTo(0)
        assertThat(observation?.blockId).isEqualTo("SYN-BLOCK-B1")
        assertThat(observation?.fromTimepoint).isEqualTo(0)
        assertThat(observation?.toTimepoint).isEqualTo(1)
        assertThat(observation?.wheelchairAccessible).isEqualTo(1)
        assertThat(observation?.bikesAllowed).isEqualTo(1)
        assertThat(observation?.serviceException).isEqualTo(1)
        assertThat(observation?.serviceDays).containsExactly("saturday")
        assertThat(observation?.serviceStartDate).isEqualTo("2026-01-01")
        assertThat(observation?.serviceEndDate).isEqualTo("2026-12-31")
        assertThat(observation?.addedServiceDates).isNull()
        assertThat(observation?.removedServiceDates).containsExactly("2026-03-28")
        assertThat(observation?.serviceExceptionsTruncated).isFalse() // pragma: allowlist secret
        assertThat(observation?.intermediateStops).hasSize(1)
        assertThat(observation?.intermediateStops?.single()?.name).isEqualTo("aurora:trinity")
        assertThat(observation?.intermediateStops?.single()?.stopSequence).isEqualTo(2)
        assertThat(observation?.intermediateStops?.single()?.departureTime).isEqualTo("09:06:00")
        assertThat(observation?.intermediateStops?.single()?.translatedStopName).isEqualTo("Geata na Tríonóide Aurora (SYNTHETIC)")
        assertThat(observation?.intermediateStops?.single()?.stopHeadsign).isEqualTo("Harbour via Trinity (SYNTHETIC STOP)")
        assertThat(observation?.intermediateStops?.single()?.estimatedDepartureAt).isNull()
        assertThat(observation?.intermediateStops?.single()?.delaySeconds).isNull()
        assertThat(observation?.intermediateStops?.single()?.stopCode).isEqualTo("SYN-TRINITY")
        assertThat(observation?.intermediateStops?.single()?.pickupType).isEqualTo(0)
        assertThat(observation?.intermediateStops?.single()?.dropOffType).isEqualTo(0)
        assertThat(observation?.intermediateStops?.single()?.timepoint).isEqualTo(1)
        assertThat(observation?.intermediateStops?.single()?.plannedDepartureAt).isEqualTo(Instant.parse("2026-12-19T09:06:00Z"))
        assertThat(observation?.intermediateStops?.single()?.lat).isEqualTo(53.3439)
        assertThat(observation?.intermediateStops?.single()?.lon).isEqualTo(-6.2546)
        assertThat(observation?.intermediateStops?.single()?.freshness).isEqualTo("CANCELLED")
        assertThat(observation?.intermediateStops?.single()?.provenance).isEqualTo("gtfs-rt-trip-update")
        assertThat(observation?.intermediateStops?.single()?.sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(observation?.intermediateStops?.single()?.receivedAt).isEqualTo(Instant.parse("2024-12-16T16:00:30Z"))
        assertThat(observation?.intermediateStopsTruncated).isFalse() // pragma: allowlist secret
    }

    @Test
    fun `weekday delay copies official estimates onto the leg`() {
        val tripId = "xx-aurora.transit/schedules/aurora:bus1:wd:out"
        every { schedule.tripById(tripId, null) } returns trip(serviceDate = LocalDate.parse("2026-12-18"), freshness = "SCHEDULED")
        every { merge.tripById(tripId, LocalDate.parse("2026-12-18")) } returns
            trip(
                serviceDate = LocalDate.parse("2026-12-18"),
                freshness = "LIVE_OPERATOR",
                operates = true,
                wheelchairAccessible = 0,
                bikesAllowed = 0,
                serviceException = 0,
                sourceTimestamp = Instant.parse("2024-12-16T16:00:00Z"),
                receivedAt = Instant.parse("2024-12-16T16:00:30Z"),
                provenance = "gtfs-rt-trip-update",
                stops =
                    listOf(
                        stop(
                            "aurora:college-green",
                            1,
                            delay = 180,
                            estimatedDeparture = Instant.parse("2026-12-18T08:09:00Z"),
                        ),
                        stop(
                            "aurora:trinity",
                            2,
                            delay = 180,
                            estimatedArrival = Instant.parse("2026-12-18T08:09:00Z"),
                            estimatedDeparture = Instant.parse("2026-12-18T08:09:00Z"),
                            arrivalTime = "08:06:00",
                            departureTime = "08:06:00",
                            freshness = "LIVE_OPERATOR",
                            provenance = "gtfs-rt-trip-update",
                            sourceTimestamp = Instant.parse("2024-12-16T16:00:00Z"),
                            receivedAt = Instant.parse("2024-12-16T16:00:30Z"),
                        ),
                        stop(
                            "aurora:harbour",
                            3,
                            delay = 180,
                            estimatedArrival = Instant.parse("2026-12-18T08:23:00Z"),
                        ),
                    ),
            )

        val observation =
            service.observe(
                canonicalTripId = tripId,
                startTime = "2026-12-18T08:06:00Z",
                fromStopId = "aurora:aurora:college-green",
                toStopId = "aurora:aurora:harbour",
            )

        assertThat(observation?.freshness).isEqualTo("LIVE_OPERATOR")
        assertThat(observation?.delaySeconds).isEqualTo(180)
        assertThat(observation?.estimatedStartTime).isEqualTo(Instant.parse("2026-12-18T08:09:00Z"))
        assertThat(observation?.estimatedEndTime).isEqualTo(Instant.parse("2026-12-18T08:23:00Z"))
        assertThat(observation?.sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(observation?.receivedAt).isEqualTo(Instant.parse("2024-12-16T16:00:30Z"))
        assertThat(observation?.headsign).isEqualTo("Harbour")
        assertThat(observation?.provenance).isEqualTo("gtfs-rt-trip-update")
        assertThat(observation?.fromStopCode).isNull()
        assertThat(observation?.toStopCode).isNull()
        assertThat(observation?.fromLat).isNull()
        assertThat(observation?.fromLon).isNull()
        assertThat(observation?.toLat).isNull()
        assertThat(observation?.toLon).isNull()
        assertThat(observation?.fromCanonicalStopId).isEqualTo("xx-aurora.transit/schedules/aurora:college-green")
        assertThat(observation?.toCanonicalStopId).isEqualTo("xx-aurora.transit/schedules/aurora:harbour")
        assertThat(observation?.canonicalRouteId).isEqualTo("xx-aurora.transit/schedules/aurora:bus1")
        assertThat(observation?.intermediateStops?.single()?.lat).isNull()
        assertThat(observation?.intermediateStops?.single()?.lon).isNull()
        assertThat(observation?.fromStopHeadsign).isNull()
        assertThat(observation?.toStopHeadsign).isNull()
        assertThat(observation?.fromArrivalTime).isNull()
        assertThat(observation?.fromDepartureTime).isNull()
        assertThat(observation?.toArrivalTime).isNull()
        assertThat(observation?.toDepartureTime).isNull()
        assertThat(observation?.fromPlannedArrivalAt).isNull()
        assertThat(observation?.fromPlannedDepartureAt).isNull()
        assertThat(observation?.toPlannedArrivalAt).isNull()
        assertThat(observation?.toPlannedDepartureAt).isNull()
        assertThat(observation?.intermediateStops).hasSize(1)
        assertThat(observation?.intermediateStops?.single()?.name).isEqualTo("aurora:trinity")
        assertThat(observation?.intermediateStops?.single()?.delaySeconds).isEqualTo(180)
        assertThat(observation?.intermediateStops?.single()?.estimatedDepartureAt).isEqualTo(Instant.parse("2026-12-18T08:09:00Z"))
        assertThat(observation?.intermediateStops?.single()?.estimatedArrivalAt).isEqualTo(Instant.parse("2026-12-18T08:09:00Z"))
        assertThat(observation?.intermediateStops?.single()?.freshness).isEqualTo("LIVE_OPERATOR")
        assertThat(observation?.intermediateStops?.single()?.provenance).isEqualTo("gtfs-rt-trip-update")
        assertThat(observation?.intermediateStops?.single()?.sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(observation?.intermediateStopsTruncated).isFalse() // pragma: allowlist secret
        assertThat(observation?.fromPickupType).isNull()
        assertThat(observation?.fromDropOffType).isNull()
        assertThat(observation?.toPickupType).isNull()
        assertThat(observation?.toDropOffType).isNull()
        assertThat(observation?.blockId).isEqualTo("SYN-BLOCK-B1")
        assertThat(observation?.fromTimepoint).isNull()
        assertThat(observation?.toTimepoint).isNull()
        assertThat(observation?.wheelchairAccessible).isNull()
        assertThat(observation?.bikesAllowed).isNull()
        assertThat(observation?.serviceException).isNull()
        assertThat(observation?.serviceDays).isNull()
        assertThat(observation?.serviceStartDate).isNull()
        assertThat(observation?.serviceEndDate).isNull()
        assertThat(observation?.addedServiceDates).isNull()
        assertThat(observation?.removedServiceDates).isNull()
    }

    @Test
    fun `overnight leg after midnight uses the previous service date`() {
        val tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out"
        every { schedule.tripById(tripId, null) } returns trip(serviceDate = LocalDate.parse("2026-12-19"), freshness = "SCHEDULED")
        every { merge.tripById(tripId, LocalDate.parse("2026-12-20")) } returns
            trip(serviceDate = LocalDate.parse("2026-12-20"), freshness = "SCHEDULED", operates = false) // pragma: allowlist secret
        every { merge.tripById(tripId, LocalDate.parse("2026-12-19")) } returns
            trip(serviceDate = LocalDate.parse("2026-12-19"), freshness = "SCHEDULED", operates = true)

        val observation =
            service.observe(
                canonicalTripId = tripId,
                startTime = "2026-12-20T00:05:00Z",
                fromStopId = "aurora:aurora:trinity",
                toStopId = "aurora:aurora:harbour",
            )

        assertThat(observation?.serviceDate).isEqualTo("2026-12-19")
        assertThat(observation?.operatesOnServiceDate).isEqualTo(true)
    }

    @Test
    fun `missing trip match leaves the observation absent`() {
        assertThat(service.observe(null, "2026-12-19T09:00:00Z", null, null)).isNull()
    }

    @Test
    fun `non-http agency url stays absent on the planner leg`() {
        val tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out"
        every { schedule.tripById(tripId, null) } returns
            trip(serviceDate = LocalDate.parse("2026-12-19"), freshness = "SCHEDULED")
        every { merge.tripById(tripId, LocalDate.parse("2026-12-19")) } returns
            trip(
                serviceDate = LocalDate.parse("2026-12-19"),
                freshness = "SCHEDULED",
                agencyUrl = "javascript:alert(1)",
            )

        val observation =
            service.observe(
                canonicalTripId = tripId,
                startTime = "2026-12-19T09:00:00Z",
                fromStopId = "aurora:aurora:college-green",
                toStopId = "aurora:aurora:harbour",
            )

        assertThat(observation?.agencyUrl).isNull()
    }

    @Test
    fun `agency language with whitespace stays absent on the planner leg`() {
        val tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out"
        every { schedule.tripById(tripId, null) } returns
            trip(serviceDate = LocalDate.parse("2026-12-19"), freshness = "SCHEDULED")
        every { merge.tripById(tripId, LocalDate.parse("2026-12-19")) } returns
            trip(
                serviceDate = LocalDate.parse("2026-12-19"),
                freshness = "SCHEDULED",
                agencyLang = "en IE",
            )

        val observation =
            service.observe(
                canonicalTripId = tripId,
                startTime = "2026-12-19T09:00:00Z",
                fromStopId = "aurora:aurora:college-green",
                toStopId = "aurora:aurora:harbour",
            )

        assertThat(observation?.agencyLang).isNull()
    }

    @Test
    fun `identical irish stop name stays absent on the planner leg`() {
        val tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out"
        every { schedule.tripById(tripId, null) } returns
            trip(serviceDate = LocalDate.parse("2026-12-19"), freshness = "SCHEDULED")
        every { merge.tripById(tripId, LocalDate.parse("2026-12-19")) } returns
            trip(
                serviceDate = LocalDate.parse("2026-12-19"),
                freshness = "SCHEDULED",
                stops =
                    listOf(
                        stop(
                            "aurora:college-green",
                            1,
                            delay = null,
                            translatedStopName = "aurora:college-green",
                        ),
                        stop("aurora:harbour", 3, delay = null, translatedStopName = "Críochfort Cuain Aurora (SYNTHETIC)"),
                    ),
            )

        val observation =
            service.observe(
                canonicalTripId = tripId,
                startTime = "2026-12-19T09:00:00Z",
                fromStopId = "aurora:aurora:college-green",
                toStopId = "aurora:aurora:harbour",
            )

        assertThat(observation?.fromTranslatedStopName).isNull()
        assertThat(observation?.toTranslatedStopName).isEqualTo("Críochfort Cuain Aurora (SYNTHETIC)")
    }

    private fun trip(
        serviceDate: LocalDate,
        freshness: String,
        operates: Boolean? = true,
        stops: List<TripStopTime> = emptyList(),
        sourceTimestamp: Instant? = null,
        receivedAt: Instant? = null,
        provenance: String = "gtfs-schedule",
        wheelchairAccessible: Int? = 1,
        bikesAllowed: Int? = 1,
        agencyUrl: String? = "https://example.invalid/aurora",
        agencyLang: String? = "en",
        serviceException: Int? = 1,
        serviceDays: List<String>? = null,
        serviceStartDate: String? = null,
        serviceEndDate: String? = null,
        addedServiceDates: List<String>? = null,
        removedServiceDates: List<String>? = null,
        serviceExceptionsTruncated: Boolean = false, // pragma: allowlist secret
    ) = TripDetailResponse(
        id = "xx-aurora.transit/schedules/aurora:bus1",
        externalId = "aurora:bus1",
        routeId = "xx-aurora.transit/schedules/aurora:bus1",
        routeShortName = "B1",
        routeExternalId = "aurora:bus1",
        routeLongName = "Harbour",
        headsign = "Harbour",
        tripShortName = "SYN-SA-OUT",
        directionId = 0,
        serviceId = "aurora:saturday",
        shapeId = null,
        providerId = "xx-aurora.transit",
        feedId = "schedules",
        snapshotId = UUID.fromString("11111111-1111-1111-1111-111111111111"),
        timeZone = "Europe/Dublin",
        serviceDate = serviceDate,
        operatesOnServiceDate = operates,
        freshness = freshness,
        provenance = provenance,
        sourceTimestamp = sourceTimestamp,
        receivedAt = receivedAt,
        color = "1F6FEB",
        textColor = "FFFFFF",
        agencyName = "Aurora Transit (SYNTHETIC DEMO)",
        agencyUrl = agencyUrl,
        agencyLang = agencyLang,
        blockId = "SYN-BLOCK-B1",
        wheelchairAccessible = wheelchairAccessible,
        bikesAllowed = bikesAllowed,
        serviceException = serviceException,
        serviceDays = serviceDays,
        serviceStartDate = serviceStartDate,
        serviceEndDate = serviceEndDate,
        addedServiceDates = addedServiceDates,
        removedServiceDates = removedServiceDates,
        serviceExceptionsTruncated = serviceExceptionsTruncated,
        stopTimes = stops,
        shape = emptyList(),
    )

    private fun stop(
        externalId: String,
        sequence: Int,
        delay: Int?,
        estimatedDeparture: Instant? = null,
        estimatedArrival: Instant? = null,
        platformCode: String? = null,
        stopCode: String? = null,
        pickupType: Int? = null,
        dropOffType: Int? = null,
        timepoint: Int? = null,
        translatedStopName: String? = null,
        stopHeadsign: String? = null,
        arrivalTime: String? = null,
        departureTime: String? = null,
        plannedArrivalAt: Instant? = null,
        plannedDepartureAt: Instant? = null,
        lat: Double? = null,
        lon: Double? = null,
        freshness: String = "SCHEDULED",
        provenance: String = "gtfs-schedule",
        sourceTimestamp: Instant? = null,
        receivedAt: Instant? = null,
    ) = TripStopTime(
        id = "xx-aurora.transit/schedules/$externalId",
        externalId = externalId,
        name = externalId,
        lat = lat,
        lon = lon,
        stopSequence = sequence,
        arrivalTime = arrivalTime,
        arrivalTimeSeconds = null,
        departureTime = departureTime,
        departureTimeSeconds = null,
        plannedArrivalAt = plannedArrivalAt,
        plannedDepartureAt = plannedDepartureAt,
        delaySeconds = delay,
        estimatedArrivalAt = estimatedArrival,
        estimatedDepartureAt = estimatedDeparture,
        platformCode = platformCode,
        stopCode = stopCode,
        pickupType = pickupType,
        dropOffType = dropOffType,
        timepoint = timepoint,
        translatedStopName = translatedStopName,
        stopHeadsign = stopHeadsign,
        freshness = freshness,
        provenance = provenance,
        sourceTimestamp = sourceTimestamp,
        receivedAt = receivedAt,
    )
}
