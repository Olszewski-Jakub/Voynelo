package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageRegion // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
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
                        (throwable as? RepositoryException)?.error?.toUserMessage()
                            ?: (throwable.message ?: "Coverage request failed")
                    callback(null, Exception(message))
                }
        }
    }
}

private fun AppError.toUserMessage(): String =
    when (this) {
        is AppError.Network -> message
        is AppError.Http -> "HTTP $status"
        is AppError.Serialization -> message
        is AppError.NotFound -> message
        is AppError.Offline -> message
        is AppError.Unknown -> message
    }
