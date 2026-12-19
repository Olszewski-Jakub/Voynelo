package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.ui.extractPublishedErrorMessage // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Test

class PublishedErrorMessageTest {
    @Test
    fun extractsApiMessageAndLeavesPlainText() {
        val body =
            "{\"status\":404,\"error\":\"Not Found\",\"message\":\"Stop missing not found\"}"
        assertEquals("Stop missing not found", extractPublishedErrorMessage(body))
        assertEquals("Network failure", extractPublishedErrorMessage("Network failure"))
        assertEquals("{not-json", extractPublishedErrorMessage("{not-json"))
        assertEquals(
            "Stop 'aurora:missing-stop' not found",
            extractPublishedErrorMessage("{\"message\":\"Stop 'aurora:missing-stop' not found\"}"),
        )
    }
}
