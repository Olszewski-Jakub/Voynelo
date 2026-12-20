package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Service
import java.sql.ResultSet
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class ScheduleNotFoundException(
    message: String,
) : RuntimeException(message)

@Service
class ScheduleQueryService(
    private val jdbcTemplate: JdbcTemplate,
    private val publishedScheduleScope: PublishedScheduleScope,
) : PublishedTripCalendar {
    override fun currentServiceDate(
        providerId: String,
        feedId: String,
    ): LocalDate {
        val zoneId =
            jdbcTemplate.query(
                """
                SELECT coalesce(
                         (SELECT CASE
                            WHEN count(DISTINCT nullif(btrim(a.agency_timezone), '')) = 1
                            THEN min(nullif(btrim(a.agency_timezone), ''))
                          END
                          FROM gtfs_agencies a
                          WHERE a.snapshot_id = snap.id),
                         'UTC'
                       ) AS time_zone
                FROM gtfs_snapshots snap
                WHERE snap.status = 'PUBLISHED'
                  AND snap.provider_id = ?
                  AND snap.feed_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ -> rs.getString("time_zone") },
                providerId,
                feedId,
            ).firstOrNull() ?: "UTC"
        val zone =
            runCatching { ZoneId.of(zoneId) }
                .getOrDefault(java.time.ZoneOffset.UTC)
        return LocalDate.now(zone)
    }

    override fun tripOperates(
        providerId: String,
        feedId: String,
        tripExternalId: String,
        serviceDate: LocalDate,
    ): Boolean? {
        val rows =
            jdbcTemplate.query(
                """
                SELECT t.service_id, snap.id AS snapshot_id
                FROM gtfs_trips t
                JOIN gtfs_snapshots snap ON snap.id = t.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND snap.provider_id = ?
                  AND snap.feed_id = ?
                  AND t.trip_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ -> rs.getString("service_id") to rs.getObject("snapshot_id", UUID::class.java) },
                providerId,
                feedId,
                tripExternalId,
            )
        val row = rows.firstOrNull() ?: return null
        return row.first in activeServiceIds(row.second, serviceDate)
    }

    fun nearbyStops(
        lat: Double,
        lon: Double,
        radiusM: Int,
        limit: Int = 50,
    ): NearbyStopsResponse {
        require(lat in -90.0..90.0) { "lat must be between -90 and 90" }
        require(lon in -180.0..180.0) { "lon must be between -180 and 180" }
        require(radiusM in 1..50_000) { "radiusM must be between 1 and 50000" }
        require(limit in 1..200) { "limit must be between 1 and 200" }

        val (providerClause, providerArgs) = publishedScheduleScope.sqlAndArgs()
        val nearbyArgs = mutableListOf<Any>(lon, lat, lon, lat, radiusM.toDouble())
        nearbyArgs.addAll(providerArgs)
        nearbyArgs += limit

        val stops =
            jdbcTemplate.query(
                """
                SELECT s.canonical_id, s.stop_id, s.stop_name, s.stop_lat, s.stop_lon,
                       s.platform_code, s.stop_code, snap.id AS snapshot_id, snap.provider_id, snap.feed_id,
                       ${translatedStopNameSql()} AS translated_stop_name,
                       coalesce(
                       (
                         SELECT CASE
                           WHEN count(DISTINCT nullif(btrim(a.agency_timezone), '')) = 1
                           THEN min(nullif(btrim(a.agency_timezone), ''))
                         END
                         FROM gtfs_stop_times stz
                         JOIN gtfs_trips tz ON tz.snapshot_id = stz.snapshot_id AND tz.trip_id = stz.trip_id
                         JOIN gtfs_routes rz ON rz.snapshot_id = tz.snapshot_id AND rz.route_id = tz.route_id
                         JOIN gtfs_agencies a
                           ON a.snapshot_id = rz.snapshot_id
                          AND (
                            a.agency_id = rz.agency_id
                            OR (
                              rz.agency_id IS NULL
                              AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = rz.snapshot_id) = 1
                            )
                          )
                         WHERE stz.snapshot_id = s.snapshot_id
                           AND stz.stop_id = s.stop_id
                       ),
                       (SELECT CASE WHEN count(*) = 1 THEN min(nullif(btrim(agency_timezone), '')) END
                          FROM gtfs_agencies only_stop
                         WHERE only_stop.snapshot_id = s.snapshot_id)
                       ) AS time_zone,
                       ST_Distance(s.location, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography) AS distance_m
                FROM gtfs_stops s
                JOIN gtfs_snapshots snap ON snap.id = s.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND s.location IS NOT NULL
                  AND ST_DWithin(
                        s.location,
                        ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography,
                        ?
                      )
                  $providerClause
                ORDER BY distance_m ASC, s.stop_name ASC
                LIMIT ?
                """.trimIndent(),
                { rs, _ ->
                    NearbyStop(
                        id = rs.getString("canonical_id"),
                        externalId = rs.getString("stop_id"),
                        name = rs.getString("stop_name"),
                        lat = rs.getObject("stop_lat") as Double?,
                        lon = rs.getObject("stop_lon") as Double?,
                        distanceM = rs.getDouble("distance_m"),
                        providerId = rs.getString("provider_id"),
                        feedId = rs.getString("feed_id"),
                        platformCode = publishedPlatform(rs.getString("platform_code")),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                        timeZone = rs.getString("time_zone"),
                        snapshotId = rs.getObject("snapshot_id", UUID::class.java)?.toString(),
                    )
                },
                *nearbyArgs.toTypedArray(),
            )

        return NearbyStopsResponse(lat = lat, lon = lon, radiusM = radiusM, stops = stops)
    }

    fun search(
        query: String,
        limit: Int = 25,
        stopOffset: Int = 0,
        routeOffset: Int = 0,
    ): SearchResponse {
        val q = query.trim()
        require(q.length in 1..100) { "q must be between 1 and 100 characters" }
        require(limit in 1..100) { "limit must be between 1 and 100" }
        require(stopOffset in 0..MAX_SEARCH_OFFSET) { "stopOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        require(routeOffset in 0..MAX_SEARCH_OFFSET) { "routeOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        val like = "%${q.lowercase()}%"
        val (providerClause, providerArgs) = publishedScheduleScope.sqlAndArgs()

        val fetchLimit = limit + 1
        val stopArgs = mutableListOf<Any>(like, like, like, like, like)
        stopArgs.addAll(providerArgs)
        stopArgs += fetchLimit
        stopArgs += stopOffset

        val stopRows =
            jdbcTemplate.query(
                """
                SELECT s.canonical_id, s.stop_id, s.stop_name, s.stop_lat, s.stop_lon, s.platform_code, s.stop_code,
                       snap.id AS snapshot_id, snap.provider_id, snap.feed_id,
                       ${translatedStopNameSql()} AS translated_stop_name,
                       coalesce(
                       (
                         SELECT CASE
                           WHEN count(DISTINCT nullif(btrim(a.agency_timezone), '')) = 1
                           THEN min(nullif(btrim(a.agency_timezone), ''))
                         END
                         FROM gtfs_stop_times stz
                         JOIN gtfs_trips tz ON tz.snapshot_id = stz.snapshot_id AND tz.trip_id = stz.trip_id
                         JOIN gtfs_routes rz ON rz.snapshot_id = tz.snapshot_id AND rz.route_id = tz.route_id
                         JOIN gtfs_agencies a
                           ON a.snapshot_id = rz.snapshot_id
                          AND (
                            a.agency_id = rz.agency_id
                            OR (
                              rz.agency_id IS NULL
                              AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = rz.snapshot_id) = 1
                            )
                          )
                         WHERE stz.snapshot_id = s.snapshot_id
                           AND stz.stop_id = s.stop_id
                       ),
                       (SELECT CASE WHEN count(*) = 1 THEN min(nullif(btrim(agency_timezone), '')) END
                          FROM gtfs_agencies only_stop
                         WHERE only_stop.snapshot_id = s.snapshot_id)
                       ) AS time_zone
                FROM gtfs_stops s
                JOIN gtfs_snapshots snap ON snap.id = s.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND (
                    lower(s.stop_name) LIKE ?
                    OR lower(s.stop_id) LIKE ?
                    OR lower(s.canonical_id) LIKE ?
                    OR lower(coalesce(s.stop_code, '')) LIKE ?
                    OR lower(coalesce(${translatedStopNameSql()}, '')) LIKE ?
                  )
                  $providerClause
                ORDER BY s.stop_name ASC
                LIMIT ? OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    SearchStopHit(
                        id = rs.getString("canonical_id"),
                        name = rs.getString("stop_name"),
                        lat = rs.getObject("stop_lat") as Double?,
                        lon = rs.getObject("stop_lon") as Double?,
                        providerId = rs.getString("provider_id"),
                        feedId = rs.getString("feed_id"),
                        externalId = publishedPlatform(rs.getString("stop_id")),
                        platformCode = publishedPlatform(rs.getString("platform_code")),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        timeZone = rs.getString("time_zone"),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                        snapshotId = rs.getObject("snapshot_id", UUID::class.java)?.toString(),
                    )
                },
                *stopArgs.toTypedArray(),
            )

        val routeArgs = mutableListOf<Any>(like, like, like, like)
        routeArgs.addAll(providerArgs)
        routeArgs += fetchLimit
        routeArgs += routeOffset

        val routeRows =
            jdbcTemplate.query(
                """
                SELECT r.canonical_id, r.route_id, r.route_short_name, r.route_long_name, r.route_type,
                       r.route_color, r.route_text_color,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                       (SELECT a.agency_lang FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_lang,
                       snap.id AS snapshot_id, snap.provider_id, snap.feed_id,
                       coalesce(
                         (SELECT nullif(btrim(a.agency_timezone), '') FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id
                             AND (
                               a.agency_id = r.agency_id
                               OR (
                                 r.agency_id IS NULL
                                 AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = r.snapshot_id) = 1
                               )
                             )
                           LIMIT 1),
                         'UTC'
                       ) AS time_zone
                FROM gtfs_routes r
                JOIN gtfs_snapshots snap ON snap.id = r.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND (
                    lower(coalesce(r.route_short_name, '')) LIKE ?
                    OR lower(coalesce(r.route_long_name, '')) LIKE ?
                    OR lower(r.route_id) LIKE ?
                    OR lower(r.canonical_id) LIKE ?
                  )
                  $providerClause
                ORDER BY coalesce(r.route_short_name, r.route_long_name, r.route_id) ASC
                LIMIT ? OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    SearchRouteHit(
                        id = rs.getString("canonical_id"),
                        shortName = rs.getString("route_short_name"),
                        longName = rs.getString("route_long_name"),
                        routeType = rs.getInt("route_type"),
                        providerId = rs.getString("provider_id"),
                        feedId = rs.getString("feed_id"),
                        externalId = publishedPlatform(rs.getString("route_id")),
                        mode = GtfsRouteMode.of(rs.getInt("route_type")),
                        timeZone = rs.getString("time_zone"),
                        color = publishedRouteColor(rs.getString("route_color")),
                        textColor = publishedRouteColor(rs.getString("route_text_color")),
                        agencyName = publishedPlatform(rs.getString("agency_name")),
                        agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                        agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                        snapshotId = rs.getObject("snapshot_id", UUID::class.java)?.toString(),
                    )
                },
                *routeArgs.toTypedArray(),
            )

        return SearchResponse(
            query = q,
            stops = stopRows.take(limit),
            routes = routeRows.take(limit),
            stopsTruncated = stopRows.size > limit,
            routesTruncated = routeRows.size > limit,
        )
    }

    fun routeById(
        id: String,
        serviceDate: LocalDate? = null,
    ): RouteDetailResponse = routeById(id, serviceDate, 0, 0, 0)

    fun routeById(
        id: String,
        serviceDate: LocalDate?,
        directionOffset: Int,
        shapeOffset: Int,
    ): RouteDetailResponse = routeById(id, serviceDate, directionOffset, shapeOffset, 0)

    fun routeById(
        id: String,
        serviceDate: LocalDate?,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): RouteDetailResponse {
        require(directionOffset in 0..MAX_SEARCH_OFFSET) { "directionOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        require(shapeOffset in 0..MAX_SEARCH_OFFSET) { "shapeOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        require(stopOffset in 0..MAX_SEARCH_OFFSET) { "stopOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        val canonical = CanonicalId.parse(id)
        val routes =
            jdbcTemplate.query(
                """
                SELECT r.canonical_id, r.route_id, r.route_short_name, r.route_long_name, r.route_desc,
                       r.route_type, r.route_color, r.route_text_color, r.agency_id,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                       (SELECT a.agency_lang FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_lang,
                       snap.provider_id, snap.feed_id, snap.id AS snapshot_id,
                       coalesce(
                         (SELECT nullif(btrim(a.agency_timezone), '') FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id
                             AND (
                               a.agency_id = r.agency_id
                               OR (
                                 r.agency_id IS NULL
                                 AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = r.snapshot_id) = 1
                               )
                             )
                           LIMIT 1),
                         'UTC'
                       ) AS time_zone
                FROM gtfs_routes r
                JOIN gtfs_snapshots snap ON snap.id = r.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND r.canonical_id = ?
                LIMIT 1
                """.trimIndent(),
                routeDetailMapper(),
                canonical.value,
            )
        val route =
            routes.firstOrNull()
                ?: throw ScheduleNotFoundException("Route '${canonical.value}' not found")
        val zone =
            runCatching { ZoneId.of(route.timeZone ?: "UTC") }
                .getOrDefault(java.time.ZoneOffset.UTC)
        val date = serviceDate ?: LocalDate.now(zone)
        val loaded = loadRouteDirections(route, date, directionOffset, shapeOffset, stopOffset)
        return route.copy(
            serviceDate = date,
            timeZone = zone.id,
            directions = loaded.directions,
            directionsTruncated = loaded.truncated,
        )
    }

    fun routeDepartures(
        routeId: String,
        serviceDate: LocalDate? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): RouteDeparturesResponse {
        val canonical = CanonicalId.parse(routeId)
        require(limit in 1..200) { "limit must be between 1 and 200" }
        require(offset in 0..MAX_DEPARTURE_OFFSET) { "offset must be between 0 and $MAX_DEPARTURE_OFFSET" }
        val route = routeById(canonical.value, serviceDate)
        val zone =
            runCatching { ZoneId.of(route.timeZone ?: "UTC") }
                .getOrDefault(java.time.ZoneOffset.UTC)
        val date = serviceDate ?: route.serviceDate ?: LocalDate.now(zone)
        val activeServices = activeServiceIds(route.snapshotId, date)
        val exceptions = serviceExceptions(route.snapshotId, date)
        if (activeServices.isEmpty()) {
            return RouteDeparturesResponse(
                routeId = route.id,
                routeShortName = route.shortName,
                routeLongName = route.longName,
                serviceDate = date,
                timeZone = zone.id,
                freshness = "SCHEDULED",
                departures = emptyList(),
                externalId = publishedPlatform(route.externalId),
                snapshotId = route.snapshotId.toString(),
                providerId = publishedPlatform(route.providerId),
                feedId = publishedPlatform(route.feedId),
            )
        }
        val placeholders = activeServices.joinToString(",") { "?" }
        val params = mutableListOf<Any>(route.snapshotId, route.externalId)
        params.addAll(activeServices)
        params += limit
        params += offset
        val departures =
            jdbcTemplate.query(
                """
                SELECT t.canonical_id AS trip_canonical_id,
                       r.canonical_id AS route_canonical_id,
                       r.route_short_name,
                       r.route_long_name,
                       r.route_type,
                       r.route_color,
                       r.route_text_color,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                         (SELECT a.agency_lang FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                           LIMIT 1) AS agency_lang,
                       t.trip_headsign AS headsign,
                       t.trip_short_name,
                       t.block_id,
                       t.wheelchair_accessible,
                       t.bikes_allowed,
                       t.direction_id,
                       st.departure_time,
                       st.departure_time_seconds,
                       st.arrival_time,
                       st.arrival_time_seconds,
                       st.stop_sequence,
                       t.service_id,
                       s.canonical_id AS stop_canonical_id,
                       s.stop_name,
                       ${translatedStopNameSql()} AS translated_stop_name,
                       s.platform_code,
                       s.stop_code,
                       st.pickup_type,
                       st.drop_off_type,
                       st.stop_headsign,
                       st.timepoint
                FROM gtfs_trips t
                JOIN gtfs_routes r ON r.snapshot_id = t.snapshot_id AND r.route_id = t.route_id
                JOIN gtfs_stop_times st ON st.snapshot_id = t.snapshot_id AND st.trip_id = t.trip_id
                JOIN gtfs_stops s ON s.snapshot_id = st.snapshot_id AND s.stop_id = st.stop_id
                WHERE t.snapshot_id = ?
                  AND t.route_id = ?
                  AND t.service_id IN ($placeholders)
                  AND st.departure_time_seconds IS NOT NULL
                  AND st.stop_sequence = (
                    SELECT MIN(st2.stop_sequence)
                    FROM gtfs_stop_times st2
                    WHERE st2.snapshot_id = t.snapshot_id AND st2.trip_id = t.trip_id
                      AND (st2.pickup_type IS NULL OR st2.pickup_type <> 1)
                  )
                ORDER BY st.departure_time_seconds ASC, t.trip_id ASC
                LIMIT ? OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    ScheduledDeparture(
                        tripId = rs.getString("trip_canonical_id"),
                        routeId = rs.getString("route_canonical_id"),
                        routeShortName = rs.getString("route_short_name"),
                        routeLongName = rs.getString("route_long_name"),
                        headsign = publishedPlatform(rs.getString("headsign")),
                        departureTime = rs.getString("departure_time"),
                        departureTimeSeconds = rs.getInt("departure_time_seconds"),
                        arrivalTime = rs.getString("arrival_time"),
                        arrivalTimeSeconds = rs.getObject("arrival_time_seconds") as Int?,
                        stopSequence = rs.getInt("stop_sequence"),
                        serviceId = rs.getString("service_id"),
                        freshness = "SCHEDULED",
                        mode = GtfsRouteMode.of(rs.getInt("route_type")),
                        serviceDate = date,
                        stopId = rs.getString("stop_canonical_id"),
                        stopName = rs.getString("stop_name"),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                        platformCode = publishedPlatform(rs.getString("platform_code")),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        color = publishedRouteColor(rs.getString("route_color")),
                        textColor = publishedRouteColor(rs.getString("route_text_color")),
                        agencyName = publishedPlatform(rs.getString("agency_name")),
                        agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                        agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                        tripShortName = publishedPlatform(rs.getString("trip_short_name")),
                        pickupType = publishedBoardType(rs.getObject("pickup_type")),
                        dropOffType = publishedBoardType(rs.getObject("drop_off_type")),
                        stopHeadsign = publishedPlatform(rs.getString("stop_headsign")),
                        directionId = rs.getObject("direction_id")?.let { (it as Number).toInt() },
                        blockId = publishedPlatform(rs.getString("block_id")),
                        timepoint = publishedTimepoint(rs.getObject("timepoint")),
                        wheelchairAccessible = publishedAccessFlag(rs.getObject("wheelchair_accessible")),
                        bikesAllowed = publishedAccessFlag(rs.getObject("bikes_allowed")),
                        serviceException = exceptions[rs.getString("service_id")],
                    )
                },
                *params.toTypedArray(),
            )
        return RouteDeparturesResponse(
            routeId = route.id,
            routeShortName = route.shortName,
            routeLongName = route.longName,
            serviceDate = date,
            timeZone = zone.id,
            freshness = "SCHEDULED",
            departures = withPublishedCalendar(route.snapshotId, departures),
            externalId = publishedPlatform(route.externalId),
            snapshotId = route.snapshotId.toString(),
            providerId = publishedPlatform(route.providerId),
            feedId = publishedPlatform(route.feedId),
        ).withDepartureInstants()
    }

    /**
     * Maps an OTP trip gtfsId onto a published canonical trip id when exactly one
     * in-scope trip matches. Missing or ambiguous matches stay null.
     */
    fun canonicalTripIdForOtpTrip(otpTripId: String?): String? {
        val otp = otpTripId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val (providerClause, providerArgs) = publishedScheduleScope.sqlAndArgs()
        val args = mutableListOf<Any>(otp, otp)
        args.addAll(providerArgs)
        val matches =
            jdbcTemplate.query(
                """
                SELECT t.canonical_id
                FROM gtfs_trips t
                JOIN gtfs_snapshots snap ON snap.id = t.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND (
                    t.trip_id = ?
                    OR right(?, char_length(t.trip_id) + 1) = (':' || t.trip_id)
                  )
                  $providerClause
                """.trimIndent(),
                { rs, _ -> rs.getString("canonical_id") },
                *args.toTypedArray(),
            ).distinct()
        return matches.singleOrNull()
    }

    fun tripById(
        id: String,
        serviceDate: LocalDate? = null,
    ): TripDetailResponse = tripById(id, serviceDate, 0)

    fun tripById(
        id: String,
        serviceDate: LocalDate?,
        stopOffset: Int,
    ): TripDetailResponse = tripById(id, serviceDate, stopOffset, 0)

    fun tripById(
        id: String,
        serviceDate: LocalDate?,
        stopOffset: Int,
        shapeOffset: Int,
    ): TripDetailResponse {
        require(stopOffset in 0..MAX_SEARCH_OFFSET) { "stopOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        require(shapeOffset in 0..MAX_SEARCH_OFFSET) { "shapeOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        val canonical = CanonicalId.parse(id)
        val trips =
            jdbcTemplate.query(
                """
                SELECT t.canonical_id, t.trip_id, t.trip_headsign, t.trip_short_name, t.block_id, t.wheelchair_accessible, t.bikes_allowed, t.direction_id,
                       t.service_id, t.shape_id, r.canonical_id AS route_canonical_id, r.route_id AS route_external_id,
                       r.route_short_name, r.route_long_name, r.route_type,
                       r.route_color, r.route_text_color, r.agency_id,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                       (SELECT a.agency_lang FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_lang,
                       snap.provider_id, snap.feed_id, snap.id AS snapshot_id,
                       coalesce(
                         (SELECT nullif(btrim(a.agency_timezone), '') FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id
                             AND (
                               a.agency_id = r.agency_id
                               OR (
                                 r.agency_id IS NULL
                                 AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = r.snapshot_id) = 1
                               )
                             )
                           LIMIT 1),
                         'UTC'
                       ) AS time_zone
                FROM gtfs_trips t
                JOIN gtfs_routes r ON r.snapshot_id = t.snapshot_id AND r.route_id = t.route_id
                JOIN gtfs_snapshots snap ON snap.id = t.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND t.canonical_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ ->
                    val routeType = rs.getInt("route_type")
                    TripDetailResponse(
                        id = rs.getString("canonical_id"),
                        externalId = rs.getString("trip_id"),
                        routeId = rs.getString("route_canonical_id"),
                        routeShortName = rs.getString("route_short_name"),
                        routeLongName = rs.getString("route_long_name"),
                        headsign = rs.getString("trip_headsign"),
                        tripShortName = publishedPlatform(rs.getString("trip_short_name")),
                        blockId = publishedPlatform(rs.getString("block_id")),
                        wheelchairAccessible = publishedAccessFlag(rs.getObject("wheelchair_accessible")),
                        bikesAllowed = publishedAccessFlag(rs.getObject("bikes_allowed")),
                        directionId = rs.getObject("direction_id")?.let { (it as Number).toInt() },
                        serviceId = rs.getString("service_id"),
                        shapeId = rs.getString("shape_id"),
                        providerId = rs.getString("provider_id"),
                        feedId = rs.getString("feed_id"),
                        snapshotId = rs.getObject("snapshot_id", UUID::class.java),
                        timeZone = rs.getString("time_zone"),
                        routeType = routeType,
                        mode = GtfsRouteMode.of(routeType),
                        color = publishedRouteColor(rs.getString("route_color")),
                        textColor = publishedRouteColor(rs.getString("route_text_color")),
                        agencyId = rs.getString("agency_id"),
                        agencyName = publishedPlatform(rs.getString("agency_name")),
                        agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                        agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                        routeExternalId = publishedPlatform(rs.getString("route_external_id")),
                        stopTimes = emptyList(),
                        shape = emptyList(),
                    )
                },
                canonical.value,
            )
        val trip =
            trips.firstOrNull()
                ?: throw ScheduleNotFoundException("Trip '${canonical.value}' not found")
        val zone =
            runCatching { ZoneId.of(trip.timeZone) }
                .getOrDefault(java.time.ZoneOffset.UTC)
        val date = serviceDate ?: LocalDate.now(zone)
        val stopLoad = loadTripStopTimes(trip.snapshotId, trip.externalId, date, trip.timeZone, stopOffset)
        val shapeLoad = loadShape(trip.snapshotId, trip.shapeId, shapeOffset)
        val operates = trip.serviceId in activeServiceIds(trip.snapshotId, date)
        val calendar = publishedCalendar(trip.snapshotId, trip.serviceId)
        val exceptionDates = publishedServiceExceptionDates(trip.snapshotId, trip.serviceId)
        return trip.copy(
            serviceDate = date,
            operatesOnServiceDate = operates,
            serviceException = serviceExceptions(trip.snapshotId, date)[trip.serviceId],
            serviceDays = calendar?.days,
            serviceStartDate = calendar?.startDate,
            serviceEndDate = calendar?.endDate,
            addedServiceDates = exceptionDates.added,
            removedServiceDates = exceptionDates.removed,
            serviceExceptionsTruncated = exceptionDates.truncated,
            stopTimes = stopLoad.stopTimes,
            stopTimesTruncated = stopLoad.truncated,
            shape = shapeLoad.points,
            shapeTruncated = shapeLoad.truncated,
        )
    }

    fun stopById(
        stopId: String,
        routeOffset: Int = 0,
    ): StopDetailResponse {
        require(routeOffset in 0..MAX_SEARCH_OFFSET) { "routeOffset must be between 0 and $MAX_SEARCH_OFFSET" }
        val canonical = CanonicalId.parse(stopId)
        val stops =
            jdbcTemplate.query(
                """
                SELECT s.canonical_id, s.stop_id, s.stop_name, s.stop_code, s.platform_code, s.stop_desc,
                       ${translatedStopNameSql()} AS translated_stop_name,
                       s.stop_lat, s.stop_lon, s.location_type, s.parent_station,
                       snap.provider_id, snap.feed_id, snap.id AS snapshot_id,
                       coalesce(
                       (
                         SELECT CASE
                           WHEN count(DISTINCT nullif(btrim(a.agency_timezone), '')) = 1
                           THEN min(nullif(btrim(a.agency_timezone), ''))
                         END
                         FROM gtfs_stop_times stz
                         JOIN gtfs_trips tz ON tz.snapshot_id = stz.snapshot_id AND tz.trip_id = stz.trip_id
                         JOIN gtfs_routes rz ON rz.snapshot_id = tz.snapshot_id AND rz.route_id = tz.route_id
                         JOIN gtfs_agencies a
                           ON a.snapshot_id = rz.snapshot_id
                          AND (
                            a.agency_id = rz.agency_id
                            OR (
                              rz.agency_id IS NULL
                              AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = rz.snapshot_id) = 1
                            )
                          )
                         WHERE stz.snapshot_id = s.snapshot_id
                           AND stz.stop_id = s.stop_id
                       ),
                       (SELECT CASE WHEN count(*) = 1 THEN min(nullif(btrim(agency_timezone), '')) END
                          FROM gtfs_agencies only_stop
                         WHERE only_stop.snapshot_id = s.snapshot_id)
                       ) AS time_zone
                FROM gtfs_stops s
                JOIN gtfs_snapshots snap ON snap.id = s.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND s.canonical_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ ->
                    StopDetailResponse(
                        id = rs.getString("canonical_id"),
                        externalId = rs.getString("stop_id"),
                        name = rs.getString("stop_name"),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        platformCode = rs.getString("platform_code"),
                        description = rs.getString("stop_desc"),
                        lat = rs.getObject("stop_lat") as Double?,
                        lon = rs.getObject("stop_lon") as Double?,
                        locationType = rs.getInt("location_type"),
                        parentStation = rs.getString("parent_station"),
                        providerId = rs.getString("provider_id"),
                        feedId = rs.getString("feed_id"),
                        timeZone = rs.getString("time_zone"),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                        snapshotId = rs.getObject("snapshot_id", UUID::class.java)?.toString(),
                    ) to rs.getObject("snapshot_id", UUID::class.java)
                },
                canonical.value,
            )
        val loaded =
            stops.firstOrNull()
                ?: throw ScheduleNotFoundException("Stop '${canonical.value}' not found")
        val stop = loaded.first
        val snapshotId = loaded.second
        val routes =
            jdbcTemplate.query(
                """
                SELECT DISTINCT r.canonical_id, r.route_id, r.route_short_name, r.route_long_name, r.route_type,
                       r.route_color, r.route_text_color, snap.provider_id, snap.feed_id,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                       (SELECT a.agency_lang FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_lang,
                       coalesce(
                         (SELECT nullif(btrim(a.agency_timezone), '') FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id
                             AND (
                               a.agency_id = r.agency_id
                               OR (
                                 r.agency_id IS NULL
                                 AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = r.snapshot_id) = 1
                               )
                             )
                           LIMIT 1),
                         'UTC'
                       ) AS time_zone
                FROM gtfs_stop_times st
                JOIN gtfs_trips t ON t.snapshot_id = st.snapshot_id AND t.trip_id = st.trip_id
                JOIN gtfs_routes r ON r.snapshot_id = t.snapshot_id AND r.route_id = t.route_id
                JOIN gtfs_snapshots snap ON snap.id = r.snapshot_id
                WHERE st.snapshot_id = ?
                  AND st.stop_id = ?
                ORDER BY r.route_short_name ASC NULLS LAST, r.canonical_id ASC
                LIMIT ?
                OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    StopRouteHit(
                        id = rs.getString("canonical_id"),
                        externalId = publishedPlatform(rs.getString("route_id")),
                        shortName = rs.getString("route_short_name"),
                        longName = rs.getString("route_long_name"),
                        routeType = rs.getInt("route_type"),
                        mode = GtfsRouteMode.of(rs.getInt("route_type")),
                        timeZone = rs.getString("time_zone"),
                        color = publishedRouteColor(rs.getString("route_color")),
                        textColor = publishedRouteColor(rs.getString("route_text_color")),
                        agencyName = publishedPlatform(rs.getString("agency_name")),
                        agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                        agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                        providerId = publishedPlatform(rs.getString("provider_id")),
                        feedId = publishedPlatform(rs.getString("feed_id")),
                    )
                },
                snapshotId,
                canonical.externalId,
                MAX_STOP_ROUTES + 1,
                routeOffset,
            )
        val truncated = routes.size > MAX_STOP_ROUTES
        return stop.copy(
            routes = if (truncated) routes.take(MAX_STOP_ROUTES) else routes,
            routesTruncated = truncated,
        )
    }

    fun stopDepartures(
        stopId: String,
        serviceDate: LocalDate? = null,
        afterSeconds: Int? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): StopDeparturesResponse {
        val canonical = CanonicalId.parse(stopId)
        require(limit in 1..200) { "limit must be between 1 and 200" }
        require(offset in 0..MAX_DEPARTURE_OFFSET) { "offset must be between 0 and $MAX_DEPARTURE_OFFSET" }

        val stopRows =
            jdbcTemplate.query(
                """
                SELECT s.stop_name, s.platform_code, s.stop_code, s.snapshot_id, snap.provider_id, snap.feed_id,
                       ${translatedStopNameSql()} AS translated_stop_name,
                       coalesce(
                       (
                         SELECT CASE
                           WHEN count(DISTINCT nullif(btrim(a.agency_timezone), '')) = 1
                           THEN min(nullif(btrim(a.agency_timezone), ''))
                         END
                         FROM gtfs_stop_times stz
                         JOIN gtfs_trips tz ON tz.snapshot_id = stz.snapshot_id AND tz.trip_id = stz.trip_id
                         JOIN gtfs_routes rz ON rz.snapshot_id = tz.snapshot_id AND rz.route_id = tz.route_id
                         JOIN gtfs_agencies a
                           ON a.snapshot_id = rz.snapshot_id
                          AND (
                            a.agency_id = rz.agency_id
                            OR (
                              rz.agency_id IS NULL
                              AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = rz.snapshot_id) = 1
                            )
                          )
                         WHERE stz.snapshot_id = s.snapshot_id
                           AND stz.stop_id = s.stop_id
                       ),
                       (SELECT CASE WHEN count(*) = 1 THEN min(nullif(btrim(agency_timezone), '')) END
                          FROM gtfs_agencies only_stop
                         WHERE only_stop.snapshot_id = s.snapshot_id)
                       ) AS time_zone
                FROM gtfs_stops s
                JOIN gtfs_snapshots snap ON snap.id = s.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND s.canonical_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ ->
                    StopContext(
                        name = rs.getString("stop_name"),
                        snapshotId = rs.getObject("snapshot_id", UUID::class.java),
                        timeZone = rs.getString("time_zone"),
                        platformCode = publishedPlatform(rs.getString("platform_code")),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                        providerId = publishedPlatform(rs.getString("provider_id")),
                        feedId = publishedPlatform(rs.getString("feed_id")),
                    )
                },
                canonical.value,
            )
        val stop =
            stopRows.firstOrNull()
                ?: throw ScheduleNotFoundException("Stop '${canonical.value}' not found")

        val zone =
            stop.timeZone?.let { runCatching { ZoneId.of(it) }.getOrNull() }
                ?: java.time.ZoneOffset.UTC
        val date = serviceDate ?: LocalDate.now(zone)
        val activeServices = activeServiceIds(stop.snapshotId, date)
        val exceptions = serviceExceptions(stop.snapshotId, date)
        if (activeServices.isEmpty()) {
            return StopDeparturesResponse(
                stopId = canonical.value,
                stopName = stop.name,
                serviceDate = date,
                timeZone = stop.timeZone,
                freshness = "SCHEDULED",
                departures = emptyList(),
                platformCode = stop.platformCode,
                stopCode = stop.stopCode,
                translatedStopName = stop.translatedStopName,
                externalId = publishedPlatform(canonical.externalId),
                snapshotId = stop.snapshotId.toString(),
                providerId = stop.providerId,
                feedId = stop.feedId,
            )
        }

        val placeholders = activeServices.joinToString(",") { "?" }
        val params = mutableListOf<Any>(stop.snapshotId, canonical.externalId)
        params.addAll(activeServices)
        val afterClause =
            if (afterSeconds != null) {
                params += afterSeconds
                "AND st.departure_time_seconds >= ?"
            } else {
                ""
            }
        params += limit
        params += offset

        val departures =
            jdbcTemplate.query(
                """
                SELECT t.canonical_id AS trip_canonical_id,
                       r.canonical_id AS route_canonical_id,
                       r.route_short_name,
                       r.route_long_name,
                       r.route_type,
                       r.route_color,
                       r.route_text_color,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                         (SELECT a.agency_lang FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                           LIMIT 1) AS agency_lang,
                       t.trip_headsign AS headsign,
                       t.trip_short_name,
                       t.block_id,
                       t.wheelchair_accessible,
                       t.bikes_allowed,
                       t.direction_id,
                       st.departure_time,
                       st.departure_time_seconds,
                       st.arrival_time,
                       st.arrival_time_seconds,
                       st.stop_sequence,
                       t.service_id,
                       st.pickup_type,
                       st.drop_off_type,
                       st.stop_headsign,
                       st.timepoint,
                       coalesce(
                         (SELECT nullif(btrim(a.agency_timezone), '') FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id
                             AND (
                               a.agency_id = r.agency_id
                               OR (
                                 r.agency_id IS NULL
                                 AND (SELECT count(*) FROM gtfs_agencies only_agency WHERE only_agency.snapshot_id = r.snapshot_id) = 1
                               )
                             )
                           LIMIT 1),
                         'UTC'
                       ) AS time_zone
                FROM gtfs_stop_times st
                JOIN gtfs_trips t ON t.snapshot_id = st.snapshot_id AND t.trip_id = st.trip_id
                JOIN gtfs_routes r ON r.snapshot_id = t.snapshot_id AND r.route_id = t.route_id
                WHERE st.snapshot_id = ?
                  AND st.stop_id = ?
                  AND t.service_id IN ($placeholders)
                  AND st.departure_time_seconds IS NOT NULL
                  AND (st.pickup_type IS NULL OR st.pickup_type <> 1)
                  $afterClause
                ORDER BY st.departure_time_seconds ASC, st.stop_sequence ASC
                LIMIT ? OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    ScheduledDeparture(
                        tripId = rs.getString("trip_canonical_id"),
                        routeId = rs.getString("route_canonical_id"),
                        routeShortName = rs.getString("route_short_name"),
                        routeLongName = rs.getString("route_long_name"),
                        headsign = publishedPlatform(rs.getString("headsign")),
                        departureTime = rs.getString("departure_time"),
                        departureTimeSeconds = rs.getInt("departure_time_seconds"),
                        arrivalTime = rs.getString("arrival_time"),
                        arrivalTimeSeconds = rs.getObject("arrival_time_seconds") as Int?,
                        stopSequence = rs.getInt("stop_sequence"),
                        serviceId = rs.getString("service_id"),
                        freshness = "SCHEDULED",
                        mode = GtfsRouteMode.of(rs.getInt("route_type")),
                        serviceDate = date,
                        stopId = canonical.value,
                        platformCode = stop.platformCode,
                        stopCode = stop.stopCode,
                        color = publishedRouteColor(rs.getString("route_color")),
                        textColor = publishedRouteColor(rs.getString("route_text_color")),
                        agencyName = publishedPlatform(rs.getString("agency_name")),
                        agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                        agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                        tripShortName = publishedPlatform(rs.getString("trip_short_name")),
                        pickupType = publishedBoardType(rs.getObject("pickup_type")),
                        dropOffType = publishedBoardType(rs.getObject("drop_off_type")),
                        stopHeadsign = publishedPlatform(rs.getString("stop_headsign")),
                        directionId = rs.getObject("direction_id")?.let { (it as Number).toInt() },
                        timeZone = rs.getString("time_zone"),
                        blockId = publishedPlatform(rs.getString("block_id")),
                        timepoint = publishedTimepoint(rs.getObject("timepoint")),
                        wheelchairAccessible = publishedAccessFlag(rs.getObject("wheelchair_accessible")),
                        bikesAllowed = publishedAccessFlag(rs.getObject("bikes_allowed")),
                        serviceException = exceptions[rs.getString("service_id")],
                    )
                },
                *params.toTypedArray(),
            )

        return StopDeparturesResponse(
            stopId = canonical.value,
            stopName = stop.name,
            serviceDate = date,
            timeZone = stop.timeZone,
            freshness = "SCHEDULED",
            departures = withPublishedCalendar(stop.snapshotId, departures),
            platformCode = stop.platformCode,
            stopCode = stop.stopCode,
            translatedStopName = stop.translatedStopName,
            externalId = publishedPlatform(canonical.externalId),
            snapshotId = stop.snapshotId.toString(),
            providerId = stop.providerId,
            feedId = stop.feedId,
        ).withDepartureInstants()
    }

    fun activeServiceIds(
        snapshotId: UUID,
        date: LocalDate,
    ): List<String> {
        val calendarRows =
            jdbcTemplate.query(
                """
                SELECT c.service_id, c.monday, c.tuesday, c.wednesday, c.thursday, c.friday,
                       c.saturday, c.sunday, c.start_date, c.end_date,
                       d.exception_type
                FROM gtfs_calendar c
                LEFT JOIN gtfs_calendar_dates d
                  ON d.snapshot_id = c.snapshot_id
                 AND d.service_id = c.service_id
                 AND d.date = ?
                WHERE c.snapshot_id = ?
                """.trimIndent(),
                { rs, _ ->
                    val serviceId = rs.getString("service_id")
                    val exception = rs.getObject("exception_type") as Int?
                    val active =
                        ServiceCalendar.isActive(
                            date = date,
                            monday = rs.getBoolean("monday"),
                            tuesday = rs.getBoolean("tuesday"),
                            wednesday = rs.getBoolean("wednesday"),
                            thursday = rs.getBoolean("thursday"),
                            friday = rs.getBoolean("friday"),
                            saturday = rs.getBoolean("saturday"),
                            sunday = rs.getBoolean("sunday"),
                            startDate = rs.getDate("start_date").toLocalDate(),
                            endDate = rs.getDate("end_date").toLocalDate(),
                            exceptionType = exception,
                        )
                    serviceId to active
                },
                date,
                snapshotId,
            )

        val active = calendarRows.filter { it.second }.map { it.first }.toMutableSet()

        // Services present only in calendar_dates (added exception, no calendar row).
        val dateOnly =
            jdbcTemplate.query(
                """
                SELECT service_id
                FROM gtfs_calendar_dates
                WHERE snapshot_id = ? AND date = ? AND exception_type = 1
                  AND service_id NOT IN (SELECT service_id FROM gtfs_calendar WHERE snapshot_id = ?)
                """.trimIndent(),
                { rs, _ -> rs.getString("service_id") },
                snapshotId,
                date,
                snapshotId,
            )
        active.addAll(dateOnly)
        return active.sorted()
    }

    private fun loadRouteDirections(
        route: RouteDetailResponse,
        serviceDate: LocalDate,
        directionOffset: Int,
        shapeOffset: Int,
        stopOffset: Int,
    ): DirectionsLoad {
        val active = activeServiceIds(route.snapshotId, serviceDate).toSet()
        val exceptions = serviceExceptions(route.snapshotId, serviceDate)
        val trips =
            jdbcTemplate.query(
                """
                SELECT trip_id, direction_id, trip_headsign, trip_short_name, block_id, wheelchair_accessible, bikes_allowed, shape_id, service_id
                FROM gtfs_trips
                WHERE snapshot_id = ? AND route_id = ?
                ORDER BY
                    COALESCE(direction_id, -1),
                    COALESCE(shape_id, ''),
                    COALESCE(trip_headsign, ''),
                    trip_id
                """.trimIndent(),
                { rs, _ ->
                    RouteTripPattern(
                        tripId = rs.getString("trip_id"),
                        directionId = rs.getObject("direction_id")?.let { (it as Number).toInt() },
                        headsign = rs.getString("trip_headsign"),
                        tripShortName = publishedPlatform(rs.getString("trip_short_name")),
                        blockId = publishedPlatform(rs.getString("block_id")),
                        wheelchairAccessible = publishedAccessFlag(rs.getObject("wheelchair_accessible")),
                        bikesAllowed = publishedAccessFlag(rs.getObject("bikes_allowed")),
                        shapeId = rs.getString("shape_id"),
                        serviceId = rs.getString("service_id"),
                    )
                },
                route.snapshotId,
                route.externalId,
            )
        val patterns =
            trips
                .groupBy { Triple(it.directionId ?: -1, it.shapeId.orEmpty(), it.headsign.orEmpty()) }
                .values
                .map { candidates ->
                    val operating = candidates.filter { it.serviceId in active }
                    val chosen = (operating.ifEmpty { candidates }).minBy { it.tripId }
                    chosen to operating.isNotEmpty()
                }
                .sortedWith(
                    compareBy(
                        { it.first.directionId ?: -1 },
                        { it.first.shapeId.orEmpty() },
                        { it.first.headsign.orEmpty() },
                        { it.first.tripId },
                    ),
                )
        val remaining = patterns.drop(directionOffset)
        val truncated = remaining.size > MAX_ROUTE_DIRECTIONS
        val calendars = mutableMapOf<String, PublishedServiceCalendar?>()
        val exceptionDates = mutableMapOf<String, PublishedServiceExceptionDates>()
        val directions =
            remaining.take(MAX_ROUTE_DIRECTIONS).map { (trip, operates) ->
                val shapeLoad = loadShape(route.snapshotId, trip.shapeId, shapeOffset)
                val stopLoad = loadTripStops(route, trip.tripId, serviceDate, stopOffset)
                val calendar = calendars.getOrPut(trip.serviceId) { publishedCalendar(route.snapshotId, trip.serviceId) }
                val dates = exceptionDates.getOrPut(trip.serviceId) { publishedServiceExceptionDates(route.snapshotId, trip.serviceId) }
                RouteDirection(
                    directionId = trip.directionId,
                    headsign = trip.headsign,
                    tripId = trip.tripId,
                    canonicalTripId = CanonicalId.of(route.providerId, route.feedId, trip.tripId).value,
                    shapeId = trip.shapeId,
                    operatesOnServiceDate = operates,
                    serviceException = exceptions[trip.serviceId],
                    serviceDays = calendar?.days,
                    serviceStartDate = calendar?.startDate,
                    serviceEndDate = calendar?.endDate,
                    addedServiceDates = dates.added,
                    removedServiceDates = dates.removed,
                    serviceExceptionsTruncated = dates.truncated,
                    stops = stopLoad.stops,
                    stopsTruncated = stopLoad.truncated,
                    shape = shapeLoad.points,
                    shapeTruncated = shapeLoad.truncated,
                    tripShortName = trip.tripShortName,
                    blockId = trip.blockId,
                    wheelchairAccessible = trip.wheelchairAccessible,
                    bikesAllowed = trip.bikesAllowed,
                )
            }
        return DirectionsLoad(directions, truncated)
    }

    private fun loadTripStops(
        route: RouteDetailResponse,
        tripId: String,
        serviceDate: LocalDate,
        stopOffset: Int,
    ): RouteStopLoad {
        val timeZone = route.timeZone ?: "UTC"
        val stops =
            jdbcTemplate.query(
                """
                SELECT st.stop_sequence, st.stop_id, s.canonical_id, s.stop_name, s.stop_lat, s.stop_lon,
                       s.platform_code, s.stop_code, st.stop_headsign, st.pickup_type, st.drop_off_type,
                       st.arrival_time, st.arrival_time_seconds, st.departure_time, st.departure_time_seconds,
                       st.timepoint,
                       ${translatedStopNameSql()} AS translated_stop_name
                FROM gtfs_stop_times st
                JOIN gtfs_stops s
                  ON s.snapshot_id = st.snapshot_id AND s.stop_id = st.stop_id
                WHERE st.snapshot_id = ? AND st.trip_id = ?
                ORDER BY st.stop_sequence
                LIMIT ?
                OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    RouteStopCall(
                        id = rs.getString("canonical_id"),
                        externalId = rs.getString("stop_id"),
                        name = rs.getString("stop_name"),
                        lat = rs.getObject("stop_lat")?.let { (it as Number).toDouble() },
                        lon = rs.getObject("stop_lon")?.let { (it as Number).toDouble() },
                        stopSequence = rs.getInt("stop_sequence"),
                        platformCode = publishedPlatform(rs.getString("platform_code")),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        arrivalTime = rs.getString("arrival_time"),
                        arrivalTimeSeconds = rs.getObject("arrival_time_seconds")?.let { (it as Number).toInt() },
                        departureTime = rs.getString("departure_time"),
                        departureTimeSeconds = rs.getObject("departure_time_seconds")?.let { (it as Number).toInt() },
                        stopHeadsign = publishedPlatform(rs.getString("stop_headsign")),
                        pickupType = publishedBoardType(rs.getObject("pickup_type")),
                        dropOffType = publishedBoardType(rs.getObject("drop_off_type")),
                        timepoint = publishedTimepoint(rs.getObject("timepoint")),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                    ).withPlannedInstants(serviceDate, timeZone)
                },
                route.snapshotId,
                tripId,
                MAX_TRIP_STOPS + 1,
                stopOffset,
            )
        val truncated = stops.size > MAX_TRIP_STOPS
        return RouteStopLoad(stops.take(MAX_TRIP_STOPS), truncated)
    }

    private fun loadTripStopTimes(
        snapshotId: UUID,
        tripId: String,
        serviceDate: LocalDate,
        timeZone: String,
        stopOffset: Int,
    ): TripStopLoad {
        val rows =
            jdbcTemplate.query(
                """
                SELECT st.stop_sequence, st.stop_id, s.canonical_id, s.stop_name, s.stop_lat, s.stop_lon,
                       s.platform_code, s.stop_code, st.stop_headsign, st.pickup_type, st.drop_off_type,
                       st.arrival_time, st.arrival_time_seconds, st.departure_time, st.departure_time_seconds,
                       st.timepoint,
                       ${translatedStopNameSql()} AS translated_stop_name
                FROM gtfs_stop_times st
                JOIN gtfs_stops s
                  ON s.snapshot_id = st.snapshot_id AND s.stop_id = st.stop_id
                WHERE st.snapshot_id = ? AND st.trip_id = ?
                ORDER BY st.stop_sequence
                LIMIT ?
                OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    TripStopTime(
                        id = rs.getString("canonical_id"),
                        externalId = rs.getString("stop_id"),
                        name = rs.getString("stop_name"),
                        lat = rs.getObject("stop_lat")?.let { (it as Number).toDouble() },
                        lon = rs.getObject("stop_lon")?.let { (it as Number).toDouble() },
                        stopSequence = rs.getInt("stop_sequence"),
                        arrivalTime = rs.getString("arrival_time"),
                        arrivalTimeSeconds = rs.getObject("arrival_time_seconds")?.let { (it as Number).toInt() },
                        departureTime = rs.getString("departure_time"),
                        departureTimeSeconds = rs.getObject("departure_time_seconds")?.let { (it as Number).toInt() },
                        platformCode = publishedPlatform(rs.getString("platform_code")),
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        stopHeadsign = publishedPlatform(rs.getString("stop_headsign")),
                        pickupType = publishedBoardType(rs.getObject("pickup_type")),
                        dropOffType = publishedBoardType(rs.getObject("drop_off_type")),
                        timepoint = publishedTimepoint(rs.getObject("timepoint")),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                    ).withPlannedInstants(serviceDate, timeZone)
                },
                snapshotId,
                tripId,
                MAX_TRIP_STOPS + 1,
                stopOffset,
            )
        val truncated = rows.size > MAX_TRIP_STOPS
        return TripStopLoad(rows.take(MAX_TRIP_STOPS), truncated)
    }

    private fun loadShape(
        snapshotId: UUID,
        shapeId: String?,
        shapeOffset: Int,
    ): ShapeLoad {
        if (shapeId.isNullOrBlank()) {
            return ShapeLoad(emptyList(), truncated = false) // pragma: allowlist secret
        }
        val points =
            jdbcTemplate.query(
                """
                SELECT shape_pt_sequence, shape_pt_lat, shape_pt_lon, shape_dist_traveled
                FROM gtfs_shapes
                WHERE snapshot_id = ? AND shape_id = ?
                ORDER BY shape_pt_sequence
                LIMIT ?
                OFFSET ?
                """.trimIndent(),
                { rs, _ ->
                    RouteShapePoint(
                        lat = rs.getDouble("shape_pt_lat"),
                        lon = rs.getDouble("shape_pt_lon"),
                        sequence = rs.getInt("shape_pt_sequence"),
                        shapeDistTraveled = publishedShapeDist(rs.getObject("shape_dist_traveled")),
                    )
                },
                snapshotId,
                shapeId,
                MAX_SHAPE_POINTS + 1,
                shapeOffset,
            )
        val truncated = points.size > MAX_SHAPE_POINTS
        return ShapeLoad(points.take(MAX_SHAPE_POINTS), truncated)
    }

    /**
     * Published route short name, mode, and colours only. Missing or invalid ids stay null.
     * This does not load directions or shapes.
     */
    fun publishedRouteIdentity(id: String): PublishedRouteIdentity? {
        val canonical = runCatching { CanonicalId.parse(id) }.getOrNull() ?: return null
        val rows =
            jdbcTemplate.query(
                """
                SELECT r.canonical_id, r.route_id, r.route_short_name, r.route_long_name, r.route_type, r.route_color, r.route_text_color,
                       (SELECT a.agency_name FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_name,
                       (SELECT a.agency_url FROM gtfs_agencies a
                         WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                         LIMIT 1) AS agency_url,
                         (SELECT a.agency_lang FROM gtfs_agencies a
                           WHERE a.snapshot_id = r.snapshot_id AND a.agency_id = r.agency_id
                           LIMIT 1) AS agency_lang
                FROM gtfs_routes r
                JOIN gtfs_snapshots snap ON snap.id = r.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND r.canonical_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ ->
                    PublishedRouteIdentity(
                        id = rs.getString("canonical_id"),
                        shortName = rs.getString("route_short_name")?.trim()?.takeIf { it.isNotEmpty() },
                        longName = rs.getString("route_long_name")?.trim()?.takeIf { it.isNotEmpty() },
                        mode = GtfsRouteMode.of(rs.getInt("route_type")),
                        color = publishedRouteColor(rs.getString("route_color")),
                        textColor = publishedRouteColor(rs.getString("route_text_color")),
                        agencyName = publishedPlatform(rs.getString("agency_name")),
                        agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                        agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                        externalId = publishedPlatform(rs.getString("route_id")),
                    )
                },
                canonical.value,
            )
        return rows.firstOrNull()
    }

    /** Published stop name only. Missing or invalid ids stay null. This does not load serving routes. */
    fun publishedStopIdentity(id: String): PublishedStopIdentity? {
        val canonical = runCatching { CanonicalId.parse(id) }.getOrNull() ?: return null
        val rows =
            jdbcTemplate.query(
                """
                SELECT s.canonical_id, s.stop_id, s.stop_name, s.stop_code,
                       ${translatedStopNameSql()} AS translated_stop_name
                FROM gtfs_stops s
                JOIN gtfs_snapshots snap ON snap.id = s.snapshot_id
                WHERE snap.status = 'PUBLISHED'
                  AND s.canonical_id = ?
                LIMIT 1
                """.trimIndent(),
                { rs, _ ->
                    PublishedStopIdentity(
                        id = rs.getString("canonical_id"),
                        name = rs.getString("stop_name")?.trim()?.takeIf { it.isNotEmpty() },
                        stopCode = publishedPlatform(rs.getString("stop_code")),
                        translatedStopName = publishedTranslatedStopName(rs.getString("stop_name"), rs.getString("translated_stop_name")),
                        externalId = publishedPlatform(rs.getString("stop_id")),
                    )
                },
                canonical.value,
            )
        return rows.firstOrNull()
    }

    private fun routeDetailMapper(): RowMapper<RouteDetailResponse> =
        RowMapper { rs: ResultSet, _: Int ->
            RouteDetailResponse(
                id = rs.getString("canonical_id"),
                externalId = rs.getString("route_id"),
                shortName = rs.getString("route_short_name"),
                longName = rs.getString("route_long_name"),
                description = rs.getString("route_desc"),
                routeType = rs.getInt("route_type"),
                mode = GtfsRouteMode.of(rs.getInt("route_type")),
                color = publishedRouteColor(rs.getString("route_color")),
                textColor = publishedRouteColor(rs.getString("route_text_color")),
                agencyId = rs.getString("agency_id"),
                agencyName = publishedPlatform(rs.getString("agency_name")),
                agencyUrl = publishedAgencyUrl(rs.getString("agency_url")),
                agencyLang = publishedAgencyLang(rs.getString("agency_lang")),
                providerId = rs.getString("provider_id"),
                feedId = rs.getString("feed_id"),
                snapshotId = rs.getObject("snapshot_id", UUID::class.java),
                timeZone = rs.getString("time_zone"),
            )
        }

    private data class StopContext(
        val name: String,
        val snapshotId: UUID,
        val timeZone: String?,
        val platformCode: String?,
        val stopCode: String?,
        val translatedStopName: String?,
        val providerId: String?,
        val feedId: String?,
    )

    private fun translatedStopNameSql(): String =
        """
        (SELECT tr.translation
           FROM gtfs_stop_name_translations tr
          WHERE tr.snapshot_id = s.snapshot_id
            AND tr.stop_id = s.stop_id
            AND tr.language = 'ga'
          LIMIT 1)
        """.trimIndent()

    /** Publish an Irish stop name only when the snapshot has one that differs from the published name. */
    private fun publishedTranslatedStopName(
        publishedName: String?,
        translated: String?,
    ): String? {
        val value = translated?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value == publishedName?.trim()) return null
        return value
    }

    private fun publishedPlatform(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

    /** Publish GTFS shape_dist_traveled only when the stored value is finite and not negative. */
    private fun publishedShapeDist(raw: Any?): Double? {
        val value =
            when (raw) {
                null -> return null
                is Number -> raw.toDouble()
                else -> raw.toString().toDoubleOrNull() ?: return null
            }
        if (!value.isFinite() || value < 0.0) return null
        return value
    }

    /** Publish GTFS agency_lang only when the stored value is nonblank and has no whitespace. */
    private fun publishedAgencyLang(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.any { it.isWhitespace() }) return null
        return value
    }

    /** Publish an agency URL only when the stored value is http or https and has no whitespace. */
    private fun publishedAgencyUrl(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.any { it.isWhitespace() }) return null
        val scheme = value.substringBefore("://", missingDelimiterValue = "").lowercase()
        if (scheme != "http" && scheme != "https") return null
        if (!value.contains("://")) return null
        return value
    }

    /** GTFS pickup and drop-off types are 0 regular, 1 none, 2 phone, 3 coordinate. Other values stay unpublished. */
    private fun publishedBoardType(raw: Any?): Int? {
        val value = (raw as? Number)?.toInt() ?: return null
        return value.takeIf { it in 0..3 }
    }

    /** GTFS wheelchair and bike flags are 1 or 2. Blank, 0, and other values stay unpublished. */
    private fun publishedAccessFlag(raw: Any?): Int? {
        val value = (raw as? Number)?.toInt() ?: return null
        return value.takeIf { it == 1 || it == 2 }
    }

    /** Attach stored calendar weekdays, dates, and exception date lists. A missing list stays null. */
    private fun withPublishedCalendar(
        snapshotId: UUID,
        departures: List<ScheduledDeparture>,
    ): List<ScheduledDeparture> {
        val calendars = mutableMapOf<String, PublishedServiceCalendar?>()
        val exceptions = mutableMapOf<String, PublishedServiceExceptionDates>()
        return departures.map { row ->
            val calendar = calendars.getOrPut(row.serviceId) { publishedCalendar(snapshotId, row.serviceId) }
            val dates = exceptions.getOrPut(row.serviceId) { publishedServiceExceptionDates(snapshotId, row.serviceId) }
            row.copy(
                serviceDays = calendar?.days,
                serviceStartDate = calendar?.startDate,
                serviceEndDate = calendar?.endDate,
                addedServiceDates = dates.added,
                removedServiceDates = dates.removed,
                serviceExceptionsTruncated = dates.truncated,
            )
        }
    }

    private fun publishedCalendar(
        snapshotId: UUID,
        serviceId: String,
    ): PublishedServiceCalendar? {
        val rows =
            jdbcTemplate.query(
                """
                SELECT monday, tuesday, wednesday, thursday, friday, saturday, sunday, start_date, end_date
                FROM gtfs_calendar
                WHERE snapshot_id = ? AND service_id = ?
                """.trimIndent(),
                { rs, _ ->
                    val days =
                        buildList {
                            if (rs.getBoolean("monday")) add("monday")
                            if (rs.getBoolean("tuesday")) add("tuesday")
                            if (rs.getBoolean("wednesday")) add("wednesday")
                            if (rs.getBoolean("thursday")) add("thursday")
                            if (rs.getBoolean("friday")) add("friday")
                            if (rs.getBoolean("saturday")) add("saturday")
                            if (rs.getBoolean("sunday")) add("sunday")
                        }
                    PublishedServiceCalendar(
                        days = days.takeIf { it.isNotEmpty() },
                        startDate = rs.getDate("start_date")?.toLocalDate()?.toString(),
                        endDate = rs.getDate("end_date")?.toLocalDate()?.toString(),
                    )
                },
                snapshotId,
                serviceId,
            )
        return rows.singleOrNull()
    }

    private data class PublishedServiceCalendar(
        val days: List<String>?,
        val startDate: String?,
        val endDate: String?,
    )

    private fun publishedServiceExceptionDates(
        snapshotId: UUID,
        serviceId: String,
    ): PublishedServiceExceptionDates {
        val rows =
            jdbcTemplate.query(
                """
                SELECT date, exception_type
                FROM gtfs_calendar_dates
                WHERE snapshot_id = ? AND service_id = ?
                ORDER BY date
                """.trimIndent(),
                { rs, _ ->
                    rs.getDate("date")?.toLocalDate()?.toString() to publishedServiceException(rs.getObject("exception_type"))
                },
                snapshotId,
                serviceId,
            )
        val published = rows.mapNotNull { (date, type) -> if (date != null && type != null) date to type else null }
        val truncated = published.size > MAX_SERVICE_EXCEPTION_DATES
        val kept = published.take(MAX_SERVICE_EXCEPTION_DATES)
        return PublishedServiceExceptionDates(
            added = kept.filter { it.second == 1 }.map { it.first }.takeIf { it.isNotEmpty() },
            removed = kept.filter { it.second == 2 }.map { it.first }.takeIf { it.isNotEmpty() },
            truncated = truncated,
        )
    }

    private data class PublishedServiceExceptionDates(
        val added: List<String>?,
        val removed: List<String>?,
        val truncated: Boolean,
    )

    private fun serviceExceptions(
        snapshotId: UUID,
        date: LocalDate,
    ): Map<String, Int> =
        jdbcTemplate
            .query(
                """
                SELECT service_id, exception_type
                FROM gtfs_calendar_dates
                WHERE snapshot_id = ? AND date = ?
                """.trimIndent(),
                { rs, _ ->
                    rs.getString("service_id") to publishedServiceException(rs.getObject("exception_type"))
                },
                snapshotId,
                date,
            ).mapNotNull { (serviceId, exception) -> exception?.let { serviceId to it } }
            .toMap()

    /** GTFS calendar_dates exception_type is 1 added or 2 removed. Other values stay unpublished. */
    private fun publishedServiceException(raw: Any?): Int? {
        val value = (raw as? Number)?.toInt() ?: return null
        return value.takeIf { it == 1 || it == 2 }
    }

    /** GTFS timepoint is 0 approximate or 1 exact. Blank, missing, and other values stay unpublished. */
    private fun publishedTimepoint(raw: Any?): Int? {
        val value = (raw as? Number)?.toInt() ?: return null
        return value.takeIf { it == 0 || it == 1 }
    }

    /** GTFS colours are six hex digits. Blank, hashed-only, or invalid values stay unpublished. */
    private fun publishedRouteColor(raw: String?): String? {
        val hex = raw?.trim()?.removePrefix("#")?.takeIf { it.isNotEmpty() } ?: return null
        if (hex.length != 6 || hex.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) {
            return null
        }
        return hex.uppercase()
    }

    private data class RouteTripPattern(
        val tripId: String,
        val directionId: Int?,
        val headsign: String?,
        val tripShortName: String?,
        val blockId: String?,
        val wheelchairAccessible: Int?,
        val bikesAllowed: Int?,
        val shapeId: String?,
        val serviceId: String,
    )

    private data class ShapeLoad(
        val points: List<RouteShapePoint>,
        val truncated: Boolean,
    )

    private data class DirectionsLoad(
        val directions: List<RouteDirection>,
        val truncated: Boolean,
    )

    private data class TripStopLoad(
        val stopTimes: List<TripStopTime>,
        val truncated: Boolean,
    )

    private data class RouteStopLoad(
        val stops: List<RouteStopCall>,
        val truncated: Boolean,
    )

    companion object {
        const val MAX_ROUTE_DIRECTIONS = 12
        const val MAX_SERVICE_EXCEPTION_DATES = 40
        const val MAX_SHAPE_POINTS = 4000
        const val MAX_TRIP_STOPS = 400
        const val MAX_STOP_ROUTES = 40
        const val MAX_DEPARTURE_OFFSET = 10_000
        const val MAX_SEARCH_OFFSET = 10_000
    }
}
