package com.sethlen.voynelo.realtime // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class TrustedRtFeedSourceTest {
    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `rejects remote http urls`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val source = TrustedRtFeedSource(listOf(root), maxPbBytes = 1024)

        assertThatThrownBy { source.resolveLocalPath("http://127.0.0.1/trip_updates.pb") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("Remote GTFS-RT URLs")
    }

    @Test
    fun `rejects paths outside trusted roots`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val outside = tempDir.resolve("outside/trip_updates.pb")
        Files.createDirectories(outside.parent)
        Files.write(outside, byteArrayOf(1, 2, 3))
        val source = TrustedRtFeedSource(listOf(root), maxPbBytes = 1024)

        assertThatThrownBy { source.resolveLocalPath(outside.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("outside trusted roots")
    }

    @Test
    fun `rejects symbolic link feed path`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val real = tempDir.resolve("outside/secret.pb")
        Files.createDirectories(real.parent)
        Files.write(real, byteArrayOf(9, 9, 9))
        val link = root.resolve("escape.pb")
        Files.createSymbolicLink(link, real)
        val source = TrustedRtFeedSource(listOf(root), maxPbBytes = 1024)

        assertThatThrownBy { source.resolveLocalPath(link.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("symbolic link")
    }

    @Test
    fun `rejects protobuf exceeding size bound`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val pb = root.resolve("big.pb")
        Files.write(pb, ByteArray(2048) { 1 })
        val source = TrustedRtFeedSource(listOf(root), maxPbBytes = 1024)

        assertThatThrownBy { source.readBytes(pb.toString()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("exceeds size bound")
    }

    @Test
    fun `reads small protobuf under trusted root`() {
        val root = tempDir.resolve("fixtures") // pragma: allowlist secret
        Files.createDirectories(root)
        val pb = root.resolve("ok.pb")
        Files.write(pb, byteArrayOf(10, 20, 30))
        val source = TrustedRtFeedSource(listOf(root), maxPbBytes = 1024)

        val (path, bytes) = source.readBytes(pb.toString())
        assertThat(path.fileName.toString()).isEqualTo("ok.pb")
        assertThat(bytes).containsExactly(10, 20, 30)
    }
}
