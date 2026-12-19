package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.RepositoryException // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.AppError // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.DisruptionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetDisruptionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetServiceAlertsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ServiceAlertsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingHttpDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingNetworkDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingParseDetail // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Callback facade for Swift realtime surfaces (mirrors JourneyIosFacade).
 * Returns JSON so Swift can decode into its own models without KMP type collisions.
 * Never invents vehicle GPS — SharedSdk already drops non-finite coordinates.
 */
class RealtimeIosFacade {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    fun vehiclePositions(
        useCase: GetVehiclePositionsUseCase,
        providerId: String,
        feedId: String,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(providerId, feedId)
                .onSuccess { response ->
                    callback(json.encodeToString(VehiclePositionsResponse.serializer(), response), null)
                }.onFailure { throwable ->
                    callback(null, Exception(throwable.toRealtimeUserMessage()))
                }
        }
    }

    fun serviceAlerts(
        useCase: GetServiceAlertsUseCase,
        providerId: String,
        feedId: String,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(providerId, feedId)
                .onSuccess { response ->
                    callback(json.encodeToString(ServiceAlertsResponse.serializer(), response), null)
                }.onFailure { throwable ->
                    callback(null, Exception(throwable.toRealtimeUserMessage()))
                }
        }
    }

    fun vehiclePositionsInBbox(
        useCase: GetViewportVehiclesUseCase,
        bbox: String,
        routeId: String,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(bbox, routeId.ifBlank { null })
                .onSuccess { response ->
                    callback(json.encodeToString(BboxVehiclePositionsResponse.serializer(), response), null)
                }.onFailure { throwable ->
                    callback(null, Exception(throwable.toRealtimeUserMessage()))
                }
        }
    }

    fun disruptions(
        useCase: GetDisruptionsUseCase,
        routeId: String,
        stopId: String,
        callback: (String?, Exception?) -> Unit,
    ) {
        scope.launch {
            useCase(routeId.ifBlank { null }, stopId.ifBlank { null })
                .onSuccess { response ->
                    callback(json.encodeToString(DisruptionsResponse.serializer(), response), null)
                }.onFailure { throwable ->
                    callback(null, Exception(throwable.toRealtimeUserMessage()))
                }
        }
    }
}

private fun Throwable.toRealtimeUserMessage(): String =
    (this as? RepositoryException)?.error?.toRealtimeUserMessage()
        ?: "Network failure"

private fun AppError.toRealtimeUserMessage(): String =
    when (this) {
        is AppError.Network -> userFacingNetworkDetail(message)
        is AppError.Http -> "HTTP $status: ${userFacingHttpDetail(message)}"
        is AppError.Serialization -> userFacingParseDetail(message)
        is AppError.NotFound -> userFacingHttpDetail(message)
        is AppError.Offline -> userFacingNetworkDetail(message)
        is AppError.Unknown -> userFacingHttpDetail(message)
    }
