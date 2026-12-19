package com.sethlen.voynelo.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.GetVehiclePositionsUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RealtimeFeedProbe // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret

/**
 * Android realtime feed choice for the Ireland MVP shell.
 * Prefer a loaded default-region operator feed; otherwise keep the labelled Aurora demo.
 * Nearby maps never overlay a synthetic feed on operator stops.
 */
class RealtimeFeedResolver(
    private val getVehiclePositions: GetVehiclePositionsUseCase,
) {
    data class ResolvedVehicles(
        val feed: DemoRealtimeFeeds.FeedRef,
        val response: VehiclePositionsResponse,
    )

    suspend fun resolveLiveVehicles(): Result<ResolvedVehicles> {
        val preferred = DemoRealtimeFeeds.preferredVehicles
        val preferredResult = getVehiclePositions(preferred.providerId, preferred.feedId)
        preferredResult.getOrNull()?.let { response ->
            if (!RealtimeFeedProbe.isUnloaded(response)) {
                return Result.success(ResolvedVehicles(preferred, response))
            }
        }
        val demo = DemoRealtimeFeeds.vehicles
        return getVehiclePositions(demo.providerId, demo.feedId).map { ResolvedVehicles(demo, it) }
    }

    suspend fun resolveNearbyVehicles(stopProviderIds: Collection<String>): Result<ResolvedVehicles> {
        val operatorProviders =
            stopProviderIds.filterNot(ScheduleHonesty::looksSyntheticProvider).distinct()
        if (operatorProviders.size == 1) {
            val providerId = operatorProviders.single()
            val feed = DemoRealtimeFeeds.operatorVehicles(providerId)
            val result = getVehiclePositions(feed.providerId, feed.feedId)
            val response = result.getOrElse { return Result.failure(it) }
            if (RealtimeFeedProbe.isUnloaded(response)) {
                return Result.success(
                    ResolvedVehicles(
                        feed =
                            feed.copy(
                                note =
                                    "No GTFS-RT vehicle feed is loaded for $providerId. " +
                                        "Aurora demo vehicles are not overlaid on operator stops.",
                            ),
                        response = response,
                    ),
                )
            }
            return Result.success(ResolvedVehicles(feed, response))
        }
        val demo = DemoRealtimeFeeds.vehicles
        return getVehiclePositions(demo.providerId, demo.feedId).map { ResolvedVehicles(demo, it) }
    }
}
