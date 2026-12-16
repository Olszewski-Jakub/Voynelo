package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.StopDeparturesResponse // pragma: allowlist secret

sealed class DeparturesUiState {
    data object Loading : DeparturesUiState()

    data class Content(
        val fetch: ScheduleFetch<StopDeparturesResponse>,
    ) : DeparturesUiState()

    data object Empty : DeparturesUiState()

    data class Error(
        val error: AppError,
    ) : DeparturesUiState()
}

sealed class DeparturesAction {
    data class Refresh(
        val query: DeparturesQuery,
    ) : DeparturesAction()
}
