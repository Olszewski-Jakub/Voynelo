package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.JourneyRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

class PlanJourneyUseCase(
    private val repository: JourneyRepository,
) {
    suspend operator fun invoke(request: JourneyPlanRequest): Result<JourneyPlanResponse> =
        repository.planJourney(request).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
