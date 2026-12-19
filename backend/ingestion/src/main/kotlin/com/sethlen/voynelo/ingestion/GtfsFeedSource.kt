package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

/**
 * Stream-backed GTFS tables. Callers must close streams from [openTable].
 * Tables are not retained as in-memory byte arrays so national packs can be imported.
 */
class GtfsTableSet(
    val tableNames: Set<String>,
    val sourceUri: String,
    val contentHash: String,
    private val opener: (String) -> InputStream?,
) {
    fun containsTable(name: String): Boolean = tableNames.contains(name.lowercase())

    fun openTable(name: String): InputStream? = opener(name.lowercase())
}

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
    private val maxUncompressedEntryBytes: Long = DEFAULT_MAX_UNCOMPRESSED_ENTRY_BYTES,
    private val maxUncompressedTotalBytes: Long = DEFAULT_MAX_UNCOMPRESSED_TOTAL_BYTES,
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
        val files = linkedMapOf<String, Path>()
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
                    require(size <= maxUncompressedEntryBytes) {
                        "GTFS table ${trusted.fileName} exceeds size bound ($maxUncompressedEntryBytes bytes)"
                    }
                    totalBytes += size
                    require(totalBytes <= maxUncompressedTotalBytes) {
                        "GTFS directory total size exceeds bound ($maxUncompressedTotalBytes bytes)"
                    }
                    files[trusted.fileName.toString().lowercase()] = trusted
                }
        }
        require(files.isNotEmpty()) { "No GTFS .txt tables found in $directory" }
        val digest = MessageDigest.getInstance("SHA-256")
        files.toSortedMap().forEach { (name, file) ->
            digest.update(name.toByteArray())
            Files.newInputStream(file).use { input ->
                consumeBounded(input, maxUncompressedEntryBytes, name, digest)
            }
        }
        return GtfsTableSet(
            tableNames = files.keys.toSet(),
            sourceUri = directory.toUri().toString(),
            contentHash = digest.digest().joinToString("") { "%02x".format(it) },
            opener = { name -> files[name]?.let { Files.newInputStream(it) } },
        )
    }

    private fun openZip(zipPath: Path): GtfsTableSet {
        val size = Files.size(zipPath)
        require(size <= maxZipBytes) { "GTFS zip exceeds size bound ($maxZipBytes bytes): $zipPath" }
        val entriesByLeaf = linkedMapOf<String, String>()
        var totalUncompressed = 0L
        val digest = MessageDigest.getInstance("SHA-256")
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
                    require(entry.size <= maxUncompressedEntryBytes) {
                        "GTFS zip entry $name exceeds size bound ($maxUncompressedEntryBytes bytes)"
                    }
                }
                entriesByLeaf[name] = entry.name
            }
            require(entriesByLeaf.isNotEmpty()) { "No GTFS .txt tables found in zip $zipPath" }
            entriesByLeaf.toSortedMap().forEach { (name, entryName) ->
                digest.update(name.toByteArray())
                val entry = zip.getEntry(entryName) ?: error("GTFS zip entry disappeared: $entryName")
                val read =
                    zip.getInputStream(entry).use { input ->
                        consumeBounded(input, maxUncompressedEntryBytes, name, digest)
                    }
                totalUncompressed += read
                require(totalUncompressed <= maxUncompressedTotalBytes) {
                    "GTFS zip total uncompressed size exceeds bound ($maxUncompressedTotalBytes bytes)"
                }
            }
        }
        return GtfsTableSet(
            tableNames = entriesByLeaf.keys.toSet(),
            sourceUri = zipPath.toUri().toString(),
            contentHash = digest.digest().joinToString("") { "%02x".format(it) },
            opener = { name ->
                val entryName = entriesByLeaf[name] ?: return@GtfsTableSet null
                val zip = ZipFile(zipPath.toFile())
                val entry = zip.getEntry(entryName)
                if (entry == null) {
                    zip.close()
                    null
                } else {
                    ZipClosingStream(zip, zip.getInputStream(entry))
                }
            },
        )
    }

    private fun consumeBounded(
        input: InputStream,
        maxBytes: Long,
        entryName: String,
        digest: MessageDigest,
    ): Long {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) {
                "GTFS zip entry $entryName exceeds size bound ($maxBytes bytes)"
            }
            digest.update(buffer, 0, read)
        }
        return total
    }

    private class ZipClosingStream(
        private val zip: ZipFile,
        input: InputStream,
    ) : FilterInputStream(input) {
        override fun close() {
            try {
                super.close()
            } finally {
                zip.close()
            }
        }
    }

    companion object {
        // Compressed ZIP bound. Measured 19 Dec 2026: TFI GTFS_All.zip was 161406568 bytes.
        const val DEFAULT_MAX_ZIP_BYTES: Long = 192L * 1024L * 1024L
        // Uncompressed per-table bound. Same measurement: stop_times.txt was 589214583 bytes.
        const val DEFAULT_MAX_UNCOMPRESSED_ENTRY_BYTES: Long = 768L * 1024L * 1024L
        // Uncompressed total bound. Same measurement: GTFS_All .txt tables totalled 922517678 bytes.
        const val DEFAULT_MAX_UNCOMPRESSED_TOTAL_BYTES: Long = 1280L * 1024L * 1024L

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
