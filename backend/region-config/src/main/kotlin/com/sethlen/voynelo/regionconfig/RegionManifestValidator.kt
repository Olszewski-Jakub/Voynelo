package com.sethlen.voynelo.regionconfig // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.domain.ProviderId // pragma: allowlist secret
import com.sethlen.voynelo.domain.RegionId // pragma: allowlist secret
import java.net.URI
import java.time.DateTimeException
import java.time.ZoneId
import java.util.Currency
import java.util.Locale

class RegionManifestValidationException(
    val errors: List<String>,
) : IllegalArgumentException(errors.joinToString("; "))

object RegionManifestValidator {
    /** Schedule feeds may refresh at most weekly. */
    const val MAX_SCHEDULE_REFRESH_SECONDS: Int = 7 * 24 * 60 * 60

    /** Realtime feeds must poll at least every second and at most hourly. */
    const val MAX_REALTIME_REFRESH_SECONDS: Int = 60 * 60

    /** Absolute ceiling for proposedMaxAgeSeconds (7 days). */
    const val MAX_AGE_SECONDS_CEILING: Int = 7 * 24 * 60 * 60

    private val SECRET_ENV = Regex("^[A-Z][A-Z0-9_]{0,127}$")
    private val REGION_COUNTRY = Regex("^[A-Z]{2}$")
    private val RELATIVE_FILE_PATH = Regex("^[A-Za-z0-9._-]+(/[A-Za-z0-9._-]+)*$")

    fun validate(manifest: RegionManifest): RegionManifest {
        val errors = mutableListOf<String>()

        if (manifest.schemaVersion < 1) {
            errors += "schemaVersion must be >= 1"
        }

        val region = manifest.region
        runCatching { RegionId(region.id) }.onFailure { errors += it.message ?: "invalid region id" }

        if (!REGION_COUNTRY.matches(region.countryCode)) {
            errors += "countryCode must be ISO-3166 alpha-2 uppercase (got '${region.countryCode}')"
        }
        if (region.name.isBlank()) {
            errors += "region.name must not be blank"
        }
        try {
            ZoneId.of(region.timeZone)
        } catch (_: DateTimeException) {
            errors += "region.timeZone is not a valid IANA zone ('${region.timeZone}')"
        }
        if (region.locales.isEmpty()) {
            errors += "region.locales must contain at least one locale"
        }
        region.locales.forEach { locale ->
            if (Locale.forLanguageTag(locale).toLanguageTag() == "und") {
                errors += "invalid locale '$locale'"
            }
        }
        runCatching { Currency.getInstance(region.currency) }.onFailure {
            errors += "region.currency is not a valid ISO-4217 code ('${region.currency}')"
        }
        if (region.coveragePolicy.isBlank()) {
            errors += "region.coveragePolicy must not be blank"
        }

        if (manifest.providers.isEmpty()) {
            errors += "providers must not be empty"
        }

        val providerIds = mutableSetOf<String>()
        manifest.providers.forEach { provider ->
            runCatching { ProviderId(provider.id) }.onFailure { errors += it.message ?: "invalid provider id" }
            if (!providerIds.add(provider.id)) {
                errors += "duplicate provider id '${provider.id}'"
            }
            if (!provider.id.startsWith("${region.id}.")) {
                errors += "provider '${provider.id}' must be prefixed with region id '${region.id}.'"
            }
            if (provider.name.isBlank()) {
                errors += "provider '${provider.id}' name must not be blank"
            }
            if (provider.enabled && provider.attribution.isNullOrBlank()) {
                errors += "provider '${provider.id}' requires attribution when enabled"
            }
            if (provider.enabled && provider.licenseStatus.isNullOrBlank()) {
                errors += "provider '${provider.id}' requires licenseStatus when enabled"
            }

            val feedById = provider.feeds.associateBy { it.id }
            val feedIds = mutableSetOf<String>()
            provider.feeds.forEach { feed ->
                if (!feedIds.add(feed.id)) {
                    errors += "duplicate feed id '${feed.id}' under provider '${provider.id}'"
                }

                val feedType =
                    runCatching { FeedType.fromConfig(feed.type) }
                        .onFailure { errors += it.message ?: "bad feed type" }
                        .getOrNull()

                validateUrl(provider.id, feed, errors)
                validateRefreshAndMaxAge(provider.id, feed, feedType, errors)
                validateAuthentication(provider.id, feed, errors)
                validateStaticFeedRef(provider.id, feed, feedType, feedById, errors)
                validateOverlaps(provider.id, feed, feedType, feedById, errors)
            }

            validateOverlapLivePrecedence(provider.id, provider.feeds, feedById, errors)
        }

        if (errors.isNotEmpty()) {
            throw RegionManifestValidationException(errors)
        }
        return manifest
    }

