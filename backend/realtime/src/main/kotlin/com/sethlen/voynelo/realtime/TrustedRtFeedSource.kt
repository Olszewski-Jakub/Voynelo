package com.sethlen.voynelo.realtime // pragma: allowlist secret

import java.net.URI
import java.nio.file.Files
import java.nio.file.Path

/**
 * Resolves local GTFS-RT protobuf files under trusted roots.
 * Remote HTTP(S) downloads are intentionally not performed — live polling stays off.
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
        require(Files.isRegularFile(candidate)) { "GTFS-RT source must be a regular file: $candidate" }
        require(isUnderTrustedRoot(candidate)) {
            "GTFS-RT source is outside trusted roots: $candidate"
        }
        return candidate
    }

    private fun isUnderTrustedRoot(path: Path): Boolean =
        trustedRoots.any { root ->
            val normalizedRoot = root.toAbsolutePath().normalize()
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
