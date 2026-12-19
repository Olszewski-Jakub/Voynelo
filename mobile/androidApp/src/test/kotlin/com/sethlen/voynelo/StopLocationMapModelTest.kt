package com.sethlen.voynelo // pragma: allowlist secret // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.publishedStopCoordinate // pragma: allowlist secret
import org.junit.Assert.assertEquals // pragma: allowlist secret
import org.junit.Assert.assertNull // pragma: allowlist secret
import org.junit.Test // pragma: allowlist secret

class StopLocationMapModelTest {
    @Test
    fun mapCoordinateUsesOnlyPublishedFiniteCoordinates() {
        assertEquals(53.3444 to -6.2597, publishedStopCoordinate(53.3444, -6.2597))
        assertNull(publishedStopCoordinate(null, -6.2597))
        assertNull(publishedStopCoordinate(53.3444, null))
        assertNull(publishedStopCoordinate(Double.NaN, -6.2597))
        assertNull(publishedStopCoordinate(91.0, -6.2597))
        assertNull(publishedStopCoordinate(53.3444, 181.0))
    }
}
