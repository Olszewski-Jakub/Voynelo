package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

/**
 * Narrow stop-id favourites boundary retained for early callers.
 * Prefer [FavouritesRepository] for stop/route CRUD with metadata.
 * Data never leaves the device.
 */
interface FavouritesStore {
    suspend fun listStopIds(): List<String>

    suspend fun addStop(id: String)

    suspend fun removeStop(id: String)
}

class FavouritesStoreAdapter(
    private val repository: FavouritesRepository,
) : FavouritesStore {
    override suspend fun listStopIds(): List<String> = repository.listStops().map { it.stopId }

    override suspend fun addStop(id: String) {
        repository.addStop(stopId = id, name = id)
    }

    override suspend fun removeStop(id: String) {
        repository.removeStop(id)
    }
}

@Deprecated("Use InMemoryFavouritesRepository", replaceWith = ReplaceWith("InMemoryFavouritesRepository"))
class InMemoryFavouritesStore : FavouritesStore {
    private val delegate = InMemoryFavouritesRepository()

    override suspend fun listStopIds(): List<String> = FavouritesStoreAdapter(delegate).listStopIds()

    override suspend fun addStop(id: String) = FavouritesStoreAdapter(delegate).addStop(id)

    override suspend fun removeStop(id: String) = FavouritesStoreAdapter(delegate).removeStop(id)
}
