package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret

class GetRouteDetailFetchUseCase(
    private val repository: ScheduleRepository,
) {
    suspend operator fun invoke(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
        directionOffset: Int = 0,
        shapeOffset: Int = 0,
        stopOffset: Int = 0,
    ): Result<ScheduleFetch<RouteDetail>> =
        repository.routeDetailFetch(
            providerId,
            feedId,
            externalId,
            serviceDate,
            directionOffset,
            shapeOffset,
            stopOffset,
        ).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
