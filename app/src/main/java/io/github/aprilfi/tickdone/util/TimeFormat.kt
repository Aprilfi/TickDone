package io.github.aprilfi.tickdone.util

import io.github.aprilfi.tickdone.data.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun currentMinutesOfDay(zone: ZoneId = ZoneId.systemDefault()): Int {
    val t = Instant.now().atZone(zone).toLocalTime()
    return t.hour * 60 + t.minute
}

private val shortDateFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
private val fullDateFormatter = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)

fun formatShortDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(shortDateFormatter)

fun formatFullDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(fullDateFormatter)

fun formatTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(timeFormatter)

fun startOfDay(millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        .atStartOfDay(zone).toInstant().toEpochMilli()

fun formatDue(task: Task, nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
    val due = task.dueAt ?: return ""
    val date = formatShortDate(due, zone)
    return if (task.hasTime) "$date ${formatTime(due, zone)}" else date
}

fun isOverdue(task: Task, nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Boolean {
    val due = task.dueAt ?: return false
    if (task.completed) return false
    val threshold = if (task.hasTime) {
        due
    } else {
        Instant.ofEpochMilli(due).atZone(zone).toLocalDate().plusDays(1)
            .atStartOfDay(zone).toInstant().toEpochMilli()
    }
    return threshold < nowMillis
}

fun todayTitle(nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String =
    formatFullDate(startOfDay(nowMillis, zone), zone)

fun dateOf(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
