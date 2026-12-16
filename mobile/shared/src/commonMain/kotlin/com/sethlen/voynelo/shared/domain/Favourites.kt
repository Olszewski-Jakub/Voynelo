package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Local-only favourite stop. Never synced to a server.
 */
data class FavouriteStop(
    val stopId: String,
    val name: String,
    val providerId: String? = null,
    val feedId: String? = null,
    val sortOrder: Int = 0,
    val savedAtEpochMs: Long = 0L,
)

/**
 * Local-only favourite route. Never synced to a server.
 */
data class FavouriteRoute(
    val routeId: String,
    val shortName: String? = null,
    val longName: String? = null,
    val providerId: String? = null,
    val feedId: String? = null,
    val sortOrder: Int = 0,
    val savedAtEpochMs: Long = 0L,
)
