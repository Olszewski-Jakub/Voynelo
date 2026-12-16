package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.schedule.JourneyPlanRequestDto // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.JourneyApiException // pragma: allowlist secret
import com.sethlen.voynelo.data.schedule.KtorJourneyApi // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KtorJourneyApiTest {
    @Test
    fun journeyUnavailableDecodes503Body() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content =
                            """
                            {"status":"UNAVAILABLE","itineraries":[],"reason":"OTP disabled"}
                            """.trimIndent(),
                        status = HttpStatusCode.ServiceUnavailable,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val api = KtorJourneyApi(testClient(engine))
            val result =
                api.planJourney(
                    JourneyPlanRequestDto(53.3444, -6.2597, 53.3475, -6.25),
                ).getOrThrow()
            assertEquals("UNAVAILABLE", result.status)
            assertEquals("OTP disabled", result.reason)
        }

    @Test
    fun itinerariesPassThroughWithoutClientFabrication() =
        runTest {
            val engine =
                MockEngine {
                    respond(
                        content =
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
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val api = KtorJourneyApi(testClient(engine))
            val result =
                api.planJourney(
                    JourneyPlanRequestDto(53.3444, -6.2597, 53.3475, -6.25),
                ).getOrThrow()
            assertEquals("ITINERARIES", result.status)
            assertEquals(1, result.itineraries.size)
            assertEquals(2, result.itineraries[0].legs.size)
            assertEquals("BUS", result.itineraries[0].legs[1].mode)
        }

    @Test
    fun httpErrorsSurfaceStatus() =
        runTest {
            val engine =
                MockEngine {
                    respond("nope", status = HttpStatusCode.BadRequest)
                }
            val api = KtorJourneyApi(testClient(engine))
            val failure =
                api.planJourney(
                    JourneyPlanRequestDto(53.3444, -6.2597, 53.3475, -6.25),
                ).exceptionOrNull()
            val error = (failure as JourneyApiException).error
            assertTrue(error is AppError.Http)
            assertEquals(400, (error as AppError.Http).status)
        }

    private fun testClient(engine: MockEngine): HttpClient =
        HttpClient(engine) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    },
                )
            }
            defaultRequest {
                contentType(ContentType.Application.Json)
            }
        }
}
