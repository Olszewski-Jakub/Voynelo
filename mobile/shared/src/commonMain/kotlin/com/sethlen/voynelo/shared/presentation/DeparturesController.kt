package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import at.florianschuster.control.Controller
import at.florianschuster.control.createController
import com.sethlen.voynelo.shared.domain.GetStopDeparturesUseCase // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flow

private sealed interface DeparturesMutation {
    data object Loading : DeparturesMutation

    data class Result(
        val state: DeparturesUiState,
    ) : DeparturesMutation
}

/** Control state machine for stop departures — ViewModel-facing API for native UIs. */
fun CoroutineScope.createDeparturesController(
    getDepartures: GetStopDeparturesUseCase,
): Controller<DeparturesAction, DeparturesUiState> =
    createController<DeparturesAction, DeparturesMutation, DeparturesUiState>(
        initialState = DeparturesUiState.Loading,
        mutator = { action ->
            when (action) {
                is DeparturesAction.Refresh ->
                    flow {
                        emit(DeparturesMutation.Loading)
                        emit(DeparturesMutation.Result(loadDeparturesState(getDepartures, action.query)))
                    }
            }
        },
        reducer = { mutation, _ ->
            when (mutation) {
                DeparturesMutation.Loading -> DeparturesUiState.Loading
                is DeparturesMutation.Result -> mutation.state
            }
        },
    )
