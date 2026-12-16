package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.CoverageRegion // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Callback facade for Swift, avoiding direct suspend bridging complexity in Phase 0.
 */
class CoverageIosFacade {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun fetch(
        useCase: GetCoverageUseCase,
        callback: (List<CoverageRegion>?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase()
                .onSuccess { snapshot -> callback(snapshot.regions, null) }
                .onFailure { throwable ->
                    val message =
                        (throwable as? RepositoryException)?.error?.let { err ->
                            when (err) {
                                is com.sethlen.voynelo.shared.domain.AppError.Network -> err.message // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.Http -> "HTTP ${err.status}" // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.Serialization -> err.message // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.NotFound -> err.message // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.Offline -> err.message // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.Unknown -> err.message // pragma: allowlist secret
                            }" // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.Serialization -> err.message // pragma: allowlist secret
                                is com.sethlen.voynelo.shared.domain.AppError.Unknown -> err.message // pragma: allowlist secret
                            }
                        } ?: (throwable.message ?: "Coverage request failed")
                    callback(null, Exception(message))
                }
        }
    }
}
