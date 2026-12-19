package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripStopTime // pragma: allowlist secret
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

class TripDetailMergeServiceTest {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val gtfsrtDir = repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt") // pragma: allowlist secret
    private val clock = Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)

    @Test
    fun `applies delay cancel and rejects stale`() {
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

        every { schedule.tripById(any(), any(), any(), any()) } answers {
            val id = firstArg<String>()
            val date = secondArg<LocalDate?>() ?: LocalDate.of(2026, 12, 18)
            val external = id.substringAfterLast('/')
            TripDetailResponse(
                id = id,
                externalId = external,
                routeId = "xx-aurora.transit/schedules/aurora:bus1",
                routeShortName = "B1",
                routeLongName = "Loop",
                headsign = "Harbour",
                tripShortName = null,
                directionId = 0,
                serviceId = "aurora:weekday",
                shapeId = null,
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                snapshotId = UUID.fromString("11111111-1111-1111-1111-111111111111"),
                timeZone = "Europe/Dublin",
                serviceDate = date,
                operatesOnServiceDate = tripOperates(external, date),
                mode = "BUS",
                stopTimes =
                    listOf(
                        TripStopTime(
                            id = "xx-aurora.transit/schedules/aurora:college-green",
                            externalId = "aurora:college-green",
                            name = "Aurora College Green",
                            lat = 53.3444,
                            lon = -6.2597,
                            stopSequence = 1,
                            arrivalTime = "08:00:00",
                            arrivalTimeSeconds = 8 * 3600,
                            departureTime = "08:00:00",
                            departureTimeSeconds = 8 * 3600,
                            plannedArrivalAt = Instant.parse("2026-12-18T08:00:00Z"),
                            plannedDepartureAt = Instant.parse("2026-12-18T08:00:00Z"),
                            pickupType = 0,
                            dropOffType = 1,
                        ),
                        TripStopTime(
                            id = "xx-aurora.transit/schedules/aurora:trinity",
                            externalId = "aurora:trinity",
                            name = "Aurora Trinity Gate",
                            lat = 53.3439,
                            lon = -6.2546,
                            stopSequence = 2,
                            arrivalTime = "08:06:00",
                            arrivalTimeSeconds = 8 * 3600 + 6 * 60,
                            departureTime = "08:06:00",
                            departureTimeSeconds = 8 * 3600 + 6 * 60,
                            plannedArrivalAt = Instant.parse("2026-12-18T08:06:00Z"),
                            plannedDepartureAt = Instant.parse("2026-12-18T08:06:00Z"),
                        ),
                    ),
                shape = emptyList(),
            )
        }

        store.put(load("trip_updates.pb"))
        val merge = TripDetailMergeService(schedule, store)

        val delayed =
            merge.tripById(
                "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                LocalDate.of(2026, 12, 18),
            )
        assertThat(delayed.freshness).isEqualTo("LIVE_OPERATOR") // pragma: allowlist secret
        assertThat(delayed.realtimeApplied).isTrue()
        val trinity = delayed.stopTimes.single { it.externalId == "aurora:trinity" }
        assertThat(trinity.departureTime).isEqualTo("08:06:00")
        assertThat(trinity.delaySeconds).isEqualTo(180)
        assertThat(trinity.estimatedDepartureAt).isEqualTo(Instant.parse("2026-12-18T08:09:00Z"))
        val college = delayed.stopTimes.single { it.externalId == "aurora:college-green" }
        assertThat(college.delaySeconds).isEqualTo(180)
        assertThat(college.estimatedDepartureAt).isEqualTo(Instant.parse("2026-12-18T08:03:00Z"))
        assertThat(college.pickupType).isEqualTo(0)
        assertThat(college.dropOffType).isEqualTo(1)
        assertThat(college.sourceTimestamp).isEqualTo(delayed.sourceTimestamp)
        assertThat(college.receivedAt).isEqualTo(delayed.receivedAt)
        assertThat(college.sourceTimestamp).isNotNull()

        val cancelled =
            merge.tripById(
                "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                LocalDate.of(2026, 12, 19),
            )
        assertThat(cancelled.freshness).isEqualTo("CANCELLED")
        assertThat(cancelled.stopTimes).allMatch { it.freshness == "CANCELLED" }
        assertThat(cancelled.stopTimes).allMatch { it.estimatedDepartureAt == null }

        store.clear()
        val stale = load("trip_updates_stale.pb")
        assertThat(stale.freshness).isEqualTo(FreshnessState.STALE)
        store.put(stale)
        val rejected =
            merge.tripById(
                "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                LocalDate.of(2026, 12, 18),
            )
        assertThat(rejected.realtimeApplied).isFalse() // pragma: allowlist secret
        assertThat(rejected.realtimeStaleRejected).isTrue()
        assertThat(rejected.freshness).isEqualTo("STALE")
        assertThat(rejected.stopTimes.single { it.externalId == "aurora:trinity" }.estimatedDepartureAt).isNull()
        assertThat(rejected.stopTimes.single { it.externalId == "aurora:trinity" }.sourceTimestamp).isNull()
        assertThat(rejected.stopTimes.single { it.externalId == "aurora:trinity" }.departureTime).isEqualTo("08:06:00")

        store.clear()
        store.put(load("trip_updates.pb"))
        val saturdayWeekday =
            merge.tripById(
                "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                LocalDate.of(2026, 12, 19),
            )
        assertThat(saturdayWeekday.operatesOnServiceDate).isFalse() // pragma: allowlist secret
        assertThat(saturdayWeekday.freshness).isEqualTo("SCHEDULED")
        assertThat(saturdayWeekday.stopTimes.single { it.externalId == "aurora:trinity" }.delaySeconds).isNull()
        assertThat(saturdayWeekday.stopTimes.single { it.externalId == "aurora:trinity" }.estimatedDepartureAt).isNull()

        val fridaySaturday =
            merge.tripById(
                "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                LocalDate.of(2026, 12, 18),
            )
        assertThat(fridaySaturday.operatesOnServiceDate).isFalse() // pragma: allowlist secret
        assertThat(fridaySaturday.freshness).isEqualTo("SCHEDULED")
        assertThat(fridaySaturday.stopTimes).allMatch { it.freshness == "SCHEDULED" }
    }

    private fun tripOperates(
        externalId: String,
        date: LocalDate,
    ): Boolean =
        when {
            externalId.endsWith("sa:out") -> date.dayOfWeek == java.time.DayOfWeek.SATURDAY
            externalId.endsWith("wd:out") ->
                date.dayOfWeek != java.time.DayOfWeek.SATURDAY &&
                    date.dayOfWeek != java.time.DayOfWeek.SUNDAY
            else -> true
        }
}
