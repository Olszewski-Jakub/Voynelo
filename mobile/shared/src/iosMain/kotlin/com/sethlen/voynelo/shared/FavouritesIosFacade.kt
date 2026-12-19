package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteDestination // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteRoute // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.FavouriteStop // pragma: allowlist secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Thin Swift-facing facade for local favourites. Data never leaves the device.
 */
class FavouritesIosFacade(
    private val repository: FavouritesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun observeStops(onChange: (List<FavouriteStop>) -> Unit) {
        scope.launch {
            repository.observeStops().collectLatest(onChange)
        }
    }

    fun observeRoutes(onChange: (List<FavouriteRoute>) -> Unit) {
        scope.launch {
            repository.observeRoutes().collectLatest(onChange)
        }
    }

    fun observeDestinations(onChange: (List<FavouriteDestination>) -> Unit) {
        scope.launch {
            repository.observeDestinations().collectLatest(onChange)
        }
    }

    fun addStop(
        stopId: String,
        name: String,
        providerId: String?,
        feedId: String?,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.addStop(stopId, name, providerId, feedId) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "addStop failed")) }
        }
    }

    fun removeStop(
        stopId: String,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.removeStop(stopId) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "removeStop failed")) }
        }
    }

    fun toggleStop(
        stopId: String,
        name: String,
        providerId: String?,
        feedId: String?,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching {
                if (repository.isStopFavourite(stopId)) {
                    repository.removeStop(stopId)
                } else {
                    repository.addStop(stopId, name, providerId, feedId)
                }
            }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "toggleStop failed")) }
        }
    }

    fun addRoute(
        routeId: String,
        shortName: String?,
        longName: String?,
        providerId: String?,
        feedId: String?,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.addRoute(routeId, shortName, longName, providerId, feedId) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "addRoute failed")) }
        }
    }

    fun removeRoute(
        routeId: String,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.removeRoute(routeId) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "removeRoute failed")) }
        }
    }

    fun reorderStops(
        orderedIds: List<String>,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.reorderStops(orderedIds) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "reorderStops failed")) }
        }
    }

    fun reorderRoutes(
        orderedIds: List<String>,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.reorderRoutes(orderedIds) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "reorderRoutes failed")) }
        }
    }

    fun addDestination(
        destinationId: String,
        name: String,
        stopId: String?,
        lat: Double?,
        lon: Double?,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.addDestination(destinationId, name, stopId, lat, lon) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "addDestination failed")) }
        }
    }

    fun removeDestination(
        destinationId: String,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.removeDestination(destinationId) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "removeDestination failed")) }
        }
    }

    fun reorderDestinations(
        orderedIds: List<String>,
        callback: (Exception?) -> Unit,
    ) {
        scope.launch {
            runCatching { repository.reorderDestinations(orderedIds) }
                .onSuccess { callback(null) }
                .onFailure { callback(Exception(it.message ?: "reorderDestinations failed")) }
        }
    }
}
