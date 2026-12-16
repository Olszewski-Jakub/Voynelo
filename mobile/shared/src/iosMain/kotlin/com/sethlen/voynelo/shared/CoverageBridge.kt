package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.CoverageSnapshot // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetCoverageUseCase // pragma: allowlist secret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class CoverageBridge : KoinComponent {
    private val getCoverage: GetCoverageUseCase by inject()

    suspend fun fetchCoverage(): CoverageSnapshot =
        withContext(Dispatchers.Default) {
            getCoverage().getOrElse { throwable ->
                throw CoverageBridgeException(throwable.message ?: "Coverage request failed")
            }
        }
}

class CoverageBridgeException(message: String) : Exception(message)

fun AppError.message(): String =
    when (this) {
        is AppError.Network -> message
        is AppError.Http -> "HTTP $status: $message"
        is AppError.Serialization -> message
        is AppError.NotFound -> message
        is AppError.Offline -> message
        is AppError.Unknown -> message
    }
