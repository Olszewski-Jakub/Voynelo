package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.FreshnessKind // pragma: allowlist secret
import com.sethlen.voynelo.data.parseFreshness // pragma: allowlist secret
import com.sethlen.voynelo.data.userLabel // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Test

class FreshnessTest {
    @Test
    fun mapsKnownLabels() {
        assertEquals(FreshnessKind.SCHEDULED, parseFreshness("SCHEDULED"))
        assertEquals(FreshnessKind.STALE, parseFreshness("stale"))
        assertEquals(FreshnessKind.CANCELLED, parseFreshness("CANCELLED"))
        assertEquals(FreshnessKind.UNKNOWN, parseFreshness(null))
        assertEquals(FreshnessKind.UNKNOWN, parseFreshness("invented-live"))
    }

    @Test
    fun userFacingLabelsDoNotClaimLiveGps() {
        assertEquals("Scheduled", FreshnessKind.SCHEDULED.userLabel())
        assertEquals("Stale", FreshnessKind.STALE.userLabel())
        assertEquals("Live (operator)", FreshnessKind.LIVE_OPERATOR.userLabel())
    }
}
