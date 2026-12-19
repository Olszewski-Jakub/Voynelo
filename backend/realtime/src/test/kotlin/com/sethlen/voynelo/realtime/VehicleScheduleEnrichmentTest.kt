package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.PublishedTripCalendar // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleNotFoundException // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.TripDetailResponse // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.NoOpVehicleHistoryRecorder // pragma: allowlist secret
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class VehicleScheduleEnrichmentTest {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val gtfsrtDir = repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt") // pragma: allowlist secret
    private val clock: Clock =
        Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)
    private val serviceDate = LocalDate.of(2026, 12, 18)

    private lateinit var store: RealtimeFeedStore

    @BeforeEach
    fun setUp() {
        store = RealtimeFeedStore()
        val loader =
            RealtimeFeedLoader(
                source = TrustedRtFeedSource(TrustedRtFeedSource.defaultTrustedRoots(repoRoot)),
                parser = GtfsRtFeedParser(clock),
                store = store,
                reporter = NoOpReporter,
                clock = clock,
                vehicleHistory = NoOpVehicleHistoryRecorder(),
            )
        loader.load(
            RealtimeLoadRequest(
                providerId = "xx-aurora.transit",
                feedId = "vehicle-positions",
                entityType = "vehicle-position",
                staticFeedRef = "schedules",
                sourceUriOrPath = gtfsrtDir.resolve("vehicle_positions.pb").toString(),
                maxAgeSeconds = 90,
            ),
        )
    }

    @Test
    fun `copies published mode headsign and route name from the matched trip`() {
        val schedule = mockk<ScheduleQueryService>()
        val trip = mockk<TripDetailResponse>()
        every { trip.routeShortName } returns "B1"
        every { trip.routeLongName } returns "College Green City Loop (SYNTHETIC)"
        every { trip.mode } returns "BUS"
        every { trip.headsign } returns "Harbour via Trinity"
        every { trip.timeZone } returns "Europe/Dublin"
        every { trip.color } returns "1F6FEB"
        every { trip.textColor } returns "FFFFFF"
        every { trip.tripShortName } returns "SYN-WD-OUT"
        every { trip.agencyName } returns "Aurora Transit (SYNTHETIC DEMO)"
        every { trip.agencyUrl } returns "https://example.invalid/aurora"
        every { trip.agencyLang } returns "en"
        every {
            schedule.tripById("xx-aurora.transit/schedules/aurora:bus1:wd:out", serviceDate)
        } returns trip

        val response =
            VehicleQueryService(
                store,
                tripCalendar = FixedCalendar(serviceDate),
                scheduleQueryService = schedule,
            ).positionsInBbox("53.34000,-6.27000,53.35000,-6.24000")

        val vehicle = response.vehicles.single()
        assertThat(vehicle.routeShortName).isEqualTo("B1")
        assertThat(vehicle.routeLongName).isEqualTo("College Green City Loop (SYNTHETIC)")
        assertThat(vehicle.mode).isEqualTo("BUS")
        assertThat(vehicle.headsign).isEqualTo("Harbour via Trinity")
        assertThat(vehicle.timeZone).isEqualTo("Europe/Dublin")
        assertThat(vehicle.color).isEqualTo("1F6FEB")
        assertThat(vehicle.textColor).isEqualTo("FFFFFF")
        assertThat(vehicle.tripShortName).isEqualTo("SYN-WD-OUT")
        assertThat(vehicle.agencyName).isEqualTo("Aurora Transit (SYNTHETIC DEMO)")
        assertThat(vehicle.agencyUrl).isEqualTo("https://example.invalid/aurora")
        assertThat(vehicle.agencyLang).isEqualTo("en")
        assertThat(vehicle.provenance).isEqualTo("gtfs-rt-vehicle-position")
    }

    @Test
    fun `leaves schedule fields absent when the trip is not published`() {
        val schedule = mockk<ScheduleQueryService>()
        every { schedule.tripById(any(), any()) } throws ScheduleNotFoundException("missing")
        every { schedule.routeById(any(), any()) } throws ScheduleNotFoundException("missing")

        val response =
            VehicleQueryService(
                store,
                tripCalendar = FixedCalendar(serviceDate),
                scheduleQueryService = schedule,
            ).positions("xx-aurora.transit", "vehicle-positions")

        val vehicle = response.vehicles.single()
        assertThat(vehicle.routeShortName).isNull()
        assertThat(vehicle.routeLongName).isNull()
        assertThat(vehicle.mode).isNull()
        assertThat(vehicle.headsign).isNull()
        assertThat(vehicle.timeZone).isNull()
        assertThat(vehicle.color).isNull()
        assertThat(vehicle.textColor).isNull()
        assertThat(vehicle.tripShortName).isNull()
        assertThat(vehicle.agencyName).isNull()
        assertThat(vehicle.agencyUrl).isNull()
        assertThat(vehicle.agencyLang).isNull()
        assertThat(vehicle.provenance).isEqualTo("gtfs-rt-vehicle-position")
        assertThat(vehicle.lat).isNotNull()
    }

    private class FixedCalendar(
        private val serviceDate: LocalDate,
    ) : PublishedTripCalendar {
        override fun currentServiceDate(
            providerId: String,
            feedId: String,
        ): LocalDate = serviceDate

        override fun tripOperates(
            providerId: String,
            feedId: String,
            tripExternalId: String,
            serviceDate: LocalDate,
        ): Boolean = true // pragma: allowlist secret
    }

    private object NoOpReporter : FeedImportStatusReporter {
        override fun recordStarted(
            providerId: String,
            feedId: String,
        ) = Unit

        override fun recordSucceeded(
            providerId: String,
            feedId: String,
            sourceTimestamp: Instant?,
            receivedAt: Instant,
        ) = Unit

        override fun recordFailed(
            providerId: String,
            feedId: String,
            errorMessage: String,
            receivedAt: Instant,
        ) = Unit

        override fun markDisabled(
            providerId: String,
            feedId: String,
        ) = Unit
    }
}
