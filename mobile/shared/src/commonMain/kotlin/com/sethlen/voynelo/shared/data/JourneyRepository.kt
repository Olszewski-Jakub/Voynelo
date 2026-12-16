package com.sethlen.voynelo.shared.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanResponse // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException

interface JourneyRepository {
    suspend fun planJourney(request: JourneyPlanRequest): Result<JourneyPlanResponse>
}

/**
 * Thin Ktor client for POST /v1/journeys/plan.
 * Passes through ITINERARIES / NO_ROUTE / UNAVAILABLE; never fabricates legs.
 * HTTP 503 with an UNAVAILABLE body is treated as a successful decode (honest status).
 */
class KtorJourneyRepository(
    private val client: HttpClient,
) : JourneyRepository {
    override suspend fun planJourney(request: JourneyPlanRequest): Result<JourneyPlanResponse> =
        try {
            val response =
                client.post("v1/journeys/plan") {
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }
            when {
                response.status.value == 503 -> Result.success(response.body())
                !response.status.isSuccess() ->
                    Result.failure(
                        RepositoryException(
                            AppError.Http(response.status.value, response.bodyAsText()),
                        ),
                    )
                else -> Result.success(response.body())
            }
        } catch (ex: SerializationException) {
            Result.failure(
                RepositoryException(AppError.Serialization(ex.message ?: "Bad journey payload"), ex),
            )
        } catch (ex: Throwable) {
            when (ex) {
                is RepositoryException -> Result.failure(ex)
                else ->
                    Result.failure(
                        RepositoryException(AppError.Network(ex.message ?: "Network failure"), ex),
                    )
            }
        }
}
