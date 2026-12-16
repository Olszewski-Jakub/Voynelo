package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.KtorJourneyRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyStatus // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class JourneyRepositoryTest {
    @Test
    fun `unavailable decodes 503 body without inventing legs`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.ServiceUnavailable, UNAVAILABLE_JSON))(
                    DEMO_REQUEST,
                ).getOrThrow()
            assertEquals(JourneyStatus.UNAVAILABLE, response.status)
            assertEquals("OTP disabled", response.reason)
            assertTrue(response.itineraries.isEmpty())
        }

    @Test
    fun `no route passes through honest empty itineraries`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.OK, NO_ROUTE_JSON))(DEMO_REQUEST).getOrThrow()
            assertEquals(JourneyStatus.NO_ROUTE, response.status)
            assertTrue(response.itineraries.isEmpty())
            assertEquals("OTP returned no itineraries for the requested OD/time.", response.reason)
        }

    @Test
    fun `itineraries pass through without client fabrication`() =
        runTest {
            val response =
                PlanJourneyUseCase(repository(HttpStatusCode.OK, ITINERARIES_JSON))(DEMO_REQUEST)
                    .getOrThrow()
            assertEquals(JourneyStatus.ITINERARIES, response.status)
            assertEquals(1, response.itineraries.size)
            assertEquals(2, response.itineraries[0].legs.size)
            assertEquals("BUS", response.itineraries[0].legs[1].mode)
            assertEquals(600L, response.itineraries[0].durationSeconds)
        }

    @Test
    fun `http errors surface status`() =
        runTest {
            val failure =
                PlanJourneyUseCase(repository(HttpStatusCode.BadRequest, "nope"))(DEMO_REQUEST)
                    .exceptionOrNull()
            val error = (failure as RepositoryException).error
            assertIs<AppError.Http>(error)
            assertEquals(400, error.status)
        }

    private fun repository(
        status: HttpStatusCode,
        body: String,
    ): KtorJourneyRepository = KtorJourneyRepository(mockClient(status, body))

    private fun mockClient(
        status: HttpStatusCode,
        body: String,
    ): HttpClient {
        val engine =
            MockEngine {
                respond(
                    content = body,
                    status = status,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        return HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }

    companion object {
        private val DEMO_REQUEST =
            JourneyPlanRequest(
                fromLat = 53.3444,
                fromLon = -6.2597,
                toLat = 53.3475,
                toLon = -6.25,
            )

        private val UNAVAILABLE_JSON =
            """
            {"status":"UNAVAILABLE","itineraries":[],"reason":"OTP disabled"}
            """.trimIndent()

        private val NO_ROUTE_JSON =
            """
            {
              "status":"NO_ROUTE",
              "itineraries":[],
              "reason":"OTP returned no itineraries for the requested OD/time."
            }
            """.trimIndent()

        private val ITINERARIES_JSON =
            """
            {
              "status":"ITINERARIES",
              "itineraries":[
                {
                  "durationSeconds":600,
                  "legs":[
                    {"mode":"WALK","fromName":"Origin","toName":"Stop","durationSeconds":120},
                    {"mode":"BUS","fromName":"Stop","toName":"Harbour","durationSeconds":480}
                  ]
                }
              ]
            }
            """.trimIndent()
    }
}
