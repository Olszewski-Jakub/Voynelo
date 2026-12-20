package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.registry.NoOpVehicleHistoryRecorder // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AlertActivePeriodTest {
    private val repoRoot: Path =
        Path.of("").toAbsolutePath().let { start ->
            generateSequence(start) { it.parent }.first { candidate ->
                candidate.resolve("config/regions").toFile().isDirectory
            }
        }

    private val gtfsrtDir = repoRoot.resolve("fixtures/synthetic/aurora/gtfsrt") // pragma: allowlist secret
    private val parserClock: Clock =
        Clock.fixed(Instant.parse("2024-12-16T16:00:30Z"), ZoneOffset.UTC)

    private lateinit var store: RealtimeFeedStore

    @BeforeEach
    fun setUp() {
        store = RealtimeFeedStore()
        val loader =
            RealtimeFeedLoader(
                source = TrustedRtFeedSource(TrustedRtFeedSource.defaultTrustedRoots(repoRoot)),
                parser = GtfsRtFeedParser(parserClock),
                store = store,
                reporter = NoOpReporter,
                clock = parserClock,
                vehicleHistory = NoOpVehicleHistoryRecorder(),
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
    fun `returns the labelled alert while the active period includes now`() {
        val query =
            AlertQueryService(
                store,
                activityClock = AlertActivityClock { Instant.parse("2026-12-19T13:00:00Z") },
            )
        val response = query.disruptions()
        assertThat(response.alerts).hasSize(1)
        assertThat(response.alerts.single().effect).isEqualTo("STOP_MOVED")
        assertThat(response.alerts.single().activeStart).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"))
        assertThat(response.alerts.single().sourceTimestamp).isEqualTo(Instant.parse("2024-12-16T16:00:00Z"))
        assertThat(response.alerts.single().receivedAt).isEqualTo(Instant.parse("2024-12-16T16:00:30Z"))
        assertThat(response.alerts.single().provenance).isEqualTo("gtfs-rt-service-alert")
    }

    @Test
    fun `omits an alert whose active period has ended`() {
        val query =
            AlertQueryService(
                store,
                activityClock = AlertActivityClock { Instant.parse("2027-01-01T00:00:00Z") },
            )
        val feed = query.alerts("xx-aurora.transit", "service-alerts")
        assertThat(feed.alerts).isEmpty()
        assertThat(feed.notes.any { it.contains("active period does not include the current time") }).isTrue()

        val disruptions = query.disruptions()
        assertThat(disruptions.alerts).isEmpty()
        assertThat(disruptions.freshness).isEqualTo("LIVE_OPERATOR")
        assertThat(disruptions.notes.any { it.contains("active period does not include the current time") }).isTrue()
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
