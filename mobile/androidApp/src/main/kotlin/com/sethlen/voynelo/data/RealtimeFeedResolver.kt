package com.sethlen.voynelo.data // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.BboxVehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.GetViewportVehiclesUseCase // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.RealtimeFeedProbe // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.VehiclePositionsResponse // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ViewportBbox // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.toVehiclePositions // pragma: allowlist secret

/**
 * Android realtime feed choice for the Ireland MVP shell.
 * Viewport queries use GET /v1/vehicles?bbox=. Prefer a loaded default-region
 * operator feed; otherwise keep the labelled Aurora demo. Nearby maps never
 * overlay a synthetic feed on operator stops.
 */
class RealtimeFeedResolver(
    private val getViewportVehicles: GetViewportVehiclesUseCase,
) {
    data class ResolvedVehicles(
        val feed: DemoRealtimeFeeds.FeedRef,
        val response: VehiclePositionsResponse,
    )

    suspend fun resolveLiveVehicles(
        lat: Double,
        lon: Double,
        radiusM: Int,
        bbox: String = ViewportBbox.around(lat, lon, radiusM),
    ): Result<ResolvedVehicles> {
        return getViewportVehicles(bbox).map { response ->
            val mapped = response.toVehiclePositions()
            ResolvedVehicles(feedFromBbox(response), mapped)
        }
    }

    suspend fun resolveNearbyVehicles(
        stopProviderIds: Collection<String>,
        lat: Double,
        lon: Double,
        radiusM: Int,
        bbox: String = ViewportBbox.around(lat, lon, radiusM),
    ): Result<ResolvedVehicles> {
        val bboxResult = getViewportVehicles(bbox)
        val bboxResponse = bboxResult.getOrElse { return Result.failure(it) }
        val operatorProviders =
            stopProviderIds.filterNot(ScheduleHonesty::looksSyntheticProvider).distinct()
        if (operatorProviders.size == 1) {
            val providerId = operatorProviders.single()
            val feed = DemoRealtimeFeeds.operatorVehicles(providerId)
            val operatorLoaded = bboxResponse.feeds.any { it.providerId == providerId }
            if (!operatorLoaded) {
                return Result.success(
                    ResolvedVehicles(
                        feed =
                            feed.copy(
                                note =
                                    "No GTFS-RT vehicle feed is loaded for $providerId. " +
                                        "Aurora demo vehicles are not overlaid on operator stops.",
                            ),
                        response =
                            VehiclePositionsResponse(
                                providerId = providerId,
                                feedId = feed.feedId,
                                freshness = "UNKNOWN",
                                notes =
                                    listOf(
                                        "No GTFS-RT vehicle-positions feed loaded for this provider/feed.",
                                        "Aurora demo vehicles are not overlaid on operator stops.",
                                    ),
                            ),
                    ),
                )
            }
            return Result.success(
                ResolvedVehicles(feed, bboxResponse.toVehiclePositions(listOf(providerId))),
            )
        }
        return Result.success(
            ResolvedVehicles(feedFromBbox(bboxResponse), bboxResponse.toVehiclePositions()),
        )
    }

    private fun feedFromBbox(response: BboxVehiclePositionsResponse): DemoRealtimeFeeds.FeedRef {
        val operatorFeeds = response.feeds.filterNot { ScheduleHonesty.looksSyntheticProvider(it.providerId) }
        val lead = operatorFeeds.firstOrNull() ?: response.feeds.firstOrNull()
        return when {
            lead == null && RealtimeFeedProbe.isUnloaded(response) ->
                DemoRealtimeFeeds.FeedRef(
                    providerId = "viewport",
                    feedId = "vehicle-positions",
                    label = "Viewport vehicles",
                    note =
                        "No GTFS-RT vehicle-positions feed loaded for this viewport. " +
                            "Missing GPS means no marker.",
                )
            lead != null && !ScheduleHonesty.looksSyntheticProvider(lead.providerId) ->
                DemoRealtimeFeeds.operatorVehicles(lead.providerId).copy(
                    note =
                        DemoRealtimeFeeds.operatorVehicles(lead.providerId).note +
                            " Viewport ${response.bbox}.",
                )
            else ->
                DemoRealtimeFeeds.vehicles.copy(
                    note =
                        DemoRealtimeFeeds.vehicles.note +
                            " Viewport around the College Green demo pin (${response.bbox}).",
                )
        }
    }
}
