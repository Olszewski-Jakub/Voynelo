package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * A later, larger schedule import must still publish after a small snapshot is
 * already PUBLISHED. The generated pack is synthetic and labelled as a test
 * fixture; it is not Ireland coverage. // pragma: allowlist secret
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class GtfsImportAfterExistingSnapshotIT {
    @Autowired
    lateinit var importer: GtfsSnapshotImporter

    @Autowired
    lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    lateinit var scheduleQueryService: ScheduleQueryService

    @Test
    fun `larger import publishes after aurora and scopes nearby search`() {
        val auroraZip =
            TestSupport.repoRoot.resolve("fixtures/synthetic/aurora/dist/aurora-gtfs.zip").toAbsolutePath() // pragma: allowlist secret
        importer.importSnapshot(
            GtfsImportRequest(
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                sourceUriOrPath = auroraZip.toString(),
                versionLabel = "existing-aurora",
            ),
        )

        val cacheDir = TestSupport.repoRoot.resolve("data/live-cache")
        Files.createDirectories(cacheDir)
        val generated = cacheDir.resolve("generated-after-aurora-gtfs.zip")
        writeGeneratedPack(generated)

        val result =
            importer.importSnapshot(
                GtfsImportRequest(
                    providerId = "ie.nta",
                    feedId = "schedules",
                    sourceUriOrPath = generated.toAbsolutePath().normalize().toString(),
                    versionLabel = "generated-after-aurora",
                ),
            )
        assertThat(result.status).isEqualTo("PUBLISHED")
        assertThat(result.stats["stop_times"] ?: 0).isEqualTo(20_000)

        val published =
            jdbcTemplate.queryForObject(
                """
                SELECT count(*) FROM gtfs_snapshots
                WHERE provider_id = 'ie.nta' AND feed_id = 'schedules' AND status = 'PUBLISHED'
                """.trimIndent(),
                Long::class.java,
            )
        assertThat(published ?: 0L).isEqualTo(1L)

        val nearby = scheduleQueryService.nearbyStops(53.34440, -6.25970, 2000)
        assertThat(nearby.stops).isNotEmpty()
        assertThat(nearby.stops.map { it.providerId }).containsOnly("ie.nta")

        val search = scheduleQueryService.search("Generated Stop 1")
        assertThat(search.stops).isNotEmpty()
        assertThat(search.stops.map { it.providerId }).containsOnly("ie.nta")
    }

    private fun writeGeneratedPack(target: java.nio.file.Path) {
        ZipOutputStream(Files.newOutputStream(target)).use { zip ->
            fun entry(name: String, body: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            entry(
                "agency.txt",
                "agency_id,agency_name,agency_url,agency_timezone\n" +
                    "GEN,Generated Test Agency,https://example.invalid,Europe/Dublin\n",
            )
            val stops = StringBuilder("stop_id,stop_name,stop_lat,stop_lon\n")
            repeat(200) { i ->
                stops.append("g$i,Generated Stop $i,53.34440,-6.25970\n")
            }
            entry("stops.txt", stops.toString())
            entry("routes.txt", "route_id,agency_id,route_short_name,route_type\nGR1,GEN,G1,3\n")
            val trips = StringBuilder("route_id,service_id,trip_id\n")
            repeat(100) { i -> trips.append("GR1,WK,gt$i\n") }
            entry("trips.txt", trips.toString())
            entry(
                "calendar.txt",
                "service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\n" +
                    "WK,1,1,1,1,1,0,0,20240101,20271231\n",
            )
            val stopTimes = StringBuilder("trip_id,arrival_time,departure_time,stop_id,stop_sequence\n")
            repeat(100) { trip ->
                repeat(200) { seq ->
                    stopTimes.append("gt$trip,08:00:00,08:00:00,g$seq,${seq + 1}\n")
                }
            }
            entry("stop_times.txt", stopTimes.toString())
        }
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
