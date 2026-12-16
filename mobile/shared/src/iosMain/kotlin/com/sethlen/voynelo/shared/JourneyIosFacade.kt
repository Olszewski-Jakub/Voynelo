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

/**
 * Callback facade for Swift journey planning (mirrors CoverageIosFacade).
 * Passes through honest ITINERARIES / NO_ROUTE / UNAVAILABLE; never invents legs.
 */
class JourneyIosFacade {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun plan(
        useCase: PlanJourneyUseCase,
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
        departAt: String?,
        arriveBy: String?,
        callback: (JourneyPlanResponse?, Exception?) -> Unit,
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
            ).onSuccess { response -> callback(response, null) }
                .onFailure { throwable ->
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
