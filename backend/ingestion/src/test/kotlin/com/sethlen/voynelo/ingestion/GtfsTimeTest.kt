package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class GtfsTimeTest {
    @Test
    fun `parses times beyond 24 hours`() {
        assertThat(GtfsTime.parseToSeconds("25:30:00")).isEqualTo(25 * 3600 + 30 * 60)
        assertThat(GtfsTime.formatSeconds(25 * 3600 + 30 * 60)).isEqualTo("25:30:00")
    }

    @Test
    fun `parses midnight and ordinary times`() {
        assertThat(GtfsTime.parseToSeconds("00:00:00")).isEqualTo(0)
        assertThat(GtfsTime.parseToSeconds("08:05:09")).isEqualTo(8 * 3600 + 5 * 60 + 9)
    }

    @Test
    fun `formats single-digit hours with a leading zero`() {
        assertThat(GtfsTime.formatSeconds(8 * 3600 + 3 * 60)).isEqualTo("08:03:00")
        assertThat(GtfsTime.formatSeconds(25 * 3600 + 15 * 60)).isEqualTo("25:15:00")
    }

    @Test
    fun `rejects malformed times`() {
        assertThatThrownBy { GtfsTime.parseToSeconds("24:60:00") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
