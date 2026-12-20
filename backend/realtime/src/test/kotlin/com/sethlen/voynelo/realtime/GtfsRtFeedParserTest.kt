package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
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

class GtfsRtFeedParserTest {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val gtfsrtDir = repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt") // pragma: allowlist secret

    /** 30s after Aurora pack header — fresh packs LIVE, stale pack STALE. */ // pragma: allowlist secret
    private val clock: Clock =
        Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)

    private lateinit var parser: GtfsRtFeedParser
    private lateinit var source: TrustedRtFeedSource
    private lateinit var store: RealtimeFeedStore
    private lateinit var loader: RealtimeFeedLoader

    @BeforeEach
    fun setUp() {
        parser = GtfsRtFeedParser(clock)
        source = TrustedRtFeedSource(TrustedRtFeedSource.defaultTrustedRoots(repoRoot))
        store = RealtimeFeedStore()
        loader =
            RealtimeFeedLoader(
                source = source,
                parser = parser,
                store = store,
                reporter = NoOpReporter,
                clock = clock,
                vehicleHistory = NoOpVehicleHistoryRecorder(),
            )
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

    @Test
    fun `trip updates apply delay and cancel with LIVE freshness`() { // pragma: allowlist secret
        val feed =
            loader.load(
                RealtimeLoadRequest(
                    providerId = "xx-aurora.transit",
                    feedId = "trip-updates",
                    entityType = "trip-update",
                    staticFeedRef = "schedules",
                    sourceUriOrPath = gtfsrtDir.resolve("trip_updates.pb").toString(),
                    maxAgeSeconds = 120,
                ),
            )

        assertThat(feed.freshness).isEqualTo(FreshnessState.LIVE_OPERATOR) // pragma: allowlist secret
        assertThat(feed.headerTimestamp).isEqualTo(Instant.ofEpochSecond(1_734_364_800L))
        assertThat(feed.tripUpdates).hasSize(2)

        val delayed = feed.tripUpdates.single { it.tripExternalId == "aurora:bus1:wd:out" }
        assertThat(delayed.startDate).isNull()
        assertThat(delayed.scheduleRelationship).isEqualTo("SCHEDULED")
        assertThat(delayed.stopTimeUpdates).hasSize(2)
        assertThat(delayed.stopTimeUpdates.map { it.departureDelaySeconds }).containsOnly(180)

        val cancelled = feed.tripUpdates.single { it.tripExternalId == "aurora:bus1:sa:out" }
        assertThat(cancelled.scheduleRelationship).isEqualTo("CANCELED")
        assertThat(cancelled.startDate).isNull()
    }

    @Test
    fun `stale trip updates are marked STALE against proposedMaxAgeSeconds`() {
        val feed =
            loader.load(
                RealtimeLoadRequest(
                    providerId = "xx-aurora.transit",
                    feedId = "trip-updates-stale",
                    entityType = "trip-update",
                    staticFeedRef = "schedules",
                    sourceUriOrPath = gtfsrtDir.resolve("trip_updates_stale.pb").toString(),
                    maxAgeSeconds = 120,
                ),
            )

        assertThat(feed.freshness).isEqualTo(FreshnessState.STALE)
        assertThat(feed.headerTimestamp).isEqualTo(Instant.ofEpochSecond(1_734_278_400L))
        assertThat(feed.tripUpdates).isNotEmpty()
    }

    @Test
    fun `vehicle positions keep GPS and omit inventing coordinates for no-gps entity`() {
        val feed =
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

        assertThat(feed.freshness).isEqualTo(FreshnessState.LIVE_OPERATOR) // pragma: allowlist secret
        assertThat(feed.vehicles).hasSize(2)

        val withGps = feed.vehicles.single { it.entityId.contains("bus1") }
        assertThat(withGps.startDate).isNull()
        assertThat(withGps.position).isNotNull
        // Protobuf stores lat/lon as float — compare with tolerance, do not invent values.
        assertThat(withGps.position!!.latitude).isCloseTo(53.34410, org.assertj.core.data.Offset.offset(0.0001))
        assertThat(withGps.position!!.longitude).isCloseTo(-6.25720, org.assertj.core.data.Offset.offset(0.0001))

        val noGps = feed.vehicles.single { it.entityId.contains("no-gps") }
        assertThat(noGps.position).isNull()
        assertThat(noGps.vehicleId).isEqualTo("aurora:vehicle:2002")

        val query = VehicleQueryService(store)
        val response = query.positions("xx-aurora.transit", "vehicle-positions")
        assertThat(response.vehicles).hasSize(1)
        assertThat(response.vehicles.single().vehicleId).isEqualTo("aurora:vehicle:1001")
        assertThat(response.notes.any { it.contains("omitted") }).isTrue()
    }

    @Test
    fun `service alerts parse construction STOP_MOVED on harbour`() {
        val feed =
            loader.load(
                RealtimeLoadRequest(
                    providerId = "xx-aurora.transit",
                    feedId = "service-alerts",
                    entityType = "alert",
                    staticFeedRef = "schedules",
                    sourceUriOrPath = gtfsrtDir.resolve("service_alerts.pb").toString(),
                    maxAgeSeconds = 600,
                ),
            )

        assertThat(feed.freshness).isEqualTo(FreshnessState.LIVE_OPERATOR) // pragma: allowlist secret
        assertThat(feed.alerts).hasSize(1)
        val alert = feed.alerts.single()
        assertThat(alert.cause).isEqualTo("CONSTRUCTION")
        assertThat(alert.effect).isEqualTo("STOP_MOVED")
        assertThat(alert.informedStopExternalIds).contains("aurora:harbour")
        assertThat(alert.informedRouteExternalIds).contains("aurora:bus1")
        assertThat(alert.headerText).contains("SYNTHETIC")
        assertThat(alert.activeStart).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"))
        assertThat(alert.activeEnd).isEqualTo(Instant.parse("2027-01-01T00:00:00Z"))
    }
}
