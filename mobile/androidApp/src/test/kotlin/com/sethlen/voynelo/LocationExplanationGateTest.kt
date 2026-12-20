package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.ui.nearby.InMemoryBooleanFlagStore // pragma: allowlist secret
import com.sethlen.voynelo.ui.nearby.LocationExplanationGate // pragma: allowlist secret
import org.junit.Assert.assertFalse // pragma: allowlist secret
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationExplanationGateTest {
    @Test
    fun firstLaunchNeedsExplanationThenNeverAgain() {
        val store = InMemoryBooleanFlagStore()
        assertTrue(LocationExplanationGate.needsExplanation(store))
        LocationExplanationGate.markExplained(store)
        assertFalse(LocationExplanationGate.needsExplanation(store)) // pragma: allowlist secret
    }
}
