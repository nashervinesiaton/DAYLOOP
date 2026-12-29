package com.nash.dayloop

import com.nash.dayloop.data.reminders.TaskReminderTime
import com.nash.dayloop.data.reminders.TaskReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TaskReminderTimeTest {
    @Test
    fun schedulePresetsResolveRelativeToTaskLocalDateAndTime() {
        val date = LocalDate.of(2027, 1, 12)
        val time = LocalTime.of(14, 30)
        val scheduledAt = date.atTime(time).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()

        assertEquals(
            scheduledAt,
            TaskReminderTime.resolve(
                TaskReminderType.AT_SCHEDULED_TIME,
                date,
                time,
                zoneId = ZoneId.of("UTC")
            )
        )
        assertEquals(
            scheduledAt - 5 * 60_000L,
            TaskReminderTime.resolve(
                TaskReminderType.FIVE_MINUTES_BEFORE,
                date,
                time,
                zoneId = ZoneId.of("UTC")
            )
        )
        assertEquals(
            scheduledAt - 60 * 60_000L,
            TaskReminderTime.resolve(
                TaskReminderType.ONE_HOUR_BEFORE,
                date,
                time,
                zoneId = ZoneId.of("UTC")
            )
        )
    }

    @Test
    fun customReminderDoesNotRequireTaskSchedule() {
        val customAt = Instant.parse("2027-01-12T10:00:00Z").toEpochMilli()

        assertEquals(
            customAt,
            TaskReminderTime.resolve(
                TaskReminderType.CUSTOM,
                plannedDate = null,
                scheduledTime = null,
                customAtEpochMillis = customAt,
                zoneId = ZoneId.of("UTC")
            )
        )
    }

    @Test
    fun schedulePresetRequiresTaskDateAndTime() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskReminderTime.resolve(
                TaskReminderType.AT_SCHEDULED_TIME,
                plannedDate = LocalDate.of(2027, 1, 12),
                scheduledTime = null,
                zoneId = ZoneId.of("UTC")
            )
        }
    }

    @Test
    fun pastReminderTimeIsRejected() {
        val now = Instant.parse("2027-01-12T10:00:00Z").toEpochMilli()

        assertThrows(IllegalArgumentException::class.java) {
            TaskReminderTime.validateFuture(now - 1, now)
        }
    }
}
