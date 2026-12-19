package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.ScheduleRepository // pragma: allowlist secret

class SearchScheduleUseCase(
    private val repository: ScheduleRepository,
) {
    suspend operator fun invoke(
        q: String,
        limit: Int = DEFAULT_LIMIT,
        stopOffset: Int = 0,
        routeOffset: Int = 0,
    ): Result<SearchResponse> =
        repository.search(q, limit, stopOffset, routeOffset).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )

    companion object {
        /** Shared search page size for Android and iOS. The API default remains 25. */
        const val DEFAULT_LIMIT = 100
        /** Matches the API search offset cap. */
        const val MAX_OFFSET = 10_000
    }
}
