package com.sethlen.voynelo // pragma: allowlist secret

import androidx.compose.ui.graphics.Color
import com.sethlen.voynelo.ui.components.publishedHexColor // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteBadgeColorTest {
    @Test
    fun parsesPublishedSixDigitColoursAndRejectsInvalidValues() {
        assertEquals(Color(0xFF1F6FEB), publishedHexColor("1F6FEB"))
        assertEquals(Color(0xFF1F6FEB), publishedHexColor("#1f6feb"))
        assertNull(publishedHexColor(null))
        assertNull(publishedHexColor(" "))
        assertNull(publishedHexColor("teal"))
        assertNull(publishedHexColor("1F6FE"))
        assertNull(publishedHexColor("GGGGGG"))
    }
}
