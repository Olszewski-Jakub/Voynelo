package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DeparturesQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret

suspend fun loadDeparturesState(
    getDepartures: GetStopDeparturesUseCase,
    query: DeparturesQuery,
): DeparturesUiState {
    val result = getDepartures(query)
    return result.fold(
        onSuccess = { fetch ->
            if (fetch.data.departures.isEmpty()) {
                DeparturesUiState.Empty
            } else {
                DeparturesUiState.Content(fetch)
            }
        },
        onFailure = { throwable ->
            val error =
                (throwable as? RepositoryException)?.error
                    ?: AppError.Unknown(throwable.message ?: "Unknown error")
            DeparturesUiState.Error(error)
        },
    )
}
