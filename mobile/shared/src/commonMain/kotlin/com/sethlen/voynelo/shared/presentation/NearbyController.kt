package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import at.florianschuster.control.Controller
import at.florianschuster.control.createController
import com.sethlen.voynelo.shared.domain.GetNearbyStopsUseCase // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flow

private sealed interface NearbyMutation {
    data object Loading : NearbyMutation

    data class Result(
        val state: NearbyUiState,
    ) : NearbyMutation
}

/** Control state machine for nearby stops — ViewModel-facing API for native UIs. */
fun CoroutineScope.createNearbyController(
    getNearby: GetNearbyStopsUseCase,
): Controller<NearbyAction, NearbyUiState> =
    createController<NearbyAction, NearbyMutation, NearbyUiState>(
        initialState = NearbyUiState.Loading,
        mutator = { action ->
            when (action) {
                is NearbyAction.Refresh ->
                    flow {
                        emit(NearbyMutation.Loading)
                        emit(NearbyMutation.Result(loadNearbyState(getNearby, action.query)))
                    }
            }
        },
        reducer = { mutation, _ ->
            when (mutation) {
                NearbyMutation.Loading -> NearbyUiState.Loading
                is NearbyMutation.Result -> mutation.state
            }
        },
    )
