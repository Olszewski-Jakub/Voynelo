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

/**
 * Local-only favourite destination. Never synced to a server.
 * Coordinates are published stop or labelled demo-pin coordinates, never a stored device fix.
 */
data class FavouriteDestination(
    val destinationId: String,
    val name: String,
    val stopId: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val sortOrder: Int = 0,
    val savedAtEpochMs: Long = 0L,
)
