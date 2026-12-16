package com.sethlen.voynelo.regionconfig // pragma: allowlist secret

import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

class RegionManifestLoader {
    private val yaml = Yaml(SafeConstructor(LoaderOptions()))

    fun loadDirectory(directory: Path): List<RegionManifest> {
        require(Files.isDirectory(directory)) { "Region config directory does not exist: $directory" }
        return directory
            .listDirectoryEntries("*.yaml")
            .filter { it.isRegularFile() && it.extension == "yaml" }
            .sortedBy { it.name }
            .map { loadFile(it) }
    }

    fun loadFile(path: Path): RegionManifest {
        Files.newInputStream(path).use { input ->
            return load(input, sourceName = path.fileName.toString())
        }
    }

    fun load(
        input: InputStream,
        sourceName: String = "inline",
    ): RegionManifest {
        val raw =
            try {
                yaml.load<Any>(input)
            } catch (ex: Exception) {
                throw RegionManifestValidationException(listOf("Failed to parse YAML ($sourceName): ${ex.message}"))
            }
        if (raw !is Map<*, *>) {
            throw RegionManifestValidationException(listOf("Region manifest root must be a mapping ($sourceName)"))
        }
        val manifest = mapManifest(raw, sourceName)
        return RegionManifestValidator.validate(manifest)
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapManifest(
        raw: Map<*, *>,
        sourceName: String,
    ): RegionManifest {
        val schemaVersion = (raw["schemaVersion"] as? Number)?.toInt()
            ?: throw RegionManifestValidationException(listOf("schemaVersion is required ($sourceName)"))
        val regionRaw =
            raw["region"] as? Map<*, *>
                ?: throw RegionManifestValidationException(listOf("region is required ($sourceName)"))
        val providersRaw =
            raw["providers"] as? List<*>
                ?: throw RegionManifestValidationException(listOf("providers is required ($sourceName)"))

        val region =
            RegionConfig(
                id = regionRaw.string("id"),
                countryCode = regionRaw.string("countryCode"),
                name = regionRaw.string("name"),
                timeZone = regionRaw.string("timeZone"),
                locales = regionRaw.stringList("locales"),
                currency = regionRaw.string("currency"),
                coveragePolicy = regionRaw.string("coveragePolicy"),
            )

        val providers =
            providersRaw.mapIndexed { index, item ->
                val provider =
                    item as? Map<*, *>
                        ?: throw RegionManifestValidationException(listOf("providers[$index] must be a mapping"))
                ProviderConfig(
                    id = provider.string("id"),
                    name = provider.string("name"),
                    documentation = provider.optionalString("documentation"),
                    catalogue = provider.optionalString("catalogue"),
                    licenseStatus = provider.optionalString("licenseStatus"),
                    enabled = provider.optionalBoolean("enabled", default = true),
                    attribution = provider.optionalString("attribution"),
                    feeds =
                        (provider["feeds"] as? List<*> ?: emptyList<Any>()).mapIndexed { feedIndex, feedItem ->
                            val feed =
                                feedItem as? Map<*, *>
                                    ?: throw RegionManifestValidationException(
                                        listOf("providers[$index].feeds[$feedIndex] must be a mapping"),
                                    )
                            FeedConfig(
                                id = feed.string("id"),
                                type = feed.string("type"),
                                url = feed.optionalString("url"),
                                entityType = feed.optionalString("entityType"),
                                staticFeedRef = feed.optionalString("staticFeedRef"),
                                enabledInLiveMode = feed.optionalBoolean("enabledInLiveMode", default = false), // pragma: allowlist secret
                                proposedRefreshSeconds = feed.optionalInt("proposedRefreshSeconds"),
                                proposedMaxAgeSeconds = feed.optionalInt("proposedMaxAgeSeconds"),
                                overlaps = feed.stringListOrEmpty("overlaps"),
                                authentication = feed["authentication"]?.let { authRaw ->
                                    val auth =
                                        authRaw as? Map<*, *>
                                            ?: throw RegionManifestValidationException(
                                                listOf("authentication must be a mapping"),
                                            )
                                    FeedAuthenticationConfig(
                                        type = auth.string("type"),
                                        secretEnv = auth.optionalString("secretEnv"),
                                        header = auth.optionalString("header"),
                                    )
                                },
                                capabilities = feed.stringListOrEmpty("capabilities"),
                            )
                        },
                )
            }

        return RegionManifest(schemaVersion = schemaVersion, region = region, providers = providers)
    }

    private fun Map<*, *>.string(key: String): String {
        val value = this[key] ?: throw RegionManifestValidationException(listOf("Missing required field '$key'"))
        return value.toString()
    }

    private fun Map<*, *>.optionalString(key: String): String? = this[key]?.toString()

    private fun Map<*, *>.optionalBoolean(
        key: String,
        default: Boolean,
    ): Boolean {
        val value = this[key] ?: return default
        return when (value) {
            is Boolean -> value
            is String -> value.equals("true", ignoreCase = true)
            else -> throw RegionManifestValidationException(listOf("Field '$key' must be a boolean"))
        }
    }

    private fun Map<*, *>.optionalInt(key: String): Int? {
        val value = this[key] ?: return null
        return (value as? Number)?.toInt()
            ?: throw RegionManifestValidationException(listOf("Field '$key' must be a number"))
    }

    private fun Map<*, *>.stringList(key: String): List<String> {
        val value =
            this[key] as? List<*>
                ?: throw RegionManifestValidationException(listOf("Field '$key' must be a list"))
        return value.map { it.toString() }
    }

    private fun Map<*, *>.stringListOrEmpty(key: String): List<String> {
        val value = this[key] ?: return emptyList()
        val list =
            value as? List<*>
                ?: throw RegionManifestValidationException(listOf("Field '$key' must be a list"))
        return list.map { it.toString() }
    }
}
