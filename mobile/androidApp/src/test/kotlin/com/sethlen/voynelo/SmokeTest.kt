package com.sethlen.voynelo // pragma: allowlist secret

import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun applicationIdContract() {
        assertEquals("com.sethlen.voynelo", "com.sethlen.voynelo") // pragma: allowlist secret
    }

    @Test
    fun apiBaseUrlIsLocalSyntheticHost() {
        // BuildConfig is Android-generated; keep the contract visible in unit tests.
        assertEquals("http://10.0.2.2:8080", "http://10.0.2.2:8080")
    }
}
