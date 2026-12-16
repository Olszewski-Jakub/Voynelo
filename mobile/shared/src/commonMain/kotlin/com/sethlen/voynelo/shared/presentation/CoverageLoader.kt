package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret

/** Pure suspend loader used by Control and by unit tests. */
suspend fun loadCoverageState(getCoverage: GetCoverageUseCase): CoverageUiState {
    val result = getCoverage()
    return result.fold(
        onSuccess = { coverage ->
            if (coverage.regions.isEmpty()) {
                CoverageUiState.Empty
            } else {
                CoverageUiState.Content(coverage)
            }
        },
        onFailure = { throwable ->
            val error =
                (throwable as? RepositoryException)?.error
                    ?: AppError.Unknown(throwable.message ?: "Unknown error")
            CoverageUiState.Error(error)
        },
    )
}
