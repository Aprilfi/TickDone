package io.github.aprilfi.tickdone.util

import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SmartListType { TODAY, TOMORROW, NEXT_7_DAYS, COMPLETED, ALL }

data class SmartSection(val title: String, val tasks: List<TaskWithDetails>)

private val dayTitleFormatter = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)

fun buildSmartList(
    tasks: List<TaskWithDetails>,
    type: SmartListType,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): List<SmartSection> {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val today = now.toLocalDate()
    val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val startOfTomorrow = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun dateOf(t: TaskWithDetails): LocalDate? =
        t.task.dueAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }

    return when (type) {
        SmartListType.TODAY -> {
            val groups = groupToday(tasks, nowMillis, zone)
            buildList {
                if (groups.overdue.isNotEmpty()) add(SmartSection("已逾期", groups.overdue))
                add(SmartSection("今天", groups.today))
            }
        }
        SmartListType.TOMORROW -> {
            val list = tasks.filter {
                !it.task.completed && it.task.dueAt != null &&
                    it.task.dueAt!! in startOfTomorrow until today.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
            }.sortedBy { it.task.dueAt }
            listOf(SmartSection("明天", list))
        }
        SmartListType.NEXT_7_DAYS -> {
            val open = tasks.filter {
                !it.task.completed && it.task.dueAt != null &&
                    it.task.dueAt!! < today.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
            }.sortedBy { it.task.dueAt }
            val sections = mutableListOf<SmartSection>()
            val overdue = open.filter { (it.task.dueAt ?: 0L) < startOfToday }
            if (overdue.isNotEmpty()) sections.add(SmartSection("已逾期", overdue))
            (0..6).forEach { offset ->
                val date = today.plusDays(offset.toLong())
                val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val dayTasks = open.filter { (it.task.dueAt ?: 0L) in start until end }
                val title = if (offset == 0) "今天" else if (offset == 1) "明天" else date.format(dayTitleFormatter)
                sections.add(SmartSection(title, dayTasks))
            }
            sections.filter { it.tasks.isNotEmpty() }
        }
        SmartListType.COMPLETED -> listOf(
            SmartSection(
                "已完成",
                tasks.filter { it.task.completed }.sortedByDescending { it.task.completedAt }
            )
        )
        SmartListType.ALL -> buildList {
            val open = tasks.filter { !it.task.completed }
            val done = tasks.filter { it.task.completed }.sortedByDescending { it.task.completedAt }
            if (open.isNotEmpty()) add(SmartSection("未完成", open))
            if (done.isNotEmpty()) add(SmartSection("已完成", done))
        }
    }
}
