package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.publishedRouteFilterLabel // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals

class PublishedRouteFilterLabelTest {
    @Test
    fun prefersPublishedShortName() {
        assertEquals(
            "B1",
            publishedRouteFilterLabel("xx-aurora.transit/schedules/aurora:bus1", listOf("B1")),
        )
        assertEquals(
            "bus1",
            publishedRouteFilterLabel("xx-aurora.transit/schedules/aurora:bus1", listOf(null)),
        )
    }
}
