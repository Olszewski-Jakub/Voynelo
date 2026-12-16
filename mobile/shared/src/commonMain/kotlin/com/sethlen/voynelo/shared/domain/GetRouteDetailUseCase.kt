package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret

class GetRouteDetailUseCase(
    private val repository: ScheduleRepository,
) {
    suspend operator fun invoke(
        providerId: String,
        feedId: String,
        externalId: String,
    ): Result<RouteDetail> =
        repository.routeDetail(providerId, feedId, externalId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
