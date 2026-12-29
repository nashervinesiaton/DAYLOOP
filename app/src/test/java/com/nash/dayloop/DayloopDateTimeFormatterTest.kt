package com.nash.dayloop

import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class DayloopDateTimeFormatterTest {
    private val date = LocalDate.of(2026, 12, 29)

    @Test
    fun formatsDatesWithoutChangingTheDate() {
        assertEquals(
            "29/12/2026",
            DayloopDateTimeFormatter.formatDate(
                date,
                DateDisplayFormat.DAY_MONTH_YEAR,
                Locale.US
            )
        )
        assertEquals(
            "12/29/2026",
            DayloopDateTimeFormatter.formatDate(
                date,
                DateDisplayFormat.MONTH_DAY_YEAR,
                Locale.US
            )
        )
        assertEquals(
            "2026-12-29",
            DayloopDateTimeFormatter.formatDate(
                date,
                DateDisplayFormat.YEAR_MONTH_DAY,
                Locale.US
            )
        )
        assertEquals(LocalDate.of(2026, 12, 29), date)
    }

    @Test
    fun formatsTimesInTwelveAndTwentyFourHourStyles() {
        val time = LocalTime.of(14, 30)

        assertEquals(
            "2:30 PM",
            DayloopDateTimeFormatter.formatTime(
                time,
                TimeDisplayFormat.TWELVE_HOUR,
                Locale.US
            )
        )
        assertEquals(
            "14:30",
            DayloopDateTimeFormatter.formatTime(
                time,
                TimeDisplayFormat.TWENTY_FOUR_HOUR,
                Locale.US
            )
        )
        assertEquals(LocalTime.of(14, 30), time)
    }
}
