package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RealtimeRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret

class GetViewportVehiclesUseCase(
    private val repository: RealtimeRepository,
) {
    suspend operator fun invoke(
        bbox: String,
        routeId: String? = null,
    ): Result<BboxVehiclePositionsResponse> =
        repository.vehiclePositionsInBbox(bbox, routeId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { throwable ->
                val error =
                    (throwable as? RepositoryException)?.error
                        ?: AppError.Unknown(throwable.message ?: "Unknown error")
                Result.failure(RepositoryException(error, throwable))
            },
        )
}
