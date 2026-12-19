package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingHttpDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingNetworkDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingParseDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageRegion // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.PublishedScheduleFeed // pragma: allowlist secret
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
                            ?: "Network failure"
                    callback(null, Exception(message))
                }
        }
    }

    fun fetchPublishedSchedules(
        useCase: GetCoverageUseCase,
        callback: (List<PublishedScheduleFeed>?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase()
                .onSuccess { snapshot -> callback(snapshot.publishedSchedules, null) }
                .onFailure { throwable ->
                    val message =
                        (throwable as? RepositoryException)?.error?.toUserMessage()
                            ?: "Network failure"
                    callback(null, Exception(message))
                }
        }
    }
}

private fun AppError.toUserMessage(): String =
    when (this) {
        is AppError.Network -> userFacingNetworkDetail(message)
        is AppError.Http -> "HTTP $status: ${userFacingHttpDetail(message)}"
        is AppError.Serialization -> userFacingParseDetail(message)
        is AppError.NotFound -> userFacingHttpDetail(message)
        is AppError.Offline -> userFacingNetworkDetail(message)
        is AppError.Unknown -> userFacingHttpDetail(message)
    }
