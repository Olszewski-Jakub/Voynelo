package com.sethlen.voynelo.data.schedule // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import java.io.IOException

/** Thin Android-local Ktor client for POST /v1/journeys/plan only. */
class KtorJourneyApi(
    private val client: HttpClient,
) : JourneyApi {
    override suspend fun planJourney(request: JourneyPlanRequestDto): Result<JourneyPlanResponseDto> =
        try {
            val response =
                client.post("v1/journeys/plan") {
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }
            if (response.status.value == 503) {
                return Result.success(response.body())
            }
            if (!response.status.isSuccess()) {
                Result.failure(
                    JourneyApiException(
                        AppError.Http(response.status.value, response.bodyAsText()),
                    ),
                )
            } else {
                Result.success(response.body())
            }
        } catch (ex: Throwable) {
            Result.failure(mapTransport(ex))
        }

    private fun mapTransport(ex: Throwable): JourneyApiException {
        val network =
            ex is IOException ||
                ex.message?.contains("Unable to resolve host", ignoreCase = true) == true ||
                ex.message?.contains("Failed to connect", ignoreCase = true) == true ||
                ex.message?.contains("Connection refused", ignoreCase = true) == true
        return if (network) {
            JourneyApiException(AppError.Network(ex.message ?: "Network failure"), ex)
        } else {
            JourneyApiException(AppError.Unknown(ex.message ?: "Unknown failure"), ex)
        }
    }
}
