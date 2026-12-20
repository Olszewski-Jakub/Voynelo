package com.sethlen.voynelo.api // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class CoverageAndCapabilitiesIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Test
    fun `coverage returns configured regions`() {
        mockMvc
            .get("/v1/coverage") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.regions[?(@.id=='ie')].countryCode") { value(hasItem("IE")) }
                jsonPath("$.regions[?(@.id=='xx-aurora')].name") { value(hasItem("Aurora Isles (Synthetic)")) }
                jsonPath("$.publishedSchedules") { value(hasSize<Any>(0)) }
                header { exists("X-Correlation-Id") }
            }
    }

    @Test
    fun `coverage includes attribution and licence metadata`() {
        mockMvc
            .get("/v1/coverage") {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.regions[?(@.id=='ie')].attributions") { exists() }
                jsonPath("$.regions[?(@.id=='ie')].providers[0].attribution") { exists() }
                jsonPath("$.regions[?(@.id=='ie')].providers[0].licenseStatus") { exists() }
                jsonPath("$.regions[?(@.id=='ie')].providers[0].liveFeedsVerified") { value(hasItem(false)) } // pragma: allowlist secret
                jsonPath("$.notes") { value(hasSize<Any>(3)) }
            }
    }

    @Test
    fun `capabilities are honest for schedule phase`() {
        mockMvc
            .get("/v1/capabilities") {
                param("region", "ie")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isOk() }
                jsonPath("$.implemented") { value(hasItem("coverage")) }
                jsonPath("$.implemented") { value(hasItem("nearby_stops")) }
                jsonPath("$.implemented") { value(hasItem("search")) }
                jsonPath("$.implemented") { value(hasItem("departures")) }
                jsonPath("$.implemented") { value(hasItem("journey_planning")) }
                jsonPath("$.implemented") { value(hasItem("live_vehicles")) }
                jsonPath("$.implemented") { value(hasItem("disruptions")) }
                jsonPath("$.attributions") { exists() }
                jsonPath("$.licenseStatuses") { exists() }
            }
    }

    @Test
    fun `unknown region returns structured 400`() {
        mockMvc
            .get("/v1/capabilities") {
                param("region", "nope")
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.status") { value(400) }
                jsonPath("$.correlationId") { exists() }
            }
    }

    @Test
    fun `health endpoint is up when live polling disabled`() {
        mockMvc.get("/actuator/health").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("UP") }
        }
    }

    @Test
    fun `feed health details are hidden by default`() {
        mockMvc.get("/v1/internal/feed-health").andExpect {
            status { isNotFound() }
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
