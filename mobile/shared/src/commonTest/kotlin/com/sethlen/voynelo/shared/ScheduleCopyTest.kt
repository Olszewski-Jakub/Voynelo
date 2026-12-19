package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.NearbyStop // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.ScheduleCopy // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyNextDepartureLabel // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.nearbyPlatformLabel // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleCopyTest {
    @Test
    fun `custom copy replaces english nearby phrases`() {
        val stop =
            NearbyStop(
                id = "xx-aurora/transit/aurora:college-green",
                externalId = "aurora:college-green",
                name = "Aurora College Green",
                distanceM = 12.5,
                providerId = "xx-aurora",
                feedId = "transit",
                platformCode = "CG1",
            )
        val copy =
            ScheduleCopy(
                noRemainingDeparture = "NONE",
                platform = { code -> "PLAT $code" },
            )
        assertEquals("NONE", nearbyNextDepartureLabel(stop, copy))
        assertEquals("PLAT CG1", nearbyPlatformLabel(stop, copy))
    }
}
