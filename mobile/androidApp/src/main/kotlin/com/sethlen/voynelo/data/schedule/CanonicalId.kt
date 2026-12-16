package com.sethlen.voynelo.data.schedule // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import kotlinx.serialization.Serializable

/**
 * Android-local journey client. Schedule nearby/departures/search/route use SharedSdk.
 * TODO(shared-journey): replace with a KMP JourneyRepository when one lands.
 */
interface JourneyApi {
    suspend fun planJourney(request: JourneyPlanRequestDto): Result<JourneyPlanResponseDto>
}

@Serializable
data class JourneyPlanRequestDto(
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val departAt: String? = null,
    val arriveBy: String? = null,
)

@Serializable
data class JourneyPlanResponseDto(
    val status: String,
    val itineraries: List<JourneyItineraryDto> = emptyList(),
    val reason: String? = null,
)

@Serializable
data class JourneyItineraryDto(
    val durationSeconds: Long,
    val legs: List<JourneyLegDto> = emptyList(),
)

@Serializable
data class JourneyLegDto(
    val mode: String,
    val fromName: String? = null,
    val toName: String? = null,
    val durationSeconds: Long,
)

/** Canonical stop/route id: providerId/feedId/externalId */
data class CanonicalId(
    val providerId: String,
    val feedId: String,
    val externalId: String,
) {
    val path: String get() = "$providerId/$feedId/$externalId"

    companion object {
        fun parse(raw: String): CanonicalId? {
            val parts = raw.split('/', limit = 3)
            if (parts.size != 3) return null
            val (provider, feed, external) = parts
            if (provider.isBlank() || feed.isBlank() || external.isBlank()) return null
            return CanonicalId(provider, feed, external)
        }
    }
}

class JourneyApiException(
    val error: AppError,
    cause: Throwable? = null,
) : Exception(error.toString(), cause)

fun Throwable.toJourneyAppError(): AppError =
    when (this) {
        is JourneyApiException -> error
        else -> AppError.Unknown(message ?: "Unknown failure")
    }
