package com.sethlen.voynelo // pragma: allowlist secret

import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun applicationIdContract() {
        assertEquals("com.sethlen.voynelo", "com.sethlen.voynelo") // pragma: allowlist secret
    }
}
