package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.KtorCapabilitiesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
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

class CapabilitiesRepositoryTest {
    @Test
    fun `repository maps success payload and region query`() =
        runTest {
            var requested: String? = null
            val client =
                mockClient(HttpStatusCode.OK, SUCCESS_JSON) { url ->
                    requested = url
                }
            val snapshot = KtorCapabilitiesRepository(client).fetchCapabilities("xx-aurora").getOrThrow()
            assertEquals("xx-aurora", snapshot.region)
            assertTrue(snapshot.implemented.contains("coverage"))
            assertEquals(1, snapshot.licenseStatuses.size)
            assertEquals("synthetic-unverified", snapshot.licenseStatuses.first().licenseStatus)
            assertTrue(requested!!.contains("region=xx-aurora"))
            assertTrue(snapshot.attributions.isNotEmpty())
        }

    @Test
    fun `repository maps http failure`() =
        runTest {
            val client = mockClient(HttpStatusCode.BadRequest, "unknown region")
            val result = KtorCapabilitiesRepository(client).fetchCapabilities("nope")
            val error = (result.exceptionOrNull() as RepositoryException).error
            assertIs<AppError.Http>(error)
            assertEquals(400, error.status)
        }

    @Test
    fun `use case surfaces network failures`() =
        runTest {
            val useCase =
                GetCapabilitiesUseCase(
                    KtorCapabilitiesRepository(mockClient(HttpStatusCode.InternalServerError, "boom")),
                )
            val result = useCase("xx-aurora")
            val error = (result.exceptionOrNull() as RepositoryException).error
            assertIs<AppError.Http>(error)
        }

    private fun mockClient(
        status: HttpStatusCode,
        body: String,
        onRequest: (String) -> Unit = {},
    ): HttpClient {
        val engine =
            MockEngine { request ->
                onRequest(request.url.toString())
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
        private val SUCCESS_JSON =
            """
            {
              "region": "xx-aurora",
              "implemented": ["coverage", "nearby_stops", "favourites_local"],
              "planned": ["live_nta"],
              "attributions": ["Synthetic Aurora pack for Phase 0 tests. Not for production."],
              "licenseStatuses": [
                {
                  "providerId": "xx-aurora.transit",
                  "licenseStatus": "synthetic-unverified"
                }
              ],
              "notes": [
                "Live provider polling is disabled; live feeds remain unverified.",
                "Licence/attribution strings are config metadata; synthetic packs are not for production."
              ]
            }
            """.trimIndent()
    }
}
