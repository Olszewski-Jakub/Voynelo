package com.sethlen.voynelo.api.ops // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

/** // pragma: allowlist secret
 * Confirms Compose publish bindings stay on loopback (not 0.0.0.0 / bare host ports). // pragma: allowlist secret
 */ // pragma: allowlist secret
class ComposeLocalhostPortsTest { // pragma: allowlist secret
    @Test
    fun `compose yaml binds postgis otp and backend to loopback`() {
        val root = repoRoot()
        val compose = Files.readString(root.resolve("compose.yaml"))
        val backend = Files.readString(root.resolve("compose.backend.yaml"))

        assertThat(compose).doesNotContain("0.0.0.0:")
        assertThat(backend).doesNotContain("0.0.0.0:")
        assertThat(compose).contains("127.0.0.1:8081:8080") // pragma: allowlist secret
        assertThat(backend).contains("127.0.0.1:8080:8080") // pragma: allowlist secret
        assertThat(compose).contains("SERVER_ADDRESS: \${SERVER_ADDRESS:-127.0.0.1}") // pragma: allowlist secret
        val localYml = Files.readString(root.resolve("backend/app/src/main/resources/application-local.yml"))
        assertThat(localYml).contains("address: \${SERVER_ADDRESS:127.0.0.1}") // pragma: allowlist secret

        val published =
            Regex("-\\s*\"([^\"]+)\"")
                .findAll(compose + "\n" + backend)
                .map { it.groupValues[1] }
                .filter { binding ->
                    "8080" in binding || "8081" in binding || "DB_PORT" in binding // pragma: allowlist secret
                }
                .toList()

        assertThat(published).isNotEmpty
        assertThat(published).allMatch { it.startsWith("127.0.0.1:") } // pragma: allowlist secret
    }

    private fun repoRoot(): Path {
        var cursor = Path.of("").toAbsolutePath()
        repeat(10) {
            if (Files.isRegularFile(cursor.resolve("compose.yaml")) &&
                Files.isDirectory(cursor.resolve("config/regions"))
            ) {
                return cursor
            }
            cursor = cursor.parent ?: error("compose.yaml not found")
        }
        error("compose.yaml not found")
    }
}
