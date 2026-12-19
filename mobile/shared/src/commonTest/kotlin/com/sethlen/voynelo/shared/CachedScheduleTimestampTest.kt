package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.cachedScheduleTimestampLabel // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CachedScheduleTimestampTest {
    @Test
    fun `missing fetch time stays unavailable`() {
        assertEquals("Cache timestamp unavailable", cachedScheduleTimestampLabel(0L, "Europe/Dublin"))
        assertEquals("Cache timestamp unavailable", cachedScheduleTimestampLabel(-1L, "Europe/Dublin"))
    }

    @Test
    fun `cached departure timestamp uses the board timezone`() {
        val label = cachedScheduleTimestampLabel(1_700_000_000_000L, "Europe/Dublin")
        assertEquals("Cached departures fetched at 2023-11-14 22:13:20 Europe/Dublin", label)
    }

    @Test
    fun `blank timezone falls back to UTC`() {
        val label = cachedScheduleTimestampLabel(1_700_000_000_000L, "  ")
        assertTrue(label.contains("UTC"))
        assertTrue(label.startsWith("Cached departures fetched at "))
    }
}
