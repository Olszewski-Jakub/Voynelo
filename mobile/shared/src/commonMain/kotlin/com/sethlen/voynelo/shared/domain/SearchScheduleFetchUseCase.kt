package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret

class SearchScheduleFetchUseCase(
    private val repository: ScheduleRepository,
) {
    suspend operator fun invoke(
        q: String,
        limit: Int = SearchScheduleUseCase.DEFAULT_LIMIT,
        stopOffset: Int = 0,
        routeOffset: Int = 0,
    ): Result<ScheduleFetch<SearchResponse>> =
        repository.searchFetch(q, limit, stopOffset, routeOffset).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
