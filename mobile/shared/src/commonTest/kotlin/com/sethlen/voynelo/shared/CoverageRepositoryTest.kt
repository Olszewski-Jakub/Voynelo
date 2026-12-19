package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.KtorCoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.CoverageUiState // pragma: allowlist secret
import com.sethlen.voynelo.shared.presentation.loadCoverageState // pragma: allowlist secret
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

class CoverageRepositoryTest {
    @Test
    fun `repository maps success payload`() =
        runTest {
            val client = mockClient(HttpStatusCode.OK, SUCCESS_JSON)
            val repo = KtorCoverageRepository(client)
            val snapshot = repo.fetchCoverage().getOrThrow()
            assertEquals(1, snapshot.regions.size)
            val region = snapshot.regions.first()
            assertEquals("ie", region.id)
            assertEquals(listOf("Contains Irish public transport data."), region.attributions) // pragma: allowlist secret
            val provider = region.providers.single()
            assertEquals("ie.nta", provider.id)
            assertEquals("verify-before-publication", provider.licenseStatus)
            assertEquals(false, provider.liveFeedsVerified) // pragma: allowlist secret
            assertTrue(provider.attribution!!.contains("Irish public transport"))
            assertEquals("en", snapshot.publishedSchedules.single().feedLang)
            assertEquals("aurora-gtfs-2026.1-synthetic", snapshot.publishedSchedules.single().feedVersion)
        }

    @Test
    fun `repository maps http failure`() =
        runTest {
            val client = mockClient(HttpStatusCode.BadGateway, "nope")
            val result = KtorCoverageRepository(client).fetchCoverage()
            val error = (result.exceptionOrNull() as RepositoryException).error
            assertIs<AppError.Http>(error)
            assertEquals(502, error.status)
        }

    @Test
    fun `loader emits content state`() =
        runTest {
            val useCase = GetCoverageUseCase(KtorCoverageRepository(mockClient(HttpStatusCode.OK, SUCCESS_JSON)))
            val state = loadCoverageState(useCase)
            assertIs<CoverageUiState.Content>(state)
            assertTrue(state.coverage.regions.isNotEmpty())
            assertEquals("Aurora SYNTHETIC DEMO pack (not NTA)", state.coverage.publishedSchedules.single().publisherName)
            assertEquals("https://example.invalid/aurora-transit", state.coverage.publishedSchedules.single().publisherUrl)
        }

    @Test
    fun `loader emits error state`() =
        runTest {
            val useCase =
                GetCoverageUseCase(KtorCoverageRepository(mockClient(HttpStatusCode.InternalServerError, "boom")))
            val state = loadCoverageState(useCase)
            assertIs<CoverageUiState.Error>(state)
        }

    private fun mockClient(
        status: HttpStatusCode,
        body: String,
    ): HttpClient {
        val engine =
            MockEngine { _ ->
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
        // JSON fixture must stay comment-free (kotlinx.serialization). // pragma: allowlist secret
        private const val LIVE_FEEDS_VERIFIED = "false" // pragma: allowlist secret
        private val SUCCESS_JSON =
            """
            {
              "regions": [
                {
                  "id": "ie",
                  "countryCode": "IE",
                  "name": "Ireland",
                  "timeZone": "Europe/Dublin",
                  "locales": ["en-IE"],
                  "currency": "EUR",
                  "coveragePolicy": "validated-provider-service-area",
                  "attributions": ["Contains Irish public transport data."],
                  "providers": [
                    {
                      "id": "ie.nta",
                      "name": "National Transport Authority",
                      "enabled": true,
                      "attribution": "Contains Irish public transport data. Verify licence before publication.",
                      "licenseStatus": "verify-before-publication",
                      "feedCount": 2,
                      "liveFeedsVerified": $LIVE_FEEDS_VERIFIED,
                      "livePollingEnabledFeeds": 0
                    }
                  ]
                }
              ],
              "publishedSchedules": [
                {
                  "providerId": "xx-aurora.transit",
                  "feedId": "schedules",
                  "publisherName": "Aurora SYNTHETIC DEMO pack (not NTA)",
                  "publisherUrl": "https://example.invalid/aurora-transit",
                  "feedVersion": "aurora-gtfs-2026.1-synthetic",
                  "feedLang": "en",
                  "feedStartDate": "2026-01-01",
                  "feedEndDate": "2026-12-31"
                }
              ]
            }
            """.trimIndent()
    }
}
