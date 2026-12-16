package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanRequest // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.JourneyPlanResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PlanJourneyUseCase // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Callback facade for Swift journey planning (mirrors CoverageIosFacade).
 * Returns JSON so Swift can decode into its own JourneyPlanResponse without
 * colliding with the KMP type name. Never invents legs.
 */
class JourneyIosFacade {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    fun plan(
        useCase: PlanJourneyUseCase,
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
        departAt: String?,
        arriveBy: String?,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(
                JourneyPlanRequest(
                    fromLat = fromLat,
                    fromLon = fromLon,
                    toLat = toLat,
                    toLon = toLon,
                    departAt = departAt,
                    arriveBy = arriveBy,
                ),
            ).onSuccess { response ->
                callback(json.encodeToString(JourneyPlanResponse.serializer(), response), null)
            }.onFailure { throwable ->
                val message =
                    (throwable as? RepositoryException)?.error?.toJourneyUserMessage()
                        ?: (throwable.message ?: "Journey plan failed")
                callback(null, Exception(message))
            }
        }
    }
}

private fun AppError.toJourneyUserMessage(): String =
    when (this) {
        is AppError.Network -> message
        is AppError.Http -> "HTTP $status"
        is AppError.Serialization -> message
        is AppError.NotFound -> message
        is AppError.Offline -> message
        is AppError.Unknown -> message
    }
