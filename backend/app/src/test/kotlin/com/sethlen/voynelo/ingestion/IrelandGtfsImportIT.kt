package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Opt-in import of a locally downloaded TFI GTFS ZIP into PostGIS.
 * Default CI skips this. Not a live NTA authenticated HTTP call.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfEnvironmentVariable(named = "VOYNELO_PROBE_GTFS_ZIP", matches = ".+") // pragma: allowlist secret
class IrelandGtfsImportIT { // pragma: allowlist secret
    @Autowired
    lateinit var importer: GtfsSnapshotImporter

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    lateinit var scheduleQueryService: ScheduleQueryService

    @Test
    fun `imports measured Ireland GTFS pack into schedule tables`() {
        val raw = System.getenv("VOYNELO_PROBE_GTFS_ZIP")?.trim().orEmpty() // pragma: allowlist secret
        assumeTrue(raw.isNotEmpty(), "VOYNELO_PROBE_GTFS_ZIP unset") // pragma: allowlist secret
        val sourceZip = Path.of(raw).toAbsolutePath().normalize()
        assumeTrue(Files.isRegularFile(sourceZip), "probe zip missing")

        val cacheDir = TestSupport.repoRoot.resolve("data/live-cache")
        Files.createDirectories(cacheDir)
        val cached = cacheDir.resolve("ie.nta_schedules_probe.zip")
        Files.copy(sourceZip, cached, StandardCopyOption.REPLACE_EXISTING)

        val auroraZip =
            TestSupport.repoRoot.resolve("fixtures/synthetic/aurora/dist/aurora-gtfs.zip").toAbsolutePath() // pragma: allowlist secret
        importer.importSnapshot(
            GtfsImportRequest(
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                sourceUriOrPath = auroraZip.toString(),
                versionLabel = "probe-aurora-alongside-ireland",
            ),
        )

        val result =
            importer.importSnapshot(
                GtfsImportRequest(
                    providerId = "ie.nta",
                    feedId = "schedules",
                    sourceUriOrPath = cached.toAbsolutePath().normalize().toString(),
                    versionLabel = "probe-ireland-gtfs",
                ),
            )

        assertThat(result.status).isEqualTo("PUBLISHED")
        assertThat(result.stats["stops"] ?: 0).isGreaterThan(1000)
        assertThat(result.stats["trips"] ?: 0).isGreaterThan(1000)
        assertThat(result.stats["stop_times"] ?: 0).isGreaterThan(100_000)

        val publishedStops =
            jdbcTemplate.queryForObject(
                """
                SELECT count(*) FROM gtfs_stops s
                JOIN gtfs_snapshots snap ON snap.id = s.snapshot_id
                WHERE snap.provider_id = 'ie.nta' AND snap.feed_id = 'schedules' AND snap.status = 'PUBLISHED'
                """.trimIndent(),
                Long::class.java,
            )
        assertThat(publishedStops ?: 0L).isGreaterThan(1000L)

        val nearby = scheduleQueryService.nearbyStops(53.349913, -6.252387, 250)
        assertThat(nearby.stops).isNotEmpty()
        assertThat(nearby.stops.map { it.providerId }).containsOnly("ie.nta")
        assertThat(nearby.stops.map { it.name }).anyMatch { it.contains("Busáras") || it.contains("Busaras") }

        val collegeGreen = scheduleQueryService.nearbyStops(53.34440, -6.25970, 500)
        assertThat(collegeGreen.stops).isNotEmpty()
        assertThat(collegeGreen.stops.map { it.providerId }).containsOnly("ie.nta")
        assertThat(collegeGreen.stops.map { it.name }).doesNotContain("Aurora College Green")

        val search = scheduleQueryService.search("Busáras")
        assertThat(search.stops).isNotEmpty()
        assertThat(search.stops.map { it.providerId }).containsOnly("ie.nta")

        val mixedSearch = scheduleQueryService.search("College")
        assertThat(mixedSearch.stops.map { it.providerId }).doesNotContain("xx-aurora.transit")
        assertThat(mixedSearch.stops.map { it.name }).doesNotContain("Aurora College Green")
    }

    companion object {
        @Container
        @JvmStatic
        val postgres = TestSupport.postgisContainer()

        @JvmStatic
        @DynamicPropertySource
        fun props(registry: DynamicPropertyRegistry) {
            registry.registerDatasource(postgres)
            registry.registerRegionConfig()
        }
    }
}
