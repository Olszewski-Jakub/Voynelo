package com.sethlen.voynelo.realtime // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.domain.FreshnessState // pragma: allowlist secret
import com.sethlen.voynelo.ingestion.ScheduleQueryService // pragma: allowlist secret
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class AlertQueryService(
    private val store: RealtimeFeedStore,
    private val providerScope: RealtimeProviderScope = RealtimeProviderScope { emptyList() },
    private val activityClock: AlertActivityClock = AlertActivityClock { Instant.now() },
    private val scheduleQueryService: ScheduleQueryService? = null,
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

        val now = activityClock.instant()
        var omittedOutsideWindow = 0
        val alerts =
            if (freshness == FreshnessState.STALE) {
                emptyList()
            } else {
                feed.alerts.mapNotNull { alert ->
                    if (!alert.isActiveAt(now)) {
                        omittedOutsideWindow += 1
                        return@mapNotNull null
                    }
                    val routeIds =
                        alert.informedRouteExternalIds.map {
                            CanonicalId.of(providerId, staticFeed, it).value
                        }
                    val stopIds =
                        alert.informedStopExternalIds.map {
                            CanonicalId.of(providerId, staticFeed, it).value
                        }
                    ServiceAlertDto(
                        entityId = alert.entityId,
                        cause = alert.cause,
                        effect = alert.effect,
                        headerText = alert.headerText,
                        descriptionText = alert.descriptionText,
                        routeIds = routeIds,
                        stopIds = stopIds,
                        activeStart = alert.activeStart,
                        activeEnd = alert.activeEnd,
                        freshness = freshness.name,
                        sourceTimestamp = feed.headerTimestamp,
                        receivedAt = feed.receivedAt,
                        provenance = PROVENANCE_SERVICE_ALERT,
                        informedRoutes = informedRoutes(routeIds),
                        informedStops = informedStops(stopIds),
                    )
                }
            }

        val notes =
            buildList {
                add("Alerts come from trusted local GTFS-RT protobuf only; live coverage is not claimed.")
                if (freshness == FreshnessState.STALE) {
                    add("Feed marked STALE against proposedMaxAgeSeconds; alerts withheld.")
                }
                if (omittedOutsideWindow > 0) {
                    add("$omittedOutsideWindow alert(s) omitted because the active period does not include the current time.")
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
        var omittedOutsideWindow = 0
        for (feed in feeds) {
            if (feed.freshness == FreshnessState.STALE) {
                withheldStale += 1
                continue
            }
            val mapped = alerts(feed.providerId, feed.feedId)
            omittedOutsideWindow +=
                mapped.notes
                    .firstOrNull { it.endsWith(" alert(s) omitted because the active period does not include the current time.") }
                    ?.substringBefore(' ')
                    ?.toIntOrNull()
                    ?: 0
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
                        sourceTimestamp = alert.sourceTimestamp,
                        receivedAt = alert.receivedAt,
                        provenance = alert.provenance,
                        informedRoutes = alert.informedRoutes,
                        informedStops = alert.informedStops,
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
                if (omittedOutsideWindow > 0) {
                    add("$omittedOutsideWindow alert(s) omitted because the active period does not include the current time.")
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


    private fun informedRoutes(routeIds: List<String>): List<AlertInformedRoute> {
        val schedule = scheduleQueryService ?: return emptyList()
        return routeIds.map { id ->
            val published = runCatching { schedule.publishedRouteIdentity(id) }.getOrNull()
            AlertInformedRoute(
                id = id,
                shortName = published?.shortName,
                longName = published?.longName,
                mode = published?.mode,
                color = published?.color,
                textColor = published?.textColor,
                agencyName = published?.agencyName,
                agencyUrl = published?.agencyUrl,
                agencyLang = published?.agencyLang,
                externalId = published?.externalId,
            )
        }
    }

    private fun informedStops(stopIds: List<String>): List<AlertInformedStop> {
        val schedule = scheduleQueryService ?: return emptyList()
        return stopIds.map { id ->
            val published = runCatching { schedule.publishedStopIdentity(id) }.getOrNull()
            AlertInformedStop(
                id = id,
                name = published?.name,
                stopCode = published?.stopCode,
                translatedStopName = published?.translatedStopName,
                externalId = published?.externalId,
            )
        }
    }

    companion object {
        const val MAX_DISRUPTIONS = 200
        const val PROVENANCE_SERVICE_ALERT = "gtfs-rt-service-alert"
    }
}

fun interface AlertActivityClock {
    fun instant(): Instant
}

internal fun AlertObservation.isActiveAt(now: Instant): Boolean {
    val periods =
        activePeriods.ifEmpty {
            if (activeStart == null && activeEnd == null) {
                emptyList()
            } else {
                listOf(AlertActivePeriod(activeStart, activeEnd))
            }
        }
    if (periods.isEmpty()) {
        return true
    }
    return periods.any { period ->
        val afterStart = period.start == null || !now.isBefore(period.start)
        val beforeEnd = period.end == null || now.isBefore(period.end)
        afterStart && beforeEnd
    }
}
