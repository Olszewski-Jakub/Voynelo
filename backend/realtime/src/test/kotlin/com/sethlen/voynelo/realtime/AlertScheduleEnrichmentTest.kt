package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.ingestion.PublishedRouteIdentity // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.PublishedStopIdentity // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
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
import java.time.ZoneOffset

class AlertScheduleEnrichmentTest {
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
    fun `copies published route and stop identity onto the harbour alert`() {
        val schedule = mockk<ScheduleQueryService>()
        every { schedule.publishedRouteIdentity("xx-aurora.transit/schedules/aurora:bus1") } returns
            PublishedRouteIdentity(
                id = "xx-aurora.transit/schedules/aurora:bus1",
                shortName = "B1",
                longName = "College Green City Loop (SYNTHETIC)",
                mode = "BUS",
                color = "1F6FEB",
                textColor = "FFFFFF",
                agencyName = "Aurora Transit (SYNTHETIC DEMO)",
                agencyUrl = "https://example.invalid/aurora",
                agencyLang = "en",
                externalId = "aurora:bus1",
            )
        every { schedule.publishedStopIdentity("xx-aurora.transit/schedules/aurora:harbour") } returns
            PublishedStopIdentity(
                id = "xx-aurora.transit/schedules/aurora:harbour",
                name = "Aurora Harbour Terminal",
                stopCode = "SYN-HARBOUR",
                translatedStopName = "Críochfort Cuain Aurora (SYNTHETIC)",
                externalId = "aurora:harbour",
            )

        val alert =
            AlertQueryService(
                store,
                activityClock = AlertActivityClock { Instant.parse("2026-12-19T13:00:00Z") },
                scheduleQueryService = schedule,
            ).disruptions().alerts.single()

        assertThat(alert.routeIds).containsExactly("xx-aurora.transit/schedules/aurora:bus1")
        assertThat(alert.informedRoutes).hasSize(1)
        assertThat(alert.informedRoutes.single().shortName).isEqualTo("B1")
        assertThat(alert.informedRoutes.single().longName).isEqualTo("College Green City Loop (SYNTHETIC)")
        assertThat(alert.informedRoutes.single().mode).isEqualTo("BUS")
        assertThat(alert.informedRoutes.single().color).isEqualTo("1F6FEB")
        assertThat(alert.informedRoutes.single().textColor).isEqualTo("FFFFFF")
        assertThat(alert.informedRoutes.single().agencyName).isEqualTo("Aurora Transit (SYNTHETIC DEMO)")
        assertThat(alert.informedRoutes.single().agencyUrl).isEqualTo("https://example.invalid/aurora")
        assertThat(alert.informedRoutes.single().agencyLang).isEqualTo("en")
        assertThat(alert.informedRoutes.single().externalId).isEqualTo("aurora:bus1")
        assertThat(alert.informedStops.single().name).isEqualTo("Aurora Harbour Terminal")
        assertThat(alert.informedStops.single().stopCode).isEqualTo("SYN-HARBOUR")
        assertThat(alert.informedStops.single().translatedStopName).isEqualTo("Críochfort Cuain Aurora (SYNTHETIC)")
        assertThat(alert.informedStops.single().externalId).isEqualTo("aurora:harbour")
    }

    @Test
    fun `keeps informed ids and leaves published names absent when the schedule match is missing`() {
        val schedule = mockk<ScheduleQueryService>()
        every { schedule.publishedRouteIdentity(any()) } returns null
        every { schedule.publishedStopIdentity(any()) } returns null

        val alert =
            AlertQueryService(
                store,
                activityClock = AlertActivityClock { Instant.parse("2026-12-19T13:00:00Z") },
                scheduleQueryService = schedule,
            ).alerts("xx-aurora.transit", "service-alerts").alerts.single()

        assertThat(alert.informedRoutes.single().id).isEqualTo("xx-aurora.transit/schedules/aurora:bus1")
        assertThat(alert.informedRoutes.single().shortName).isNull()
        assertThat(alert.informedRoutes.single().longName).isNull()
        assertThat(alert.informedRoutes.single().color).isNull()
        assertThat(alert.informedRoutes.single().agencyName).isNull()
        assertThat(alert.informedRoutes.single().agencyUrl).isNull()
        assertThat(alert.informedRoutes.single().agencyLang).isNull()
        assertThat(alert.informedRoutes.single().externalId).isNull()
        assertThat(alert.informedStops.single().name).isNull()
        assertThat(alert.informedStops.single().stopCode).isNull()
        assertThat(alert.informedStops.single().translatedStopName).isNull()
        assertThat(alert.informedStops.single().externalId).isNull()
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
