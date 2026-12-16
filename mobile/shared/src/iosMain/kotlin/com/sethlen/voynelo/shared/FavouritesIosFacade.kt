package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.data.local.FavouritesRepository // pragma: allowlist secret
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
}
