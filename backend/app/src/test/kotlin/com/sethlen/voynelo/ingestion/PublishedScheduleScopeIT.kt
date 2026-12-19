package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

/**
 * Default-region nearby/search prefer published providers from that region.
 * The Aurora pack is imported under `ie.nta` only to prove the provider filter.
 * That import is not Ireland coverage.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class PublishedScheduleScopeIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var importer: GtfsSnapshotImporter

    @Autowired
    lateinit var scheduleQueryService: ScheduleQueryService

    private val auroraZip =
        TestSupport.repoRoot.resolve("fixtures/synthetic/aurora/dist/aurora-gtfs.zip").toAbsolutePath() // pragma: allowlist secret

    @Test
    fun `nearby and search fall back to aurora then prefer default-region providers`() {
        importer.importSnapshot(
            GtfsImportRequest(
                providerId = "xx-aurora.transit",
                feedId = "schedules",
                sourceUriOrPath = auroraZip.toString(),
                versionLabel = "scope-aurora",
            ),
        )

        val fallbackNearby = scheduleQueryService.nearbyStops(53.34440, -6.25970, 500)
        assertThat(fallbackNearby.stops).isNotEmpty()
        assertThat(fallbackNearby.stops.map { it.providerId }).containsOnly("xx-aurora.transit")
        assertThat(fallbackNearby.stops.first().name).isEqualTo("Aurora College Green")

        val fallbackSearch = scheduleQueryService.search("Harbour")
        assertThat(fallbackSearch.stops.map { it.providerId }).contains("xx-aurora.transit")
        assertThat(fallbackSearch.routes.map { it.providerId }).contains("xx-aurora.transit")

        importer.importSnapshot(
            GtfsImportRequest(
                providerId = "ie.nta",
                feedId = "schedules",
                sourceUriOrPath = auroraZip.toString(),
                versionLabel = "scope-default-region-provider",
            ),
        )

        val scopedNearby = scheduleQueryService.nearbyStops(53.34440, -6.25970, 500)
        assertThat(scopedNearby.stops).isNotEmpty()
        assertThat(scopedNearby.stops.map { it.providerId }).containsOnly("ie.nta")
        assertThat(scopedNearby.stops.map { it.id }).allMatch { it.startsWith("ie.nta/") }

        val scopedSearch = scheduleQueryService.search("Harbour")
        assertThat(scopedSearch.stops).isNotEmpty()
        assertThat(scopedSearch.stops.map { it.providerId }).containsOnly("ie.nta")
        assertThat(scopedSearch.routes).isNotEmpty()
        assertThat(scopedSearch.routes.map { it.providerId }).containsOnly("ie.nta")

        mockMvc
            .get("/v1/stops/nearby") {
                param("lat", "53.34440")
                param("lon", "-6.25970")
                param("radiusM", "500")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops[0].providerId") { value("ie.nta") }
            }

        mockMvc
            .get("/v1/search") {
                param("q", "Harbour")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.stops[0].providerId") { value("ie.nta") }
            }

        val auroraRoute = scheduleQueryService.routeById("xx-aurora.transit/schedules/aurora:bus1")
        assertThat(auroraRoute.providerId).isEqualTo("xx-aurora.transit")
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
