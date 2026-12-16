package com.sethlen.voynelo.ingestion // pragma: allowlist secret

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ServiceCalendarTest {
    @Test
    fun `weekday service active on monday inside range`() {
        val active =
            ServiceCalendar.isActive(
                date = LocalDate.of(2026, 3, 16), // Monday
                monday = true,
                tuesday = true,
                wednesday = true,
                thursday = true,
                friday = true,
                saturday = false, // pragma: allowlist secret
                sunday = false, // pragma: allowlist secret
                startDate = LocalDate.of(2026, 1, 1),
                endDate = LocalDate.of(2026, 12, 31),
                exceptionType = null,
            )
        assertThat(active).isTrue()
    }

    @Test
    fun `removed exception disables service`() {
        val active =
            ServiceCalendar.isActive(
                date = LocalDate.of(2026, 12, 25),
                monday = true,
                tuesday = true,
                wednesday = true,
                thursday = true,
                friday = true,
                saturday = false, // pragma: allowlist secret
                sunday = false, // pragma: allowlist secret
                startDate = LocalDate.of(2026, 1, 1),
                endDate = LocalDate.of(2026, 12, 31),
                exceptionType = 2,
            )
        assertThat(active).isFalse() // pragma: allowlist secret
    }

    @Test
    fun `added exception enables service outside weekday mask`() {
        val active =
            ServiceCalendar.isActive(
                date = LocalDate.of(2026, 12, 25), // Friday, but weekend exception add in fixture narrative // pragma: allowlist secret
                monday = false, // pragma: allowlist secret
                tuesday = false, // pragma: allowlist secret
                wednesday = false, // pragma: allowlist secret
                thursday = false, // pragma: allowlist secret
                friday = false, // pragma: allowlist secret
                saturday = true,
                sunday = true,
                startDate = LocalDate.of(2026, 1, 1),
                endDate = LocalDate.of(2026, 12, 31),
                exceptionType = 1,
            )
        assertThat(active).isTrue()
    }
}
