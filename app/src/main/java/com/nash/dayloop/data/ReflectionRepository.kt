package com.nash.dayloop.data

import com.nash.dayloop.ui.model.TaskItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class ReflectionRepository(private val taskRepository: TaskRepository) {
    fun observeWeek(
        weekStart: LocalDate,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        weekStartsOn: DayOfWeek = DayOfWeek.MONDAY
    ): Flow<ReflectionWeekSummary> =
        combine(
            taskRepository.tasks,
            taskRepository.observeAllTaskActivities()
        ) { tasks: List<TaskItem>, activities ->
            ReflectionCalculator.calculate(
                weekStart,
                today,
                tasks,
                activities,
                zoneId,
                weekStartsOn
            )
        }.flowOn(Dispatchers.Default)
}
