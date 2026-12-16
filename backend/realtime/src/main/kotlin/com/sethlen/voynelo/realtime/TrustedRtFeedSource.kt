package com.sethlen.voynelo.realtime // pragma: allowlist secret

import java.io.IOException
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path

/**
 * Resolves local GTFS-RT protobuf files under trusted roots.
 * Remote HTTP(S) downloads are intentionally not performed — live polling stays off.
 *
 * Symlinks are rejected; resolved real paths must stay under trusted roots.
 * Protobuf payload size is capped.
 */
class TrustedRtFeedSource(
    private val trustedRoots: List<Path>,
    private val maxPbBytes: Long = DEFAULT_MAX_PB_BYTES,
) {
    fun readBytes(uriOrPath: String): Pair<Path, ByteArray> {
        val path = resolveLocalPath(uriOrPath)
        val size = Files.size(path)
        require(size <= maxPbBytes) {
            "GTFS-RT protobuf exceeds size bound ($maxPbBytes bytes): $path"
        }
        return path to Files.readAllBytes(path)
    }

    fun resolveLocalPath(uriOrPath: String): Path {
        val trimmed = uriOrPath.trim()
        require(trimmed.isNotBlank()) { "GTFS-RT source path must not be blank" }
        require(
            !trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true),
        ) {
            "Remote GTFS-RT URLs are not fetched while live polling is disabled"
        }

        val candidate =
            if (trimmed.startsWith("file:", ignoreCase = true)) {
                val uri = URI.create(trimmed)
                require(uri.scheme.equals("file", ignoreCase = true)) { "Only file: URIs are supported" }
                Path.of(uri)
            } else {
                Path.of(trimmed)
            }.toAbsolutePath().normalize()

        require(Files.exists(candidate)) { "GTFS-RT source does not exist: $candidate" }
        require(!Files.isSymbolicLink(candidate)) {
            "GTFS-RT source must not be a symbolic link: $candidate"
        }
        require(Files.isRegularFile(candidate)) { "GTFS-RT source must be a regular file: $candidate" }

        val real =
            try {
                candidate.toRealPath()
            } catch (ex: IOException) {
                throw IllegalArgumentException("GTFS-RT source is not readable: $candidate", ex)
            }
        require(Files.isRegularFile(real)) { "GTFS-RT source must be a regular file: $real" }
        require(isUnderTrustedRoot(real)) {
            "GTFS-RT source is outside trusted roots: $real"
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

    companion object {
        const val DEFAULT_MAX_PB_BYTES: Long = 8L * 1024L * 1024L

        fun defaultTrustedRoots(repoRoot: Path): List<Path> =
            listOf(
                repoRoot.resolve("fixtures").toAbsolutePath().normalize(), // pragma: allowlist secret
                repoRoot.resolve("config").toAbsolutePath().normalize(),
            )
    }
}
