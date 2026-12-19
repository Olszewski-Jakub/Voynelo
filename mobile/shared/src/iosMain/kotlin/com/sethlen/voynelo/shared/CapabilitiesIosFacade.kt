package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CapabilitiesSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCapabilitiesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingHttpDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingNetworkDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingParseDetail // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope // pragma: allowlist secret
import kotlinx.coroutines.Dispatchers // pragma: allowlist secret
import kotlinx.coroutines.SupervisorJob // pragma: allowlist secret
import kotlinx.coroutines.launch // pragma: allowlist secret

/**
 * Callback facade for Swift capabilities. Region ids come from coverage, not a hardcoded country.
 */
class CapabilitiesIosFacade {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun fetch(
        useCase: GetCapabilitiesUseCase,
        regionId: String,
        callback: (CapabilitiesSnapshot?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(regionId)
                .onSuccess { snapshot -> callback(snapshot, null) }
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
