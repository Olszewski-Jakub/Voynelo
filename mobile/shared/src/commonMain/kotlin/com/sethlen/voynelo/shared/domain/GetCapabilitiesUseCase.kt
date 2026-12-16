package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.CapabilitiesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

class GetCapabilitiesUseCase(
    private val repository: CapabilitiesRepository,
) {
    suspend operator fun invoke(regionId: String): Result<CapabilitiesSnapshot> =
        repository.fetchCapabilities(regionId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
