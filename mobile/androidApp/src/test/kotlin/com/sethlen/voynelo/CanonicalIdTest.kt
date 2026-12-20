package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.data.schedule.CanonicalId // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CanonicalIdTest {
    @Test
    fun parsesProviderFeedExternal() {
        val id = CanonicalId.parse("xx-aurora.transit/schedules/aurora:harbour")
        assertEquals("xx-aurora.transit", id!!.providerId)
        assertEquals("schedules", id.feedId)
        assertEquals("aurora:harbour", id.externalId)
        assertEquals("xx-aurora.transit/schedules/aurora:harbour", id.path)
    }

    @Test
    fun rejectsMalformed() {
        assertNull(CanonicalId.parse("only-one"))
        assertNull(CanonicalId.parse("a/b"))
        assertNull(CanonicalId.parse("//missing"))
    }
}
