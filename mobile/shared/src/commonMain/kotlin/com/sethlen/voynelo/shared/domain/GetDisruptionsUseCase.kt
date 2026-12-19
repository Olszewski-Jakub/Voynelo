package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

class GetDisruptionsUseCase(
    private val repository: RealtimeRepository,
) {
    suspend operator fun invoke(
        routeId: String? = null,
        stopId: String? = null,
    ): Result<DisruptionsResponse> =
        repository.disruptions(routeId, stopId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
