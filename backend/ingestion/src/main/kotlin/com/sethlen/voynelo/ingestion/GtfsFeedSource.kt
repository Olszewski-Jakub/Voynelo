package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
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
 *
 * Security bounds:
 * - Remote URLs rejected (SSRF surface closed while live polling is off)
 * - Paths must resolve under trusted roots after symlink resolution
 * - ZIP archive size, per-entry uncompressed size, and total uncompressed payload are capped
 * - Symlinked feed roots/files are rejected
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
                openDirectory(assertTrustedPath(parent))
            }
            else -> error("GTFS source is neither a directory nor a zip file: $path")
        }
    }

    fun resolveLocalPath(uriOrPath: String): Path {
        val trimmed = uriOrPath.trim()
        require(trimmed.isNotBlank()) { "GTFS source path must not be blank" }
        require(
            !trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true),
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
        require(!Files.isSymbolicLink(candidate)) {
            "GTFS source must not be a symbolic link: $candidate"
        }
        return assertTrustedPath(candidate)
    }

    private fun assertTrustedPath(path: Path): Path {
        val real =
            try {
                path.toRealPath()
            } catch (ex: IOException) {
                throw IllegalArgumentException("GTFS source is not readable: $path", ex)
            }
        require(isUnderTrustedRoot(real)) {
            "GTFS source is outside trusted roots: $real"
        }
        return real
    }

    private fun isUnderTrustedRoot(path: Path): Boolean =
        trustedRoots.any { root ->
            val normalizedRoot =
                try {
                    root.toAbsolutePath().normalize().toRealPath()
                } catch (_: IOException) {
                    root.toAbsolutePath().normalize()
                }
            path.startsWith(normalizedRoot)
        }

    private fun openDirectory(directory: Path): GtfsTableSet {
        val tables = mutableMapOf<String, ByteArray>()
        var totalBytes = 0L
        Files.list(directory).use { stream ->
            stream
                .filter { it.isRegularFile() && it.extension.equals("txt", ignoreCase = true) }
                .forEach { file ->
                    require(!Files.isSymbolicLink(file)) {
                        "GTFS table must not be a symbolic link: $file"
                    }
                    val trusted = assertTrustedPath(file)
                    val size = Files.size(trusted)
                    require(size <= maxZipBytes) {
                        "GTFS table ${trusted.fileName} exceeds size bound ($maxZipBytes bytes)"
                    }
                    totalBytes += size
                    require(totalBytes <= maxZipBytes) {
                        "GTFS directory total size exceeds bound ($maxZipBytes bytes)"
                    }
                    tables[trusted.fileName.toString().lowercase()] = Files.readAllBytes(trusted)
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
        var totalUncompressed = 0L
        ZipFile(zipPath.toFile()).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                // Use only the leaf name — never write entry paths to disk (zip-slip).
                val name = Path.of(entry.name).fileName.toString().lowercase()
                if (!name.endsWith(".txt")) continue
                // Declared size may be -1 (unknown) or spoofed; still enforce after read.
                if (entry.size >= 0) {
                    require(entry.size <= maxZipBytes) {
                        "GTFS zip entry $name exceeds size bound ($maxZipBytes bytes)"
                    }
                }
                val bytes =
                    zip.getInputStream(entry).use { input ->
                        readBounded(input, maxZipBytes, name)
                    }
                totalUncompressed += bytes.size.toLong()
                require(totalUncompressed <= maxZipBytes) {
                    "GTFS zip total uncompressed size exceeds bound ($maxZipBytes bytes)"
                }
                tables[name] = bytes
            }
        }
        require(tables.isNotEmpty()) { "No GTFS .txt tables found in zip $zipPath" }
        return GtfsTableSet(
            tables = tables,
            sourceUri = zipPath.toUri().toString(),
            contentHash = sha256(tables),
        )
    }

    private fun readBounded(
        input: InputStream,
        maxBytes: Long,
        entryName: String,
    ): ByteArray {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        val out = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) {
                "GTFS zip entry $entryName exceeds size bound ($maxBytes bytes)"
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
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
                repoRoot.resolve("data/live-cache").toAbsolutePath().normalize(),
            )
    }
}

class GtfsFeedSourceException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)
