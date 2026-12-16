package com.sethlen.voynelo.domain // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class IdentityTest {
    @Test
    fun `region id rejects uppercase`() {
        assertThatThrownBy { RegionId("IE") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `provider id requires namespace`() {
        assertThatThrownBy { ProviderId("nta") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
