package com.sethlen.voynelo.shared.presentation // pragma: allowlist secret

import at.florianschuster.control.Controller
import at.florianschuster.control.createController
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flow

private sealed interface CoverageMutation {
    data object Loading : CoverageMutation

    data class Result(
        val state: CoverageUiState,
    ) : CoverageMutation
}

/**
 * Control state machine for coverage. Verified against control-core 2.1.0.
 */
fun CoroutineScope.createCoverageController(
    getCoverage: GetCoverageUseCase,
): Controller<CoverageAction, CoverageUiState> =
    createController<CoverageAction, CoverageMutation, CoverageUiState>(
        initialState = CoverageUiState.Loading,
        mutator = { action ->
            when (action) {
                CoverageAction.Refresh ->
                    flow {
                        emit(CoverageMutation.Loading)
                        emit(CoverageMutation.Result(loadCoverageState(getCoverage)))
                    }
            }
        },
        reducer = { mutation, _ ->
            when (mutation) {
                CoverageMutation.Loading -> CoverageUiState.Loading
                is CoverageMutation.Result -> mutation.state
            }
        },
    )
