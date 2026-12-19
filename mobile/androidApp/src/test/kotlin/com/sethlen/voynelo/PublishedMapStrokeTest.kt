package com.sethlen.voynelo // pragma: allowlist secret

import androidx.compose.ui.graphics.Color
import com.sethlen.voynelo.ui.route.publishedMapStroke // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PublishedMapStrokeTest {
    @Test
    fun usesPublishedRouteColourAndKeepsMissingColourNeutral() {
        assertEquals(Color(0xFF1F6FEB), publishedMapStroke("1F6FEB"))
        assertEquals(Color(0xFF0E8A5F), publishedMapStroke("0E8A5F"))
        assertEquals(Color(0xFF5F6368), publishedMapStroke(null))
        assertEquals(Color(0xFF5F6368), publishedMapStroke("teal"))
        assertNotEquals(Color(0xFF1F6FEB), publishedMapStroke(null))
    }
}
