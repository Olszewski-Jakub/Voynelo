package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.publishedRouteFilterLabel // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Test

class PublishedRouteFilterLabelTest {
    @Test
    fun prefersOnePublishedShortNameAndFallsBackWhenMissingOrConflicting() {
        val routeId = "xx-aurora.transit/schedules/aurora:bus1"
        assertEquals("B1", publishedRouteFilterLabel(routeId, listOf("B1", " B1 ")))
        assertEquals("bus1", publishedRouteFilterLabel(routeId, listOf(null, "  ")))
        assertEquals("bus1", publishedRouteFilterLabel(routeId, listOf("B1", "T1")))
    }
}
