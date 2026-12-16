package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.CoverageRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

class GetCoverageUseCase(
    private val repository: CoverageRepository,
) {
    suspend operator fun invoke(): Result<CoverageSnapshot> =
        repository.fetchCoverage().fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