    private fun validateUrl(
        providerId: String,
        feed: FeedConfig,
        errors: MutableList<String>,
    ) {
        val url = feed.url ?: return
        when {
            url.startsWith("https://") -> validateHttpsUrl(providerId, feed.id, url, errors)
            url.startsWith("file:") -> validateFileUrl(providerId, feed.id, url, errors)
            else ->
                errors +=
                    "feed '$providerId/${feed.id}' url must be https or file (got '$url')"
        }
    }

    private fun validateHttpsUrl(
        providerId: String,
        feedId: String,
        url: String,
        errors: MutableList<String>,
    ) {
        val uri =
            runCatching { URI(url) }.getOrElse {
                errors += "feed '$providerId/$feedId' url is not a valid URI"
                return
            }
        if (uri.scheme != "https") {
            errors += "feed '$providerId/$feedId' url must use https scheme"
        }
        if (uri.host.isNullOrBlank()) {
            errors += "feed '$providerId/$feedId' https url requires a host"
        }
        if (!uri.userInfo.isNullOrBlank()) {
            errors += "feed '$providerId/$feedId' url must not embed credentials"
        }
    }

    private fun validateFileUrl(
        providerId: String,
        feedId: String,
        url: String,
        errors: MutableList<String>,
    ) {
        // Accept only opaque relative file: paths (file:path/to/resource), never file:///absolute.
        if (url.startsWith("file://")) {
            errors +=
                "feed '$providerId/$feedId' file url must be relative (file:path/...), not absolute file://"
            return
        }
        val path = url.removePrefix("file:")
        if (path.isBlank() || path.startsWith("/") || path.contains("..") || path.contains('\\')) {
            errors +=
                "feed '$providerId/$feedId' file url must be a relative path without '..' (got '$url')"
            return
        }
        if (!RELATIVE_FILE_PATH.matches(path)) {
            errors +=
                "feed '$providerId/$feedId' file url path contains unsupported characters (got '$url')"
        }
    }

    private fun validateRefreshAndMaxAge(
        providerId: String,
        feed: FeedConfig,
        feedType: FeedType?,
        errors: MutableList<String>,
    ) {
        val refresh = feed.proposedRefreshSeconds
        val maxAge = feed.proposedMaxAgeSeconds
        val label = "feed '$providerId/${feed.id}'"

        refresh?.let {
            if (it < 1) {
                errors += "$label proposedRefreshSeconds must be >= 1"
            }
            when (feedType) {
                FeedType.GTFS_REALTIME ->
                    if (it > MAX_REALTIME_REFRESH_SECONDS) {
                        errors +=
                            "$label proposedRefreshSeconds for realtime must be <= $MAX_REALTIME_REFRESH_SECONDS"
                    }
                FeedType.GTFS_SCHEDULE, FeedType.NETEX, FeedType.CUSTOM, FeedType.SIRI, FeedType.GBFS, null ->
                    if (it > MAX_SCHEDULE_REFRESH_SECONDS) {
                        errors +=
                            "$label proposedRefreshSeconds must be <= $MAX_SCHEDULE_REFRESH_SECONDS"
                    }
            }
        }

        maxAge?.let {
            if (it < 1) {
                errors += "$label proposedMaxAgeSeconds must be >= 1"
            }
            if (it > MAX_AGE_SECONDS_CEILING) {
                errors += "$label proposedMaxAgeSeconds must be <= $MAX_AGE_SECONDS_CEILING"
            }
        }

        if (refresh != null && maxAge != null && maxAge < refresh) {
            errors += "$label proposedMaxAgeSeconds must be >= proposedRefreshSeconds"
        }

        if (feedType == FeedType.GTFS_REALTIME && maxAge == null) {
            errors += "$label gtfs-realtime feeds require proposedMaxAgeSeconds (freshness threshold)"
        }
    }

