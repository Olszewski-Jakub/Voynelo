package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import org.springframework.stereotype.Service

@Service
class AlertQueryService(
    private val store: RealtimeFeedStore,
    private val providerScope: RealtimeProviderScope = RealtimeProviderScope { emptyList() },
) {
    fun alerts(
        providerId: String,
        feedId: String,
    ): ServiceAlertsResponse {
        val feed =
            store.get(providerId, feedId)
                ?: return ServiceAlertsResponse(
                    providerId = providerId,
                    feedId = feedId,
                    freshness = FreshnessState.UNKNOWN.name,
                    sourceTimestamp = null,
                    receivedAt = null,
                    alerts = emptyList(),
                    notes =
                        listOf(
                            "No GTFS-RT service-alerts feed loaded for this provider/feed.",
                            "Live NTA polling is disabled; synthetic local packs only.",
                        ),
                )

        val staticFeed = feed.staticFeedRef ?: "schedules"
        val freshness =
            if (feed.freshness == FreshnessState.STALE) {
                FreshnessState.STALE
            } else {
                feed.freshness
            }

        val alerts =
            if (freshness == FreshnessState.STALE) {
                emptyList()
            } else {
                feed.alerts.map { alert ->
                    ServiceAlertDto(
                        entityId = alert.entityId,
                        cause = alert.cause,
                        effect = alert.effect,
                        headerText = alert.headerText,
                        descriptionText = alert.descriptionText,
                        routeIds =
                            alert.informedRouteExternalIds.map {
                                CanonicalId.of(providerId, staticFeed, it).value
                            },
                        stopIds =
                            alert.informedStopExternalIds.map {
                                CanonicalId.of(providerId, staticFeed, it).value
                            },
                        activeStart = alert.activeStart,
                        activeEnd = alert.activeEnd,
                        freshness = freshness.name,
                    )
                }
            }

        val notes =
            buildList {
                add("Alerts come from trusted local GTFS-RT protobuf only; live coverage is not claimed.")
                if (freshness == FreshnessState.STALE) {
                    add("Feed marked STALE against proposedMaxAgeSeconds; alerts withheld.")
                }
            }

        return ServiceAlertsResponse(
            providerId = providerId,
            feedId = feedId,
            freshness = freshness.name,
            sourceTimestamp = feed.headerTimestamp,
            receivedAt = feed.receivedAt,
            alerts = alerts,
            notes = notes,
        )
    }

    fun disruptions(
        routeId: String? = null,
        stopId: String? = null,
    ): DisruptionsResponse {
        val feeds = scopedAlertFeeds()
        if (feeds.isEmpty()) {
            return DisruptionsResponse(
                freshness = FreshnessState.UNKNOWN.name,
                alerts = emptyList(),
                feeds = emptyList(),
                notes =
                    listOf(
                        "No GTFS-RT service-alerts feed loaded.",
                        "Disruptions are unavailable, not all-clear.",
                        "Live NTA polling is disabled; synthetic local packs only.",
                    ),
            )
        }

        val routeFilter = routeId?.trim()?.takeIf { it.isNotEmpty() }
        val stopFilter = stopId?.trim()?.takeIf { it.isNotEmpty() }
        val alerts = mutableListOf<DisruptionAlertDto>()
        var withheldStale = 0
        for (feed in feeds) {
            if (feed.freshness == FreshnessState.STALE) {
                withheldStale += 1
                continue
            }
            val mapped = alerts(feed.providerId, feed.feedId)
            for (alert in mapped.alerts) {
                if (routeFilter != null && alert.routeIds.none { idMatches(routeFilter, it, it.substringAfterLast('/')) }) {
                    continue
                }
                if (stopFilter != null && alert.stopIds.none { idMatches(stopFilter, it, it.substringAfterLast('/')) }) {
                    continue
                }
                alerts +=
                    DisruptionAlertDto(
                        providerId = feed.providerId,
                        feedId = feed.feedId,
                        entityId = alert.entityId,
                        cause = alert.cause,
                        effect = alert.effect,
                        headerText = alert.headerText,
                        descriptionText = alert.descriptionText,
                        routeIds = alert.routeIds,
                        stopIds = alert.stopIds,
                        activeStart = alert.activeStart,
                        activeEnd = alert.activeEnd,
                        freshness = alert.freshness,
                    )
            }
        }

        val truncated = alerts.size > MAX_DISRUPTIONS
        val notes =
            buildList {
                add("Alerts come from trusted local GTFS-RT protobuf only; live coverage is not claimed.")
                if (withheldStale > 0) {
                    add("$withheldStale alerts feed(s) marked STALE; those alerts were withheld.")
                }
                if (truncated) {
                    add("Alert list truncated at $MAX_DISRUPTIONS.")
                }
            }
        return DisruptionsResponse(
            freshness = aggregateQueryFreshness(feeds),
            alerts = alerts.take(MAX_DISRUPTIONS),
            feeds = feeds.map { it.toSummary() },
            truncated = truncated,
            notes = notes,
        )
    }

    private fun scopedAlertFeeds(): List<ParsedRtFeed> {
        val all = store.alertFeeds()
        val preferred = providerScope.preferredProviderIds().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (preferred.isEmpty()) return all
        val preferredLoaded = all.filter { it.providerId in preferred }
        return preferredLoaded.ifEmpty { all }
    }

    companion object {
        const val MAX_DISRUPTIONS = 200
    }
}
