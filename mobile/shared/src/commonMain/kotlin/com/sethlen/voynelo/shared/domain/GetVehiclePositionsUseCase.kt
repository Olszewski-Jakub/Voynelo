package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

class GetVehiclePositionsUseCase(
    private val repository: RealtimeRepository,
) {
    suspend operator fun invoke(
        providerId: String,
        feedId: String,
    ): Result<VehiclePositionsResponse> =
        repository.vehiclePositions(providerId, feedId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
