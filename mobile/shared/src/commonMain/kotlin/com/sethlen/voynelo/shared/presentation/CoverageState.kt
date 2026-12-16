package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageSnapshot // pragma: allowlist secret

sealed class CoverageUiState {
    data object Loading : CoverageUiState()

    data class Content(
        val coverage: CoverageSnapshot,
    ) : CoverageUiState()

    data object Empty : CoverageUiState()

    data class Error(
        val error: AppError,
    ) : CoverageUiState()
}

sealed class CoverageAction {
    data object Refresh : CoverageAction()
}
