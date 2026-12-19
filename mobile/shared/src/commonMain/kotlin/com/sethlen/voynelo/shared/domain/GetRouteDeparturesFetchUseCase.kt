package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret

class GetRouteDeparturesFetchUseCase(
    private val repository: ScheduleRepository,
) {
    suspend operator fun invoke(
        providerId: String,
        feedId: String,
        externalId: String,
        serviceDate: String? = null,
    ): Result<ScheduleFetch<RouteDeparturesResponse>> =
        repository.routeDeparturesFetch(providerId, feedId, externalId, serviceDate).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
