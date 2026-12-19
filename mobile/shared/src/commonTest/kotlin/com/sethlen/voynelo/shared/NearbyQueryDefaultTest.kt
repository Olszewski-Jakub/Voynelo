package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.NearbyQuery // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals

class NearbyQueryDefaultTest {
    @Test
    fun `default nearby radius matches the shared Android and iOS search distance`() {
        assertEquals(2000, NearbyQuery.DEFAULT_RADIUS_M)
        val query = NearbyQuery(lat = 53.3444, lon = -6.2597)
        assertEquals(2000, query.radiusM)
        assertEquals(50, query.limit)
    }
}
