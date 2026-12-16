package com.sethlen.voynelo.api // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.hamcrest.Matchers.hasItem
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
                header { exists("X-Correlation-Id") }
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
                jsonPath("$.planned") { value(hasItem("journey_planning")) }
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
    fun `health endpoint is up`() {
        mockMvc.get("/actuator/health").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("UP") }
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
