package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import org.springframework.stereotype.Service

@Service
class AlertQueryService(
    private val store: RealtimeFeedStore,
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
}
