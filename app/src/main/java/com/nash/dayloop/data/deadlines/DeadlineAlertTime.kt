package com.nash.dayloop.data.deadlines

import com.nash.dayloop.ui.model.TaskItem
import java.time.LocalTime
import java.time.ZoneId

enum class DeadlineAlertType(val label: String) {
    DAY_BEFORE("One day before"),
    DEADLINE_DATE("On the deadline date")
}

object DeadlineAlertTime {
    val DEFAULT_LOCAL_TIME: LocalTime = LocalTime.of(9, 0)

    fun calculate(
        task: TaskItem,
        type: DeadlineAlertType,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val deadline = task.deadline ?: return null
        val alertDate = when (type) {
            DeadlineAlertType.DAY_BEFORE -> deadline.minusDays(1)
            DeadlineAlertType.DEADLINE_DATE -> deadline
        }
        val time = task.scheduledTime ?: DEFAULT_LOCAL_TIME
        return alertDate.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
    }
}
