package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.ScheduleHonesty // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse // pragma: allowlist secret
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleHonestyTest {
    @Test
    fun `xx and synthetic ids are labelled demo packs`() {
        assertTrue(ScheduleHonesty.looksSyntheticProvider("xx-aurora.transit"))
        assertTrue(ScheduleHonesty.looksSyntheticLabel("Aurora Isles (Synthetic)"))
        assertFalse(ScheduleHonesty.looksSyntheticProvider("ie.nta")) // pragma: allowlist secret
    }

    @Test
    fun `empty result set does not invent a source caption`() {
        assertNull(ScheduleHonesty.scheduleSourceNote(emptyList()))
    }

    @Test
    fun `synthetic nearby results keep the demo pin and name the pack`() {
        val note =
            ScheduleHonesty.nearbyOriginNote(
                usingDeviceOrigin = false, // pragma: allowlist secret
                baseNote = "Fixed demo pin — not live GPS.",
                providerIds = listOf("xx-aurora.transit"),
            )
        assertEquals(
            "Fixed demo pin — not live GPS. Labelled synthetic demo pack. Not a live operator feed.",
            note,
        )
    }

    @Test
    fun `operator nearby results do not call the published schedule synthetic`() {
        val note =
            ScheduleHonesty.nearbyOriginNote(
                usingDeviceOrigin = false, // pragma: allowlist secret
                baseNote = "Fixed demo pin — not live GPS.",
                providerIds = listOf("ie.nta"),
            )
        assertEquals(
            "Fixed demo pin — not live GPS. Published operator schedule. Not live GPS and not a live NTA feed.",
            note,
        )
        assertFalse(note.contains("synthetic", ignoreCase = true)) // pragma: allowlist secret
    }

    @Test
    fun `device origin note stays the one-shot GPS copy`() {
        val base = "One-shot device fix for this nearby query only — not stored as travel history."
        assertEquals(
            base,
            ScheduleHonesty.nearbyOriginNote(
                usingDeviceOrigin = true,
                baseNote = base,
                providerIds = listOf("ie.nta"),
            ),
        )
    }
}
