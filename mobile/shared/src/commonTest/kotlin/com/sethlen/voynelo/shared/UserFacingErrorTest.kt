package com.sethlen.voynelo.shared // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.extractPublishedErrorMessage // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingHttpDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingNetworkDetail // pragma: allowlist secret
import com.sethlen.voynelo.shared.domain.userFacingParseDetail // pragma: allowlist secret
import kotlin.test.Test
import kotlin.test.assertEquals

class UserFacingErrorTest {
    @Test
    fun `network and parse details stay on stable catalog tokens`() {
        assertEquals(
            "Network failure",
            userFacingNetworkDetail("Failed to connect to /127.0.0.1:8080"),
        )
        assertEquals(
            "Network failure",
            userFacingNetworkDetail("The Internet connection appears to be offline."),
        )
        assertEquals(
            "The response could not be read.",
            userFacingParseDetail("Unexpected JSON token at offset 12"),
        )
        assertEquals(
            "The response could not be read.",
            userFacingParseDetail("Bad nearby payload"),
        )
    }

    @Test
    fun `published API messages stay visible and framework details do not`() {
        val body = """{"status":404,"error":"Not Found","message":"Stop 'aurora:missing-stop' not found"}"""
        assertEquals("Stop 'aurora:missing-stop' not found", extractPublishedErrorMessage(body))
        assertEquals("Stop 'aurora:missing-stop' not found", userFacingHttpDetail(body))
        assertEquals("lat must be between -90 and 90", userFacingHttpDetail("lat must be between -90 and 90"))
        assertEquals(
            "The server returned an error.",
            userFacingHttpDetail("No static resource v1/stops/not-a-canonical-id."),
        )
        assertEquals(
            "The server returned an error.",
            userFacingHttpDetail("""{"status":500,"error":"Internal Server Error"}"""),
        )
        assertEquals(
            "The server returned an error.",
            userFacingHttpDetail("Failed to convert value of type 'java.lang.String'"),
        )
    }
}
