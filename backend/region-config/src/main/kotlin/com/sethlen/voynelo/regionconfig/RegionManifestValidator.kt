package com.sethlen.voynelo.regionconfig // pragma: allowlist secret

import com.sethlen.voynelo.domain.FeedType // pragma: allowlist secret
import com.sethlen.voynelo.domain.ProviderId // pragma: allowlist secret
import com.sethlen.voynelo.domain.RegionId // pragma: allowlist secret
import java.time.DateTimeException
import java.time.ZoneId
import java.util.Currency
import java.util.Locale

class RegionManifestValidationException(
    val errors: List<String>,
) : IllegalArgumentException(errors.joinToString("; "))

object RegionManifestValidator {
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

            val feedIds = mutableSetOf<String>()
            provider.feeds.forEach { feed ->
                if (!feedIds.add(feed.id)) {
                    errors += "duplicate feed id '${feed.id}' under provider '${provider.id}'"
                }
                runCatching { FeedType.fromConfig(feed.type) }.onFailure { errors += it.message ?: "bad feed type" }
                if (feed.url != null) {
                    if (!feed.url.startsWith("https://") && !feed.url.startsWith("file:")) {
                        errors += "feed '${provider.id}/${feed.id}' url must be https or file (got '${feed.url}')"
                    }
                }
                feed.proposedRefreshSeconds?.let {
                    if (it < 1) errors += "feed '${provider.id}/${feed.id}' proposedRefreshSeconds must be >= 1"
                }
                feed.proposedMaxAgeSeconds?.let {
                    if (it < 1) errors += "feed '${provider.id}/${feed.id}' proposedMaxAgeSeconds must be >= 1"
                }
                feed.authentication?.let { auth ->
                    if (auth.type.isBlank()) {
                        errors += "feed '${provider.id}/${feed.id}' authentication.type must not be blank"
                    }
                    if (auth.type.equals("api-key", ignoreCase = true) && auth.secretEnv.isNullOrBlank()) {
                        errors += "feed '${provider.id}/${feed.id}' api-key auth requires secretEnv"
                    }
                }
                feed.staticFeedRef?.let { ref ->
                    if (provider.feeds.none { it.id == ref }) {
                        errors += "feed '${provider.id}/${feed.id}' staticFeedRef '$ref' not found in provider feeds"
                    }
                }
                feed.overlaps.forEach { overlap ->
                    if (provider.feeds.none { it.id == overlap }) {
                        errors += "feed '${provider.id}/${feed.id}' overlaps '$overlap' not found in provider feeds"
                    }
                }
            }
        }

        if (errors.isNotEmpty()) {
            throw RegionManifestValidationException(errors)
        }
        return manifest
    }

    private val REGION_COUNTRY = Regex("^[A-Z]{2}$")
}
