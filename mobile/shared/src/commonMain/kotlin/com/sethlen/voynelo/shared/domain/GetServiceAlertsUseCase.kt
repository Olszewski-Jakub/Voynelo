package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

/** Disruptions capability — backed by GET /v1/alerts/{providerId}/{feedId}. */
class GetServiceAlertsUseCase(
    private val repository: RealtimeRepository,
) {
    suspend operator fun invoke(
        providerId: String,
        feedId: String,
    ): Result<ServiceAlertsResponse> =
        repository.serviceAlerts(providerId, feedId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
