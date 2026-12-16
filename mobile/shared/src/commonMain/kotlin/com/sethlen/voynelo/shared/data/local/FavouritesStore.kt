package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

/**
 * Local-only favourites persistence boundary.
 * Phase 0 ships an in-memory store; Room-backed implementation is wired when KSP
 * codegen is available on all targets. Data never leaves the device.
 */
interface FavouritesStore {
    suspend fun listStopIds(): List<String>

    suspend fun addStop(id: String)

    suspend fun removeStop(id: String)
}

class InMemoryFavouritesStore : FavouritesStore {
    private val stops = linkedSetOf<String>()

    override suspend fun listStopIds(): List<String> = stops.toList()

    override suspend fun addStop(id: String) {
        stops += id
    }

    override suspend fun removeStop(id: String) {
        stops -= id
    }
}
