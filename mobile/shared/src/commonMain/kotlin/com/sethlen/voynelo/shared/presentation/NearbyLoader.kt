package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret

suspend fun loadNearbyState(
    getNearby: GetNearbyStopsUseCase,
    query: NearbyQuery,
): NearbyUiState {
    val result = getNearby(query)
    return result.fold(
        onSuccess = { fetch ->
            if (fetch.data.stops.isEmpty()) {
                NearbyUiState.Empty
            } else {
                NearbyUiState.Content(fetch)
            }
        },
        onFailure = { throwable ->
            val error =
                (throwable as? RepositoryException)?.error
                    ?: AppError.Unknown(throwable.message ?: "Unknown error")
            NearbyUiState.Error(error)
        },
    )
}
