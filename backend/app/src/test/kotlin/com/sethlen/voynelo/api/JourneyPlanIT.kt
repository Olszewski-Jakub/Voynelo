package com.sethlen.voynelo.api // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import org.hamcrest.Matchers.empty
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

/**
 * Journey plan API IT. Default test profile keeps OTP disabled, so the honest
 * path is HTTP 503 UNAVAILABLE with empty itineraries (never fabricated legs).
 * Live OTP success remains covered by `make smoke-otp` (ADR 0011).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class JourneyPlanIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Test
    fun `plan returns UNAVAILABLE with empty itineraries when OTP is disabled`() {
        mockMvc
            .post("/v1/journeys/plan") {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                // Aurora College Green → Harbour synthetic OD (matches smoke-otp coords)
                content =
                    """
                    {
                      "fromLat": 53.344,
                      "fromLon": -6.267,
                      "toLat": 53.349,
                      "toLon": -6.241
                    }
                    """.trimIndent()
            }.andExpect {
                status { isServiceUnavailable() }
                jsonPath("$.status") { value("UNAVAILABLE") }
                jsonPath("$.itineraries") { value(empty<Any>()) }
                jsonPath("$.reason") { exists() }
                header { exists("X-Correlation-Id") }
            }
    }

    @Test
    fun `plan rejects providing both departAt and arriveBy`() {
        mockMvc
            .post("/v1/journeys/plan") {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                content =
                    """
                    {
                      "fromLat": 53.344,
                      "fromLon": -6.267,
                      "toLat": 53.349,
                      "toLon": -6.241,
                      "departAt": "2026-03-16T07:50:00Z",
                      "arriveBy": "2026-03-16T09:00:00Z"
                    }
                    """.trimIndent()
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.status") { value(400) }
                jsonPath("$.correlationId") { exists() }
            }
    }

    @Test
    fun `plan rejects out-of-range coordinates`() {
        mockMvc
            .post("/v1/journeys/plan") {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                content =
                    """
                    {
                      "fromLat": 91.0,
                      "fromLon": -6.267,
                      "toLat": 53.349,
                      "toLon": -6.241
                    }
                    """.trimIndent()
            }.andExpect {
                status { isBadRequest() }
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
