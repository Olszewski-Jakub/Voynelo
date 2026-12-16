package com.sethlen.voynelo.shared.data.local // pragma: allowlist secret

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Multiplatform stubs for last-fetched schedule cache.
 * Not wired to a Database/DAO yet — KSP codegen across android/ios is a
 * follow-up. Prefer [InMemoryScheduleCache] until then.
 */
@Entity(tableName = "cached_nearby")
data class CachedNearbyEntity(
    @PrimaryKey val queryKey: String,
    val payloadJson: String,
    val fetchedAtEpochMs: Long,
)

@Entity(tableName = "cached_departures")
data class CachedDeparturesEntity(
    @PrimaryKey val queryKey: String,
    val payloadJson: String,
    val fetchedAtEpochMs: Long,
)
