package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class GtfsRouteModeTest {
    @Test
    fun `maps basic GTFS route types`() {
        assertThat(GtfsRouteMode.of(0)).isEqualTo("TRAM")
        assertThat(GtfsRouteMode.of(2)).isEqualTo("RAIL")
        assertThat(GtfsRouteMode.of(3)).isEqualTo("BUS")
        assertThat(GtfsRouteMode.of(4)).isEqualTo("FERRY")
    }

    @Test
    fun `maps extended coach and rail ranges`() {
        assertThat(GtfsRouteMode.of(200)).isEqualTo("COACH")
        assertThat(GtfsRouteMode.of(102)).isEqualTo("RAIL")
        assertThat(GtfsRouteMode.of(900)).isEqualTo("TRAM")
    }

    @Test
    fun `unknown route type stays null`() {
        assertThat(GtfsRouteMode.of(42)).isNull()
        assertThat(GtfsRouteMode.of(-1)).isNull()
    }
}
