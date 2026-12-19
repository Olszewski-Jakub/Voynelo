package com.sethlen.voynelo.routing // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class EncodedPolylineTest {
    @Test
    fun `decodes the published Google polyline example`() {
        val decoded = EncodedPolyline.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertThat(decoded).hasSize(3)
        assertThat(decoded[0].lat).isEqualTo(38.5)
        assertThat(decoded[0].lon).isEqualTo(-120.2)
        assertThat(decoded[1].lat).isEqualTo(40.7)
        assertThat(decoded[1].lon).isEqualTo(-120.95)
        assertThat(decoded[2].lat).isEqualTo(43.252)
        assertThat(decoded[2].lon).isEqualTo(-126.453)
    }

    @Test
    fun `decodes an OTP walking sample onto the Aurora canvas`() {
        val bounded = EncodedPolyline.decodeBounded("oyqdIbree@oF?{J??{^?w[", maxPoints = 2000)
        assertThat(bounded.truncated).isFalse() // pragma: allowlist secret
        assertThat(bounded.points).hasSize(5)
        assertThat(bounded.points.first().lat).isEqualTo(53.3444)
        assertThat(bounded.points.first().lon).isEqualTo(-6.2597)
        assertThat(bounded.points.last().lat).isEqualTo(53.3475)
        assertThat(bounded.points.last().lon).isEqualTo(-6.25)
    }

    @Test
    fun `malformed polyline stays empty instead of inventing endpoints`() {
        val bounded = EncodedPolyline.decodeBounded("???", maxPoints = 2000)
        assertThat(bounded.points).isEmpty()
        assertThat(bounded.truncated).isFalse() // pragma: allowlist secret
    }

    @Test
    fun `blank geometry stays empty`() {
        assertThat(EncodedPolyline.decodeBounded("  ", maxPoints = 2000).points).isEmpty()
        assertThat(EncodedPolyline.decodeBounded(null, maxPoints = 2000).points).isEmpty()
    }

    @Test
    fun `bounded decode keeps the last published point when truncated`() {
        val encoded = "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val bounded = EncodedPolyline.decodeBounded(encoded, maxPoints = 2)
        assertThat(bounded.truncated).isTrue()
        assertThat(bounded.points).hasSize(2)
        assertThat(bounded.points.first().lat).isEqualTo(38.5)
        assertThat(bounded.points.last().lat).isEqualTo(43.252)
        assertThat(bounded.points.last().lon).isEqualTo(-126.453)
    }
}
