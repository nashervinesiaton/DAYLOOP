package com.nash.dayloop

import com.nash.dayloop.ui.components.calendarDatesForMonth
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DayloopCalendarModelTest {
    @Test
    fun monthGridIncludesPastPresentAndFutureDates() {
        val dates = calendarDatesForMonth(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.MONDAY
        ).flatten()

        assertTrue(dates.contains(LocalDate.of(2026, 12, 1)))
        assertTrue(dates.contains(LocalDate.of(2026, 12, 26)))
        assertTrue(dates.contains(LocalDate.of(2026, 12, 31)))
        assertEquals(31, dates.filterNotNull().size)
    }

    @Test
    fun calendarGridStartsWithLocaleWeekDayAndKeepsWholeWeeks() {
        val weeks = calendarDatesForMonth(
            month = YearMonth.of(2026, 12),
            firstDayOfWeek = DayOfWeek.MONDAY
        )

        assertEquals(7, weeks.first().size)
        assertEquals(5, weeks.size)
        assertEquals(null, weeks.first().first())
        assertEquals(LocalDate.of(2026, 12, 1), weeks.first()[1])
    }
}
