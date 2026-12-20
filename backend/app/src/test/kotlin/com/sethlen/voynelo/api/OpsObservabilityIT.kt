package com.sethlen.voynelo.api // pragma: allowlist secret

import com.sethlen.voynelo.TestSupport // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerDatasource // pragma: allowlist secret
import com.sethlen.voynelo.TestSupport.registerRegionConfig // pragma: allowlist secret
import com.sethlen.voynelo.api.ops.OpsMetricsNames // pragma: allowlist secret
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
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
class OpsObservabilityIT {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Test
    fun `readiness reports honest schedule realtime and otp adapter details`() {
        mockMvc.get("/actuator/health/readiness").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("UP") }
            jsonPath("$.components.schedule.status") { value("UP") }
            jsonPath("$.components.schedule.details.adapter") { value("gtfs-schedule") }
            jsonPath("$.components.schedule.details.publishedSnapshots") { exists() }
            jsonPath("$.components.realtime.status") { value("UP") }
            jsonPath("$.components.realtime.details.livePollingEnabled") { value(false) } // pragma: allowlist secret
            jsonPath("$.components.realtime.details.adapter") { value("gtfs-realtime-local") }
            jsonPath("$.components.otp.status") { value("UP") }
            jsonPath("$.components.otp.details.enabled") { value(false) } // pragma: allowlist secret
            jsonPath("$.components.otp.details.available") { value(false) } // pragma: allowlist secret
        }
    }

    @Test
    fun `prometheus and metrics expose journey import and rt freshness names`() {
        mockMvc.get("/actuator/prometheus").andExpect {
            status { isOk() }
        }

        val metricsBody =
            mockMvc.get("/actuator/metrics").andReturn().response.contentAsString
        org.assertj.core.api.Assertions.assertThat(metricsBody).contains(OpsMetricsNames.JOURNEY_PLAN)
        org.assertj.core.api.Assertions.assertThat(metricsBody).contains(OpsMetricsNames.FEED_IMPORT_SUCCESS)
        org.assertj.core.api.Assertions.assertThat(metricsBody).contains(OpsMetricsNames.RT_FRESHNESS_AGE_SECONDS)

        val prom =
            mockMvc.get("/actuator/prometheus").andReturn().response.contentAsString
        val journeyProm = OpsMetricsNames.JOURNEY_PLAN.replace('.', '_')
        org.assertj.core.api.Assertions.assertThat(prom).contains(journeyProm)
    }

    @Test
    fun `coverage request sets correlation header without requiring secrets`() {
        mockMvc
            .get("/v1/coverage") {
                header("X-Correlation-Id", "ops-obs-test-1")
            }.andExpect {
                status { isOk() }
                header { string("X-Correlation-Id", equalTo("ops-obs-test-1")) }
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
