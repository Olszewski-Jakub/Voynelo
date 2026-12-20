package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import com.sethlen.voynelo.domain.CanonicalId // pragma: allowlist secret
import com.sethlen.voynelo.registry.FeedImportStatusReporter // pragma: allowlist secret
import com.sethlen.voynelo.domain.ProviderId // pragma: allowlist secret
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

data class GtfsImportRequest(
    val providerId: String,
    val feedId: String,
    val sourceUriOrPath: String,
    val versionLabel: String? = null,
)

data class GtfsImportResult(
    val snapshotId: UUID,
    val status: String,
    val contentHash: String,
    val stats: Map<String, Int>,
)

@Service
class GtfsSnapshotImporter(
    private val jdbcTemplate: JdbcTemplate,
    private val feedSourceFactory: GtfsFeedSourceFactory,
    private val importStatusReporter: FeedImportStatusReporter,
    transactionManager: PlatformTransactionManager,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val transactionTemplate = TransactionTemplate(transactionManager)

    /**
     * Atomically imports a GTFS schedule snapshot. On any failure the transaction rolls back so no
     * DRAFT/partial rows remain and the previously PUBLISHED snapshot (if any) stays published.
     * Status reporting runs outside the import transaction so failure metrics persist.
     */
    fun importSnapshot(request: GtfsImportRequest): GtfsImportResult {
        val providerId = ProviderId(request.providerId).value
        require(request.feedId.isNotBlank()) { "feedId must not be blank" }
        importStatusReporter.recordStarted(providerId, request.feedId)
        val receivedAt = Instant.now()
        return try {
            val result =
                transactionTemplate.execute { _ ->
                    doImportSnapshot(request, providerId)
                } ?: error("Schedule import transaction returned null")
            importStatusReporter.recordSucceeded(
                providerId = providerId,
                feedId = request.feedId,
                sourceTimestamp = null,
                receivedAt = receivedAt,
            )
            result
        } catch (ex: Exception) {
            importStatusReporter.recordFailed(
                providerId = providerId,
                feedId = request.feedId,
                errorMessage = ex.message ?: ex.javaClass.simpleName,
                receivedAt = receivedAt,
            )
            throw ex
        }
    }

    private fun doImportSnapshot(
        request: GtfsImportRequest,
        providerId: String,
    ): GtfsImportResult {
        ensureFeedExists(providerId, request.feedId)

        val tableSet = feedSourceFactory.create().open(request.sourceUriOrPath)
        require(tableSet.containsTable("stops.txt")) { "GTFS feed missing required stops.txt" }
        require(tableSet.containsTable("routes.txt")) { "GTFS feed missing required routes.txt" }
        require(tableSet.containsTable("trips.txt")) { "GTFS feed missing required trips.txt" }
        require(tableSet.containsTable("stop_times.txt")) { "GTFS feed missing required stop_times.txt" }

        val versionLabel = request.versionLabel ?: "sha256:${tableSet.contentHash.take(12)}"
        val snapshotId = UUID.randomUUID()

        jdbcTemplate.update(
            """
            INSERT INTO gtfs_snapshots (
                id, provider_id, feed_id, version_label, content_hash, status, source_uri, stats
            ) VALUES (?, ?, ?, ?, ?, 'DRAFT', ?, '{}'::jsonb)
            """.trimIndent(),
            snapshotId,
            providerId,
            request.feedId,
            versionLabel,
            tableSet.contentHash,
            tableSet.sourceUri,
        )

        val stats = linkedMapOf<String, Int>()
        stats["agencies"] = insertAgencies(snapshotId, tableSet)
        stats["feed_info"] = insertFeedInfo(snapshotId, tableSet)
        stats["stops"] = insertStops(snapshotId, providerId, request.feedId, tableSet)
        stats["translations"] = insertStopNameTranslations(snapshotId, tableSet)
        stats["routes"] = insertRoutes(snapshotId, providerId, request.feedId, tableSet)
        stats["calendar"] = insertCalendar(snapshotId, tableSet)
        stats["calendar_dates"] = insertCalendarDates(snapshotId, tableSet)
        stats["shapes"] = insertShapes(snapshotId, tableSet)
        stats["trips"] = insertTrips(snapshotId, providerId, request.feedId, tableSet)
        // stop_times FK checks need current stats. A previously published small snapshot
        // otherwise leaves the planner treating trips/stops as tiny and makes the large
        // insert crawl.
        jdbcTemplate.execute("ANALYZE gtfs_stops")
        jdbcTemplate.execute("ANALYZE gtfs_trips")
        stats["stop_times"] = insertStopTimes(snapshotId, tableSet)

        // Supersede previous published snapshot, then publish this one in the same transaction.
        jdbcTemplate.update(
            """
            UPDATE gtfs_snapshots
            SET status = 'SUPERSEDED'
            WHERE provider_id = ? AND feed_id = ? AND status = 'PUBLISHED'
            """.trimIndent(),
            providerId,
            request.feedId,
        )
        jdbcTemplate.update(
            """
            UPDATE gtfs_snapshots
            SET status = 'PUBLISHED',
                published_at = now(),
                stats = ?::jsonb
            WHERE id = ?
            """.trimIndent(),
            toJsonObject(stats),
            snapshotId,
        )

        recordImportRun(providerId, request.feedId, snapshotId, stats)
        updateFeedHealth(providerId, request.feedId, success = true)

        log.info(
            "Published GTFS snapshot {} for {}/{} (hash={}, stats={})",
            snapshotId,
            providerId,
            request.feedId,
            tableSet.contentHash.take(12),
            stats,
        )

        return GtfsImportResult(
            snapshotId = snapshotId,
            status = "PUBLISHED",
            contentHash = tableSet.contentHash,
            stats = stats,
        )
    }

    private fun ensureFeedExists(
        providerId: String,
        feedId: String,
    ) {
        val count =
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM feed_definitions WHERE provider_id = ? AND id = ?",
                Long::class.java,
                providerId,
                feedId,
            ) ?: 0L
        require(count == 1L) {
            "Unknown feed '$providerId'/'$feedId' — sync registry before importing"
        }
    }

    private fun insertFeedInfo(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int {
        val input = tableSet.openTable("feed_info.txt") ?: return 0
        var inserted = 0
        input.use { stream ->
            GtfsCsv.forEachRow(stream) { row ->
                if (inserted > 0) return@forEachRow
                val publisher = optional(row, "feed_publisher_name") ?: return@forEachRow
                jdbcTemplate.update(
                    """
                    INSERT INTO gtfs_feed_info (
                        snapshot_id, publisher_name, publisher_url, feed_lang, feed_version,
                        feed_start_date, feed_end_date
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    snapshotId,
                    publisher,
                    optional(row, "feed_publisher_url"),
                    optional(row, "feed_lang"),
                    optional(row, "feed_version"),
                    parseGtfsDate(optional(row, "feed_start_date")),
                    parseGtfsDate(optional(row, "feed_end_date")),
                )
                inserted = 1
            }
        }
        return inserted
    }

    private fun parseGtfsDate(raw: String?): java.sql.Date? {
        val value = raw?.trim().orEmpty()
        if (value.length != 8 || value.any { !it.isDigit() }) return null
        return runCatching {
            java.sql.Date.valueOf(
                LocalDate.of(
                    value.substring(0, 4).toInt(),
                    value.substring(4, 6).toInt(),
                    value.substring(6, 8).toInt(),
                ),
            )
        }.getOrNull()
    }

    private fun insertAgencies(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int =
        insertBatched(
            tableSet,
            "agency.txt",
            """
            INSERT INTO gtfs_agencies (snapshot_id, agency_id, agency_name, agency_url, agency_timezone, agency_lang)
            VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ) { row ->
            arrayOf(
                snapshotId,
                required(row, "agency_id"),
                required(row, "agency_name"),
                optional(row, "agency_url"),
                required(row, "agency_timezone"),
                optional(row, "agency_lang"),
            )
        }

    private fun insertStops(
        snapshotId: UUID,
        providerId: String,
        feedId: String,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "stops.txt",
            """
            INSERT INTO gtfs_stops (
                snapshot_id, stop_id, canonical_id, stop_code, stop_name, stop_desc,
                stop_lat, stop_lon, location, location_type, parent_station, platform_code
            ) VALUES (
                ?, ?, ?, ?, ?, ?,
                ?, ?,
                CASE WHEN ? IS NULL OR ? IS NULL THEN NULL
                     ELSE ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography END,
                ?, ?, ?
            )
            """.trimIndent(),
        ) { row ->
            val stopId = required(row, "stop_id")
            val lat = optional(row, "stop_lat")?.toDoubleOrNull()
            val lon = optional(row, "stop_lon")?.toDoubleOrNull()
            arrayOf(
                snapshotId,
                stopId,
                CanonicalId.of(providerId, feedId, stopId).value,
                optional(row, "stop_code"),
                required(row, "stop_name"),
                optional(row, "stop_desc"),
                lat,
                lon,
                lon,
                lat,
                lon,
                lat,
                optional(row, "location_type")?.toIntOrNull() ?: 0,
                optional(row, "parent_station"),
                optional(row, "platform_code"),
            )
        }
    }

    private fun insertStopNameTranslations(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int {
        val input = tableSet.openTable("translations.txt") ?: return 0
        val stopIds =
            jdbcTemplate.query(
                "SELECT stop_id FROM gtfs_stops WHERE snapshot_id = ?",
                { rs, _ -> rs.getString("stop_id") },
                snapshotId,
            ).toHashSet()
        val pending = LinkedHashMap<String, String>()
        input.use { stream ->
            GtfsCsv.forEachRow(stream) { row ->
                if (pending.size >= MAX_STOP_NAME_TRANSLATIONS) return@forEachRow
                if (!row["table_name"].orEmpty().trim().equals("stops", ignoreCase = true)) return@forEachRow
                if (!row["field_name"].orEmpty().trim().equals("stop_name", ignoreCase = true)) return@forEachRow
                if (irishLanguage(row["language"]) == null) return@forEachRow
                val stopId = optional(row, "record_id") ?: return@forEachRow
                if (stopId !in stopIds) return@forEachRow
                val translation = optional(row, "translation") ?: return@forEachRow
                pending.putIfAbsent(stopId, translation)
            }
        }
        if (pending.isEmpty()) return 0
        val batch =
            pending.entries.map { (stopId, translation) ->
                arrayOf<Any?>(snapshotId, stopId, "ga", translation)
            }
        jdbcTemplate.batchUpdate(
            """
            INSERT INTO gtfs_stop_name_translations (snapshot_id, stop_id, language, translation)
            VALUES (?, ?, ?, ?)
            """.trimIndent(),
            batch,
        )
        return pending.size
    }

    private fun irishLanguage(raw: String?): String? {
        val value = raw?.trim()?.lowercase().orEmpty()
        if (value.isEmpty()) return null
        val primary = value.substringBefore('-').substringBefore('_')
        return primary.takeIf { it == "ga" }
    }

    private fun insertRoutes(
        snapshotId: UUID,
        providerId: String,
        feedId: String,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "routes.txt",
            """
            INSERT INTO gtfs_routes (
                snapshot_id, route_id, canonical_id, agency_id, route_short_name, route_long_name,
                route_desc, route_type, route_url, route_color, route_text_color
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ) { row ->
            val routeId = required(row, "route_id")
            arrayOf(
                snapshotId,
                routeId,
                CanonicalId.of(providerId, feedId, routeId).value,
                optional(row, "agency_id"),
                optional(row, "route_short_name"),
                optional(row, "route_long_name"),
                optional(row, "route_desc"),
                required(row, "route_type").toInt(),
                optional(row, "route_url"),
                optional(row, "route_color"),
                optional(row, "route_text_color"),
            )
        }
    }

    private fun insertCalendar(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "calendar.txt",
            """
            INSERT INTO gtfs_calendar (
                snapshot_id, service_id, monday, tuesday, wednesday, thursday, friday, saturday, sunday,
                start_date, end_date
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ) { row ->
            arrayOf(
                snapshotId,
                required(row, "service_id"),
                bool(row, "monday"),
                bool(row, "tuesday"),
                bool(row, "wednesday"),
                bool(row, "thursday"),
                bool(row, "friday"),
                bool(row, "saturday"),
                bool(row, "sunday"),
                parseGtfsDate(required(row, "start_date")),
                parseGtfsDate(required(row, "end_date")),
            )
        }
    }

    private fun insertCalendarDates(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "calendar_dates.txt",
            """
            INSERT INTO gtfs_calendar_dates (snapshot_id, service_id, date, exception_type)
            VALUES (?, ?, ?, ?)
            """.trimIndent(),
        ) { row ->
            arrayOf(
                snapshotId,
                required(row, "service_id"),
                parseGtfsDate(required(row, "date")),
                required(row, "exception_type").toInt(),
            )
        }
    }

    private fun insertShapes(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "shapes.txt",
            """
            INSERT INTO gtfs_shapes (
                snapshot_id, shape_id, shape_pt_sequence, shape_pt_lat, shape_pt_lon,
                shape_dist_traveled, location
            ) VALUES (?, ?, ?, ?, ?, ?, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography)
            """.trimIndent(),
        ) { row ->
            val lat = required(row, "shape_pt_lat").toDouble()
            val lon = required(row, "shape_pt_lon").toDouble()
            arrayOf(
                snapshotId,
                required(row, "shape_id"),
                required(row, "shape_pt_sequence").toInt(),
                lat,
                lon,
                optional(row, "shape_dist_traveled")?.toDoubleOrNull(),
                lon,
                lat,
            )
        }
    }

    private fun insertTrips(
        snapshotId: UUID,
        providerId: String,
        feedId: String,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "trips.txt",
            """
            INSERT INTO gtfs_trips (
                snapshot_id, trip_id, canonical_id, route_id, service_id, trip_headsign,
                trip_short_name, direction_id, block_id, shape_id, wheelchair_accessible, bikes_allowed
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ) { row ->
            val tripId = required(row, "trip_id")
            arrayOf(
                snapshotId,
                tripId,
                CanonicalId.of(providerId, feedId, tripId).value,
                required(row, "route_id"),
                required(row, "service_id"),
                optional(row, "trip_headsign"),
                optional(row, "trip_short_name"),
                optional(row, "direction_id")?.toIntOrNull(),
                optional(row, "block_id"),
                optional(row, "shape_id"),
                optional(row, "wheelchair_accessible")?.toIntOrNull(),
                optional(row, "bikes_allowed")?.toIntOrNull(),
            )
        }
    }

    private fun insertStopTimes(
        snapshotId: UUID,
        tableSet: GtfsTableSet,
    ): Int {
        return insertBatched(
            tableSet,
            "stop_times.txt",
            """
            INSERT INTO gtfs_stop_times (
                snapshot_id, trip_id, stop_sequence, stop_id, arrival_time, departure_time,
                arrival_time_seconds, departure_time_seconds, stop_headsign, pickup_type,
                drop_off_type, shape_dist_traveled, timepoint
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ) { row ->
            val arrival = optional(row, "arrival_time")
            val departure = optional(row, "departure_time")
            arrayOf(
                snapshotId,
                required(row, "trip_id"),
                required(row, "stop_sequence").toInt(),
                required(row, "stop_id"),
                arrival,
                departure,
                GtfsTime.parseToSeconds(arrival),
                GtfsTime.parseToSeconds(departure),
                optional(row, "stop_headsign"),
                optional(row, "pickup_type")?.toIntOrNull(),
                optional(row, "drop_off_type")?.toIntOrNull(),
                optional(row, "shape_dist_traveled")?.toDoubleOrNull(),
                optional(row, "timepoint")?.toIntOrNull(),
            )
        }
    }

    private fun recordImportRun(
        providerId: String,
        feedId: String,
        snapshotId: UUID,
        stats: Map<String, Int>,
    ) {
        val versionId =
            jdbcTemplate.query(
                """
                INSERT INTO feed_versions (provider_id, feed_id, version_label, content_hash, source_url, fetched_at, metadata)
                VALUES (?, ?, ?, (SELECT content_hash FROM gtfs_snapshots WHERE id = ?),
                        (SELECT source_uri FROM gtfs_snapshots WHERE id = ?), now(),
                        jsonb_build_object('snapshotId', ?::text))
                ON CONFLICT (provider_id, feed_id, version_label) DO UPDATE SET
                    content_hash = EXCLUDED.content_hash,
                    source_url = EXCLUDED.source_url,
                    fetched_at = now(),
                    metadata = EXCLUDED.metadata
                RETURNING id
                """.trimIndent(),
                { rs, _ -> rs.getObject("id", UUID::class.java) },
                providerId,
                feedId,
                "gtfs-snapshot-$snapshotId",
                snapshotId,
                snapshotId,
                snapshotId.toString(),
            ).firstOrNull()

        jdbcTemplate.update(
            """
            INSERT INTO feed_import_runs (
                provider_id, feed_id, feed_version_id, status, started_at, finished_at, stats
            ) VALUES (?, ?, ?, 'SUCCEEDED', now(), now(), ?::jsonb)
            """.trimIndent(),
            providerId,
            feedId,
            versionId,
            toJsonObject(stats),
        )
    }

    private fun updateFeedHealth(
        providerId: String,
        feedId: String,
        success: Boolean,
    ) {
        if (success) {
            jdbcTemplate.update(
                """
                INSERT INTO feed_health (
                    provider_id, feed_id, status, last_success_at, consecutive_failures, received_at, updated_at
                ) VALUES (?, ?, 'HEALTHY', now(), 0, now(), now())
                ON CONFLICT (provider_id, feed_id) DO UPDATE SET
                    status = 'HEALTHY',
                    last_success_at = now(),
                    consecutive_failures = 0,
                    last_error_message = NULL,
                    received_at = now(),
                    updated_at = now()
                """.trimIndent(),
                providerId,
                feedId,
            )
        }
    }

    private fun insertBatched(
        tableSet: GtfsTableSet,
        name: String,
        sql: String,
        bind: (Map<String, String>) -> Array<Any?>,
    ): Int {
        val input = tableSet.openTable(name) ?: return 0
        val batch = ArrayList<Array<Any?>>(INSERT_BATCH_SIZE)
        var count = 0
        input.use { stream ->
            GtfsCsv.forEachRow(stream) { row ->
                batch += bind(row)
                count++
                if (batch.size >= INSERT_BATCH_SIZE) {
                    jdbcTemplate.batchUpdate(sql, batch)
                    batch.clear()
                }
            }
        }
        if (batch.isNotEmpty()) {
            jdbcTemplate.batchUpdate(sql, batch)
        }
        return count
    }

    companion object {
        private const val INSERT_BATCH_SIZE = 500
        private const val MAX_STOP_NAME_TRANSLATIONS = 50_000
    }

    private fun required(
        row: Map<String, String>,
        column: String,
    ): String {
        val value = row[column]?.trim().orEmpty()
        require(value.isNotBlank()) { "Missing required GTFS column '$column'" }
        return value
    }

    private fun optional(
        row: Map<String, String>,
        column: String,
    ): String? = row[column]?.trim()?.takeIf { it.isNotEmpty() }

    private fun bool(
        row: Map<String, String>,
        column: String,
    ): Boolean = required(row, column) == "1"

    private fun parseGtfsDate(raw: String): LocalDate =
        LocalDate.parse(raw, DateTimeFormatter.BASIC_ISO_DATE)

    private fun toJsonObject(stats: Map<String, Int>): String =
        stats.entries.joinToString(prefix = "{", postfix = "}") { (k, v) -> "\"$k\":$v" }
}

@Service
class GtfsFeedSourceFactory {
    fun create(): GtfsFeedSource {
        val repoRoot = resolveRepoRoot()
        return GtfsFeedSource(trustedRoots = GtfsFeedSource.defaultTrustedRoots(repoRoot))
    }

    private fun resolveRepoRoot(): java.nio.file.Path {
        var cursor = java.nio.file.Path.of("").toAbsolutePath()
        repeat(8) {
            if (java.nio.file.Files.isDirectory(cursor.resolve("config/regions")) &&
                java.nio.file.Files.isDirectory(cursor.resolve("fixtures")) // pragma: allowlist secret
            ) {
                return cursor
            }
            cursor = cursor.parent ?: return@repeat
        }
        error("Unable to resolve repository root containing config/regions and fixtures") // pragma: allowlist secret
    }
}
