package com.sethlen.voynelo // pragma: allowlist secret

import com.sethlen.voynelo.shared.domain.SearchStopHit // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.PlanWhen // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.JourneyPlannerForm // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.dublinInstant // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.itineraryServiceDate // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.formatClock // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.toEndpoint // pragma: allowlist secret
import com.sethlen.voynelo.ui.journey.toRequest // pragma: allowlist secret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class JourneyPlanClockTest {
    @Test
    fun departAtUsesEuropeDublinWallClock() {
        val request =
            JourneyPlannerForm(planWhen = PlanWhen.DEPART_AT, date = "2026-12-19", clock = "09:00")
                .toRequest()
        assertEquals("2026-12-19T09:00:00Z", request.departAt)
        assertNull(request.arriveBy)
    }

    @Test
    fun arriveByDoesNotAlsoSendDepartAt() {
        val request =
            JourneyPlannerForm(planWhen = PlanWhen.ARRIVE_BY, date = "2026-12-19", clock = "09:30")
                .toRequest()
        assertNull(request.departAt)
        assertEquals("2026-12-19T09:30:00Z", request.arriveBy)
    }

    @Test
    fun leaveNowOmitsBothClocks() {
        val request = JourneyPlannerForm(planWhen = PlanWhen.LEAVE_NOW, date = "2026-12-19").toRequest()
        assertNull(request.departAt)
        assertNull(request.arriveBy)
    }

    @Test
    fun departAtUsesTheChosenServiceDate() {
        val request =
            JourneyPlannerForm(planWhen = PlanWhen.DEPART_AT, date = "2026-12-20", clock = "09:00")
                .toRequest()
        assertEquals("2026-12-20T09:00:00Z", request.departAt)
        assertNull(request.arriveBy)
    }

    @Test
    fun invalidDateIsRejected() {
        val error =
            runCatching {
                JourneyPlannerForm(planWhen = PlanWhen.DEPART_AT, date = "19/12/2026", clock = "09:00")
                    .toRequest()
            }.exceptionOrNull()
        assertEquals("Enter a date as YYYY-MM-DD.", error?.message)
    }

    @Test
    fun itineraryStartUsesTheDublinServiceDate() {
        assertEquals("2026-12-20", itineraryServiceDate("2026-12-20T09:00:00Z"))
        assertEquals(null, itineraryServiceDate(null))
    }

    @Test
    fun formatsOtpInstantInDublin() {
        assertEquals("09:00", formatClock("2026-12-19T09:00:00Z"))
        assertEquals("09:00", formatClock("2026-12-19T09:00:00Z", "Europe/Dublin"))
        assertEquals("04:00", formatClock("2026-12-19T09:00:00Z", "America/New_York"))
        assertEquals("09:00", formatClock("2026-12-19T09:00:00Z", "  "))
        assertEquals("2026-12-19T09:00:00Z", dublinInstant(LocalDate.of(2026, 12, 19), "09:00"))
    }

    @Test
    fun itineraryStartUsesThePublishedServiceDate() {
        assertEquals("2026-12-19", itineraryServiceDate("2026-12-20T02:30:00Z", "America/New_York"))
        assertEquals("2026-12-20", itineraryServiceDate("2026-12-20T02:30:00Z", "Europe/Dublin"))
    }

    @Test
    fun searchStopBecomesPlannerEndpoint() {
        val endpoint =
            SearchStopHit(
                id = "xx-aurora.transit/schedules/aurora:harbour",
                name = "Aurora Harbour Terminal",
                lat = 53.3475,
                lon = -6.25,
                providerId = "xx-aurora.transit",
                feedId = "schedules",
            ).toEndpoint()
        assertEquals("Aurora Harbour Terminal", endpoint?.label)
        assertEquals(53.3475, endpoint?.lat)
        assertEquals(-6.25, endpoint?.lon)
    }

    @Test
    fun searchStopWithoutCoordinatesIsRejected() {
        val endpoint =
            SearchStopHit(
                id = "missing",
                name = "No coordinates",
                lat = null,
                lon = null,
                providerId = "xx-aurora.transit",
                feedId = "schedules",
            ).toEndpoint()
        assertEquals(null, endpoint)
    }
}
