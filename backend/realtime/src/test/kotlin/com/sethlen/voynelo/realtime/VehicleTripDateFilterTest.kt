package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.PublishedTripCalendar // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.NoOpVehicleHistoryRecorder // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class VehicleTripDateFilterTest {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val gtfsrtDir = repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt") // pragma: allowlist secret
    private val clock: Clock =
        Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)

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
    fun `omits gps vehicle when the trip does not operate on the service date`() {
        val query =
            VehicleQueryService(
                store,
                tripCalendar = FixedCalendar(LocalDate.of(2026, 12, 19), operates = false), // pragma: allowlist secret
            )
        val response = query.positionsInBbox("53.34000,-6.27000,53.35000,-6.24000")
        assertThat(response.vehicles).isEmpty()
        assertThat(response.notes.any { it.contains("does not operate on the service date") }).isTrue()
    }

    @Test
    fun `keeps gps vehicle when the trip operates and start date is absent`() {
        val query =
            VehicleQueryService(
                store,
                tripCalendar = FixedCalendar(LocalDate.of(2026, 12, 18), operates = true),
            )
        val response = query.positionsInBbox("53.34000,-6.27000,53.35000,-6.24000")
        assertThat(response.vehicles).hasSize(1)
        assertThat(response.vehicles.single().vehicleId).isEqualTo("aurora:vehicle:1001")
    }

    @Test
    fun `omits gps vehicle when start date does not match the service date`() {
        val feed = store.get("xx-aurora.transit", "vehicle-positions")!!
        val dated =
            feed.copy(
                vehicles =
                    feed.vehicles.map { vehicle ->
                        if (vehicle.position == null) {
                            vehicle
                        } else {
                            vehicle.copy(startDate = LocalDate.of(2026, 3, 16))
                        }
                    },
            )
        store.put(dated)
        val query =
            VehicleQueryService(
                store,
                tripCalendar = FixedCalendar(LocalDate.of(2026, 12, 18), operates = true),
            )
        val response = query.positions("xx-aurora.transit", "vehicle-positions")
        assertThat(response.vehicles).isEmpty()
        assertThat(response.notes.any { it.contains("start_date does not match") }).isTrue()
    }

    private class FixedCalendar(
        private val serviceDate: LocalDate,
        private val operates: Boolean,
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
        ): Boolean = operates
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
