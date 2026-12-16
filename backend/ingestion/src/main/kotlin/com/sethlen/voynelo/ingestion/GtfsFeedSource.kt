package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.io.IOException
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

data class GtfsTableSet(
    val tables: Map<String, ByteArray>,
    val sourceUri: String,
    val contentHash: String,
)

/**
 * Resolves local GTFS directories or ZIP archives. HTTP(S) downloads are intentionally not
 * performed here — live polling stays off; only trusted local `file:` / filesystem paths.
 */
class GtfsFeedSource(
    private val trustedRoots: List<Path>,
    private val maxZipBytes: Long = DEFAULT_MAX_ZIP_BYTES,
) {
    fun open(uriOrPath: String): GtfsTableSet {
        val path = resolveLocalPath(uriOrPath)
        return when {
            path.isDirectory() -> openDirectory(path)
            path.isRegularFile() && path.extension.equals("zip", ignoreCase = true) -> openZip(path)
            path.isRegularFile() -> {
                // Single-file pointer (e.g. agency.txt): import sibling GTFS directory.
                val parent = path.parent ?: error("GTFS file has no parent directory: $path")
                openDirectory(parent)
            }
            else -> error("GTFS source is neither a directory nor a zip file: $path")
        }
    }

    fun resolveLocalPath(uriOrPath: String): Path {
        val trimmed = uriOrPath.trim()
        require(trimmed.isNotBlank()) { "GTFS source path must not be blank" }
        require(!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "Remote GTFS URLs are not fetched by the schedule importer while live polling is disabled"
        }

        val candidate =
            if (trimmed.startsWith("file:", ignoreCase = true)) {
                val uri = URI.create(trimmed)
                require(uri.scheme.equals("file", ignoreCase = true)) { "Only file: URIs are supported" }
                Path.of(uri)
            } else {
                Path.of(trimmed)
            }.toAbsolutePath().normalize()

        require(Files.exists(candidate)) { "GTFS source does not exist: $candidate" }
        require(isUnderTrustedRoot(candidate)) {
            "GTFS source is outside trusted roots: $candidate"
        }
        return candidate
    }

    private fun isUnderTrustedRoot(path: Path): Boolean =
        trustedRoots.any { root ->
            val normalizedRoot = root.toAbsolutePath().normalize()
            path.startsWith(normalizedRoot)
        }

    private fun openDirectory(directory: Path): GtfsTableSet {
        val tables = mutableMapOf<String, ByteArray>()
        Files.list(directory).use { stream ->
            stream
                .filter { it.isRegularFile() && it.extension.equals("txt", ignoreCase = true) }
                .forEach { file ->
                    val bytes = Files.readAllBytes(file)
                    require(bytes.size.toLong() <= maxZipBytes) {
                        "GTFS table ${file.fileName} exceeds size bound ($maxZipBytes bytes)"
                    }
                    tables[file.fileName.toString().lowercase()] = bytes
                }
        }
        require(tables.isNotEmpty()) { "No GTFS .txt tables found in $directory" }
        return GtfsTableSet(
            tables = tables,
            sourceUri = directory.toUri().toString(),
            contentHash = sha256(tables),
        )
    }

    private fun openZip(zipPath: Path): GtfsTableSet {
        val size = Files.size(zipPath)
        require(size <= maxZipBytes) { "GTFS zip exceeds size bound ($maxZipBytes bytes): $zipPath" }
        val tables = mutableMapOf<String, ByteArray>()
        ZipFile(zipPath.toFile()).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                val name = Path.of(entry.name).fileName.toString().lowercase()
                if (!name.endsWith(".txt")) continue
                require(entry.size <= maxZipBytes) {
                    "GTFS zip entry $name exceeds size bound ($maxZipBytes bytes)"
                }
                zip.getInputStream(entry).use { input ->
                    tables[name] = input.readBytes()
                }
            }
        }
        require(tables.isNotEmpty()) { "No GTFS .txt tables found in zip $zipPath" }
        return GtfsTableSet(
            tables = tables,
            sourceUri = zipPath.toUri().toString(),
            contentHash = sha256(tables),
        )
    }

    private fun sha256(tables: Map<String, ByteArray>): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        tables.toSortedMap().forEach { (name, bytes) ->
            digest.update(name.toByteArray())
            digest.update(bytes)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val DEFAULT_MAX_ZIP_BYTES: Long = 64L * 1024L * 1024L

        fun defaultTrustedRoots(repoRoot: Path): List<Path> =
            listOf(
                repoRoot.resolve("fixtures").toAbsolutePath().normalize(), // pragma: allowlist secret
                repoRoot.resolve("config").toAbsolutePath().normalize(),
            )
    }
}

class GtfsFeedSourceException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)
