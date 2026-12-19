package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduledDeparture // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.StopDeparturesResponse // pragma: allowlist secret
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class DeparturesMergeServiceTest {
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

        fun load(
            feedId: String,
            file: String,
            maxAge: Int,
        ): ParsedRtFeed {
            val (path, bytes) = source.readBytes(gtfsrtDir.resolve(file).toString())
            return parser.parse(
                bytes = bytes,
                providerId = "xx-aurora.transit",
                feedId = feedId,
                entityType = "trip-update",
                staticFeedRef = "schedules",
                sourceUri = path.toUri().toString(),
                maxAgeSeconds = maxAge,
                receivedAt = clock.instant(),
            )
        }

        val fresh = load("trip-updates", "trip_updates.pb", 120)
        assertThat(fresh.freshness).isEqualTo(FreshnessState.LIVE_OPERATOR) // pragma: allowlist secret
        store.put(fresh)

        every {
            schedule.stopDepartures(any(), any(), any(), any(), any())
        } answers {
            val date = secondArg<LocalDate?>() ?: LocalDate.of(2026, 3, 16)
            // Undated demo trip updates match any queried service date.
            // Return only the trips the Aurora calendar publishes for that date.
            val departures =
                if (date.dayOfWeek == java.time.DayOfWeek.SATURDAY) {
                    listOf(
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:sa:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            routeLongName = "Loop",
                            headsign = "Harbour",
                            departureTime = "09:00:00",
                            departureTimeSeconds = 9 * 3600,
                            arrivalTime = "09:00:00",
                            arrivalTimeSeconds = 9 * 3600,
                            stopSequence = 2,
                            serviceId = "saturday",
                        ),
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:owl:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            routeLongName = "Loop",
                            headsign = "Harbour",
                            departureTime = "24:05:00",
                            departureTimeSeconds = 24 * 3600 + 5 * 60,
                            arrivalTime = "24:05:00",
                            arrivalTimeSeconds = 24 * 3600 + 5 * 60,
                            stopSequence = 3,
                            serviceId = "overnight",
                        ),
                    )
                } else {
                    listOf(
                        ScheduledDeparture(
                            tripId = "xx-aurora.transit/schedules/aurora:bus1:wd:out",
                            routeId = "xx-aurora.transit/schedules/aurora:bus1",
                            routeShortName = "B1",
                            routeLongName = "Loop",
                            headsign = "Harbour",
                            departureTime = "08:05:00",
                            departureTimeSeconds = 8 * 3600 + 5 * 60,
                            arrivalTime = "08:05:00",
                            arrivalTimeSeconds = 8 * 3600 + 5 * 60,
                            stopSequence = 2,
                            serviceId = "weekday",
                        ),
                    )
                }
            StopDeparturesResponse(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                stopName = "Aurora Trinity",
                serviceDate = date,
                timeZone = "Europe/Dublin",
                freshness = "SCHEDULED",
                departures = departures,
            )
        }

        val merge = DeparturesMergeService(schedule, store)

        val delayedDay =
            merge.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 3, 16),
            )
        assertThat(delayedDay.realtimeApplied).isTrue()
        val delayed = delayedDay.departures.single { it.tripId.endsWith("aurora:bus1:wd:out") }
        assertThat(delayed.delaySeconds).isEqualTo(180)
        assertThat(delayed.departureTimeSeconds).isEqualTo(8 * 3600 + 5 * 60 + 180)
        assertThat(delayed.freshness).isEqualTo("LIVE_OPERATOR") // pragma: allowlist secret
        assertThat(delayed.provenance).isEqualTo("gtfs-rt-trip-update")
        assertThat(delayed.scheduledDepartureTime).isEqualTo("08:05:00")
        assertThat(delayed.plannedDepartureAt).isEqualTo(java.time.Instant.parse("2026-03-16T08:05:00Z"))
        assertThat(delayed.estimatedDepartureAt).isEqualTo(java.time.Instant.parse("2026-03-16T08:08:00Z"))

        val saturday =
            merge.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 3, 21),
            )
        val cancelled = saturday.departures.single { it.tripId.endsWith("aurora:bus1:sa:out") }
        assertThat(cancelled.freshness).isEqualTo("CANCELLED")
        assertThat(cancelled.plannedDepartureAt).isEqualTo(java.time.Instant.parse("2026-03-21T09:00:00Z"))
        assertThat(cancelled.estimatedDepartureAt).isNull()
        assertThat(saturday.freshness).isEqualTo("SCHEDULED")
        assertThat(saturday.departures.any { it.freshness != "CANCELLED" }).isTrue()

        // Replace with stale pack — delays must not apply.
        store.clear()
        val stale = load("trip-updates", "trip_updates_stale.pb", 120)
        assertThat(stale.freshness).isEqualTo(FreshnessState.STALE)
        store.put(stale)

        val rejected =
            merge.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:trinity",
                serviceDate = LocalDate.of(2026, 3, 16),
            )
        assertThat(rejected.realtimeApplied).isFalse() // pragma: allowlist secret
        assertThat(rejected.realtimeStaleRejected).isTrue()
        assertThat(rejected.freshness).isEqualTo("STALE")
        val scheduleOnly = rejected.departures.single { it.tripId.endsWith("aurora:bus1:wd:out") }
        assertThat(scheduleOnly.delaySeconds).isNull()
        assertThat(scheduleOnly.departureTime).isEqualTo("08:05:00")
        assertThat(scheduleOnly.freshness).isEqualTo("SCHEDULED")
        assertThat(scheduleOnly.plannedDepartureAt).isEqualTo(java.time.Instant.parse("2026-03-16T08:05:00Z"))
        assertThat(scheduleOnly.estimatedDepartureAt).isNull()
    }

    @Test
    fun `current board reads a later schedule page when the first page is already past`() {
        val schedule = mockk<ScheduleQueryService>()
        val store = RealtimeFeedStore()
        val merge = DeparturesMergeService(schedule, store)
        val past =
            (0 until 200).map { index ->
                ScheduledDeparture(
                    tripId = "xx-aurora.transit/schedules/aurora:past:$index",
                    routeId = "xx-aurora.transit/schedules/aurora:bus1",
                    routeShortName = "B1",
                    routeLongName = "Loop",
                    headsign = "Harbour",
                    departureTime = "08:00:00",
                    departureTimeSeconds = 8 * 3600,
                    arrivalTime = "08:00:00",
                    arrivalTimeSeconds = 8 * 3600,
                    stopSequence = 1,
                    serviceId = "saturday",
                    serviceDate = LocalDate.of(2026, 12, 19),
                )
            }
        val later =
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
                serviceDate = LocalDate.of(2026, 12, 19),
            )
        every {
            schedule.stopDepartures(any(), any(), any(), any(), any())
        } answers {
            val date = secondArg<LocalDate?>()
            val limit = arg<Int>(3)
            val offset = arg<Int>(4)
            val rows =
                when {
                    date == null -> listOf(later).take(limit)
                    date == LocalDate.of(2026, 12, 19) && offset == 0 -> past.take(limit)
                    date == LocalDate.of(2026, 12, 19) && offset == 200 -> listOf(later).take(limit)
                    else -> emptyList()
                }
            StopDeparturesResponse(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                stopName = "Aurora College Green",
                serviceDate = date ?: LocalDate.of(2026, 12, 19),
                timeZone = "Europe/Dublin",
                freshness = "SCHEDULED",
                departures = rows,
            )
        }

        val board =
            merge.stopDepartures(
                stopId = "xx-aurora.transit/schedules/aurora:college-green",
                limit = 5,
                clock = Clock.fixed(Instant.parse("2026-12-19T14:30:00Z"), ZoneOffset.UTC),
            )
        assertThat(board.departures.map { it.departureTime }).containsExactly("23:45:00")
        assertThat(board.departures.single().tripId).endsWith("aurora:bus1:owl:out")
    }
}