    private fun validateAuthentication(
        providerId: String,
        feed: FeedConfig,
        errors: MutableList<String>,
    ) {
        val auth = feed.authentication ?: return
        val label = "feed '$providerId/${feed.id}'"
        if (auth.type.isBlank()) {
            errors += "$label authentication.type must not be blank"
        }
        if (auth.type.equals("api-key", ignoreCase = true)) {
            if (auth.secretEnv.isNullOrBlank()) {
                errors += "$label api-key auth requires secretEnv"
            } else if (!SECRET_ENV.matches(auth.secretEnv)) {
                errors +=
                    "$label secretEnv must be an uppercase env name (A-Z, 0-9, _), got '${auth.secretEnv}')"
            }
            if (auth.header.isNullOrBlank()) {
                errors += "$label api-key auth requires header"
            }
        } else if (!auth.secretEnv.isNullOrBlank() && !SECRET_ENV.matches(auth.secretEnv)) {
            errors +=
                "$label secretEnv must be an uppercase env name (A-Z, 0-9, _; got '${auth.secretEnv}')"
        }
    }

    private fun validateStaticFeedRef(
        providerId: String,
        feed: FeedConfig,
        feedType: FeedType?,
        feedById: Map<String, FeedConfig>,
        errors: MutableList<String>,
    ) {
        val label = "feed '$providerId/${feed.id}'"
        val ref = feed.staticFeedRef
        if (feedType == FeedType.GTFS_REALTIME && ref.isNullOrBlank()) {
            errors += "$label gtfs-realtime feeds require staticFeedRef"
            return
        }
        if (ref == null) {
            return
        }
        if (feedType != FeedType.GTFS_REALTIME && feedType != FeedType.SIRI) {
            errors += "$label staticFeedRef is only valid for realtime/SIRI feeds"
        }
        val target = feedById[ref]
        if (target == null) {
            errors += "$label staticFeedRef '$ref' not found in provider feeds"
            return
        }
        val targetType = runCatching { FeedType.fromConfig(target.type) }.getOrNull()
        if (targetType != FeedType.GTFS_SCHEDULE && targetType != FeedType.NETEX) {
            errors +=
                "$label staticFeedRef '$ref' must point to a schedule feed (got '${target.type}')"
        }
    }

    private fun validateOverlaps(
        providerId: String,
        feed: FeedConfig,
        feedType: FeedType?,
        feedById: Map<String, FeedConfig>,
        errors: MutableList<String>,
    ) {
        val label = "feed '$providerId/${feed.id}'"
        feed.overlaps.forEach { overlap ->
            if (overlap == feed.id) {
                errors += "$label overlaps must not reference itself"
                return@forEach
            }
            val target = feedById[overlap]
            if (target == null) {
                errors += "$label overlaps '$overlap' not found in provider feeds"
                return@forEach
            }
            val targetType = runCatching { FeedType.fromConfig(target.type) }.getOrNull()
            if (feedType != null && targetType != null && feedType != targetType) {
                errors +=
                    "$label overlaps '$overlap' must reference the same feed type (got '${target.type}')"
            }
        }
    }

    /**
     * Overlapping schedule (or same-type) feeds cannot both be live-enabled.
     * The feed that declares `overlaps` is the secondary/precedence-loser when both would poll.
     */
    private fun validateOverlapLivePrecedence(
        providerId: String,
        feeds: List<FeedConfig>,
        feedById: Map<String, FeedConfig>,
        errors: MutableList<String>,
    ) {
        feeds.forEach { feed ->
            if (!feed.enabledInLiveMode) { // pragma: allowlist secret
                return@forEach
            }
            feed.overlaps.forEach { overlapId ->
                val other = feedById[overlapId] ?: return@forEach
                if (other.enabledInLiveMode) { // pragma: allowlist secret
                    errors +=
                        "provider '$providerId': overlapping feeds '${feed.id}' and '$overlapId' " +
                            "cannot both have enabledInLiveMode=true; keep the primary feed live " +
                            "and leave the overlapping secondary disabled, or disable both"
                }
            }
        }
    }
}
