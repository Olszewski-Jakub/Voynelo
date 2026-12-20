package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.NoOpVehicleHistoryRecorder // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RealtimeAliasQueryTest {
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
    private lateinit var loader: RealtimeFeedLoader

    @BeforeEach
    fun setUp() {
        store = RealtimeFeedStore()
        loader =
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
    }

    @Test
    fun `bbox parser requires lat lon order and bounded spans`() {
        val box = GeoBbox.parse("53.34,-6.27,53.35,-6.24")
        assertThat(box.contains(53.34410, -6.25720)).isTrue()
        assertThat(box.contains(51.0, -6.25720)).isFalse() // pragma: allowlist secret
        assertThatThrownBy { GeoBbox.parse(null) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { GeoBbox.parse("1,2,3") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { GeoBbox.parse("53.35,-6.24,53.34,-6.27") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { GeoBbox.parse("50.0,-10.0,56.0,-5.0") }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `bbox query returns gps vehicle inside box and omits outside or missing gps`() {
        val query = VehicleQueryService(store)
        val inside = query.positionsInBbox("53.34000,-6.27000,53.35000,-6.24000")
        assertThat(inside.vehicles).hasSize(1)
        assertThat(inside.vehicles.single().vehicleId).isEqualTo("aurora:vehicle:1001")
        assertThat(inside.vehicles.single().lat).isCloseTo(53.34410, org.assertj.core.data.Offset.offset(0.0001))
        assertThat(inside.freshness).isEqualTo(FreshnessState.LIVE_OPERATOR.name) // pragma: allowlist secret
        assertThat(inside.notes.any { it.contains("GPS position was absent") }).isTrue()

        val outside = query.positionsInBbox("51.00000,-10.00000,51.10000,-9.90000")
        assertThat(outside.vehicles).isEmpty()
        assertThat(outside.notes.any { it.contains("outside the bbox") }).isTrue()
    }

    @Test
    fun `preferred region feeds win over aurora fallback when loaded`() {
        store.put(
            store.get("xx-aurora.transit", "vehicle-positions")!!.copy(
                providerId = "ie.nta",
                feedId = "vehicle-positions",
            ),
        )
        val query =
            VehicleQueryService(
                store,
                RealtimeProviderScope { listOf("ie.nta") },
            )
        val response = query.positionsInBbox("53.34000,-6.27000,53.35000,-6.24000")
        assertThat(response.feeds.map { it.providerId }).containsExactly("ie.nta")
        assertThat(response.vehicles).allMatch { it.providerId == "ie.nta" }
    }

    @Test
    fun `disruptions stay unavailable when no alerts feed is loaded`() {
        val empty = AlertQueryService(RealtimeFeedStore())
        val response = empty.disruptions()
        assertThat(response.freshness).isEqualTo(FreshnessState.UNKNOWN.name)
        assertThat(response.alerts).isEmpty()
        assertThat(response.notes.any { it.contains("unavailable, not all-clear") }).isTrue()
    }

    @Test
    fun `disruptions filter by informed route without claiming all-clear`() {
        val query = AlertQueryService(store)
        val all = query.disruptions()
        assertThat(all.alerts).hasSize(1)
        assertThat(all.alerts.single().effect).isEqualTo("STOP_MOVED")

        val unmatched = query.disruptions(routeId = "aurora:tram1")
        assertThat(unmatched.alerts).isEmpty()
        assertThat(unmatched.freshness).isEqualTo(FreshnessState.LIVE_OPERATOR.name) // pragma: allowlist secret

        val matched = query.disruptions(routeId = "xx-aurora.transit/schedules/aurora:bus1")
        assertThat(matched.alerts).hasSize(1)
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
