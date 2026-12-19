package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteDirection // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.RouteStopCall // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

class RouteDetailMergeServiceTest {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val gtfsrtDir = repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt") // pragma: allowlist secret
    private val clock = Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)

    @Test
    fun `applies delay cancel and rejects stale on operating patterns`() {
        val schedule = mockk<ScheduleQueryService>()
        val store = RealtimeFeedStore()
        val parser = GtfsRtFeedParser(clock)
        val source = TrustedRtFeedSource(TrustedRtFeedSource.defaultTrustedRoots(repoRoot))

        fun load(file: String) =
            parser.parse(
                bytes = source.readBytes(gtfsrtDir.resolve(file).toString()).second,
                providerId = "xx-aurora.transit",
                feedId = "trip-updates",
                entityType = "trip-update",
                staticFeedRef = "schedules",
                sourceUri = gtfsrtDir.resolve(file).toUri().toString(),
                maxAgeSeconds = 120,
                receivedAt = clock.instant(),
            )

        every { schedule.routeById(any(), any(), any(), any(), any()) } answers {
            val date = secondArg<LocalDate?>() ?: LocalDate.of(2026, 12, 18)
            routeDetail(date)
        }

        store.put(load("trip_updates.pb"))
        val merge = RouteDetailMergeService(schedule, store)

        val friday = merge.routeById("xx-aurora.transit/schedules/aurora:bus1", LocalDate.of(2026, 12, 18))
        val weekday = friday.directions.single { it.tripId == "aurora:bus1:wd:out" }
        assertThat(weekday.freshness).isEqualTo("LIVE_OPERATOR") // pragma: allowlist secret
        assertThat(weekday.realtimeApplied).isTrue()
        val college = weekday.stops.single { it.externalId == "aurora:college-green" }
        assertThat(college.departureTime).isEqualTo("08:00:00")
        assertThat(college.delaySeconds).isEqualTo(180)
        assertThat(college.estimatedDepartureAt).isEqualTo(Instant.parse("2026-12-18T08:03:00Z"))
        assertThat(college.timeZone).isEqualTo("Europe/Dublin")
        assertThat(college.sourceTimestamp).isEqualTo(weekday.sourceTimestamp)
        assertThat(college.receivedAt).isEqualTo(weekday.receivedAt)
        assertThat(college.sourceTimestamp).isNotNull()
        val saturdayPattern = friday.directions.single { it.tripId == "aurora:bus1:sa:out" }
        assertThat(saturdayPattern.operatesOnServiceDate).isEqualTo(false) // pragma: allowlist secret
        assertThat(saturdayPattern.freshness).isEqualTo("SCHEDULED")
        assertThat(saturdayPattern.stops.single().delaySeconds).isNull()

        val saturday = merge.routeById("xx-aurora.transit/schedules/aurora:bus1", LocalDate.of(2026, 12, 19))
        val cancelled = saturday.directions.single { it.tripId == "aurora:bus1:sa:out" }
        assertThat(cancelled.freshness).isEqualTo("CANCELLED")
        assertThat(cancelled.stops).allMatch { it.freshness == "CANCELLED" }
        assertThat(cancelled.stops).allMatch { it.estimatedDepartureAt == null }
        assertThat(cancelled.stops.single().departureTime).isEqualTo("09:00:00")
        assertThat(cancelled.stops.single().dropOffType).isEqualTo(1)
        assertThat(cancelled.stops.single().stopHeadsign).isEqualTo("Harbour via Trinity (SYNTHETIC STOP)")
        val weekdayOnSaturday = saturday.directions.single { it.tripId == "aurora:bus1:wd:out" }
        assertThat(weekdayOnSaturday.operatesOnServiceDate).isEqualTo(false) // pragma: allowlist secret
        assertThat(weekdayOnSaturday.stops.single().freshness).isEqualTo("SCHEDULED")
        assertThat(weekdayOnSaturday.stops.single().sourceTimestamp).isNull()
        assertThat(cancelled.stops.single().sourceTimestamp).isEqualTo(cancelled.sourceTimestamp)

        store.clear()
        val stale = load("trip_updates_stale.pb")
        assertThat(stale.freshness).isEqualTo(FreshnessState.STALE)
        store.put(stale)
        val rejected = merge.routeById("xx-aurora.transit/schedules/aurora:bus1", LocalDate.of(2026, 12, 18))
        val rejectedWeekday = rejected.directions.single { it.tripId == "aurora:bus1:wd:out" }
        assertThat(rejectedWeekday.realtimeApplied).isEqualTo(false) // pragma: allowlist secret
        assertThat(rejectedWeekday.realtimeStaleRejected).isTrue()
        assertThat(rejectedWeekday.freshness).isEqualTo("STALE")
        assertThat(rejectedWeekday.stops.single().estimatedDepartureAt).isNull()
        assertThat(rejectedWeekday.stops.single().departureTime).isEqualTo("08:00:00")
        assertThat(rejectedWeekday.stops.single().sourceTimestamp).isNull()
    }

    private fun routeDetail(date: LocalDate): RouteDetailResponse {
        val saturday = date.dayOfWeek == java.time.DayOfWeek.SATURDAY
        val weekday =
            date.dayOfWeek != java.time.DayOfWeek.SATURDAY &&
                date.dayOfWeek != java.time.DayOfWeek.SUNDAY
        return RouteDetailResponse(
            id = "xx-aurora.transit/schedules/aurora:bus1",
            externalId = "aurora:bus1",
            shortName = "B1",
            longName = "Loop",
            description = null,
            routeType = 3,
            mode = "BUS",
            color = null,
            textColor = null,
            agencyId = "aurora",
            providerId = "xx-aurora.transit",
            feedId = "schedules",
            snapshotId = UUID.fromString("11111111-1111-1111-1111-111111111111"),
            serviceDate = date,
            timeZone = "Europe/Dublin",
            directions =
                listOf(
                    direction(
                        tripId = "aurora:bus1:wd:out",
                        operates = weekday,
                        departure = "08:00:00",
                        seconds = 8 * 3600,
                        planned = if (weekday) Instant.parse("${date}T08:00:00Z") else Instant.parse("${date}T08:00:00Z"),
                    ),
                    direction(
                        tripId = "aurora:bus1:sa:out",
                        operates = saturday,
                        departure = "09:00:00",
                        seconds = 9 * 3600,
                        planned = Instant.parse("${date}T09:00:00Z"),
                    ),
                ),
        )
    }

    private fun direction(
        tripId: String,
        operates: Boolean,
        departure: String,
        seconds: Int,
        planned: Instant,
    ) = RouteDirection(
        directionId = 0,
        headsign = "Harbour",
        tripId = tripId,
        canonicalTripId = "xx-aurora.transit/schedules/$tripId",
        shapeId = null,
        operatesOnServiceDate = operates,
        stops =
            listOf(
                RouteStopCall(
                    id = "xx-aurora.transit/schedules/aurora:college-green",
                    externalId = "aurora:college-green",
                    name = "Aurora College Green",
                    lat = 53.3444,
                    lon = -6.2597,
                    stopSequence = 1,
                    platformCode = "CG1",
                    pickupType = 0,
                    dropOffType = 1,
                    stopHeadsign = "Harbour via Trinity (SYNTHETIC STOP)",
                    departureTime = departure,
                    departureTimeSeconds = seconds,
                    plannedDepartureAt = planned,
                    timeZone = "Europe/Dublin",
                ),
            ),
        shape = emptyList(),
    )
}
