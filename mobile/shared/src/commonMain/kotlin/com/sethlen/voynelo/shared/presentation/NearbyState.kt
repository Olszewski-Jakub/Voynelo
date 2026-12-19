package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleFetch // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.NearbyStopsResponse // pragma: allowlist secret

sealed class NearbyUiState {
    data object Loading : NearbyUiState()

    data class Content(
        val fetch: ScheduleFetch<NearbyStopsResponse>,
    ) : NearbyUiState()

    data object Empty : NearbyUiState()

    data class Error(
        val error: AppError,
    ) : NearbyUiState()
}

sealed class NearbyAction {
    data class Refresh(
        val query: NearbyQuery,
    ) : NearbyAction()
}
