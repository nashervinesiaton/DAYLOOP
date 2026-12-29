package com.nash.dayloop.ui.preferences

import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.TimeDisplayFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DayloopDateTimeFormatter {
    fun formatDate(
        date: LocalDate,
        format: DateDisplayFormat,
        locale: Locale = Locale.getDefault(),
        includeWeekday: Boolean = false
    ): String {
        val numericDate = date.format(DateTimeFormatter.ofPattern(format.pattern, locale))
        if (!includeWeekday) return numericDate
        val weekday = date.format(DateTimeFormatter.ofPattern("EEEE", locale))
        return "$weekday, $numericDate"
    }

    fun formatDateRange(
        start: LocalDate,
        end: LocalDate,
        format: DateDisplayFormat,
        locale: Locale = Locale.getDefault()
    ): String = "${formatDate(start, format, locale)} – ${formatDate(end, format, locale)}"

    fun formatTime(
        time: LocalTime,
        format: TimeDisplayFormat,
        locale: Locale = Locale.getDefault()
    ): String {
        val pattern = if (format.is24Hour) "HH:mm" else "h:mm a"
        return time.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun formatDateTime(
        dateTime: LocalDateTime,
        dateFormat: DateDisplayFormat,
        timeFormat: TimeDisplayFormat,
        locale: Locale = Locale.getDefault()
    ): String = "${formatDate(dateTime.toLocalDate(), dateFormat, locale)} " +
        formatTime(dateTime.toLocalTime(), timeFormat, locale)
}
