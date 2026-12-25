package io.github.aprilfi.tickdone.util

import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import java.time.Instant
import java.time.ZoneId

data class TodayGroups(
    val overdue: List<TaskWithDetails>,
    val today: List<TaskWithDetails>
) {
    val isEmpty: Boolean
        get() = overdue.isEmpty() && today.isEmpty()
}

fun groupToday(
    tasks: List<TaskWithDetails>,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): TodayGroups {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val startOfToday = now.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    val startOfTomorrow = now.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val open = tasks.filter { !it.task.completed && it.task.dueAt != null }
    return TodayGroups(
        overdue = open.filter { (it.task.dueAt ?: 0L) < startOfToday }.sortedBy { it.task.dueAt },
        today = open.filter {
            val due = it.task.dueAt ?: 0L
            due >= startOfToday && due < startOfTomorrow
        }.sortedBy { it.task.dueAt }
    )
}
