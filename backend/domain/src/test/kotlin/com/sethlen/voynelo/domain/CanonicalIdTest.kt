package com.sethlen.voynelo.domain // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class CanonicalIdTest {
    @Test
    fun `round trips provider feed and external with colons`() {
        val id = CanonicalId.of("xx-aurora.transit", "schedules", "aurora:central")
        assertThat(id.value).isEqualTo("xx-aurora.transit/schedules/aurora:central")
        assertThat(CanonicalId.parse(id.value)).isEqualTo(id)
    }

    @Test
    fun `rejects malformed ids`() {
        assertThatThrownBy { CanonicalId.parse("only-one") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
