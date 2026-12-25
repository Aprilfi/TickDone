package io.github.aprilfi.tickdone.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

data class Recurrence(
    val type: String,
    val weekdays: Set<Int> = emptySet(),
    val monthDays: Set<Int> = emptySet(),
    val intervalDays: Int = 1
)

object RecurrenceCodec {

    const val NONE = "none"

    fun encode(r: Recurrence): String = when (r.type) {
        "weekly" -> "weekly:" + r.weekdays.sorted().joinToString(",")
        "monthly" -> "monthly:" + r.monthDays.sorted().joinToString(",")
        "every" -> "every:${r.intervalDays}"
        else -> r.type
    }

    fun decode(raw: String?): Recurrence? {
        if (raw.isNullOrBlank() || raw == NONE) return null
        val parts = raw.split(":")
        return when (parts[0]) {
            "daily" -> Recurrence("daily")
            "workdays" -> Recurrence("workdays")
            "yearly" -> Recurrence("yearly")
            "weekly" -> Recurrence(
                "weekly",
                weekdays = parts.getOrNull(1)?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet()
                    ?: emptySet()
            )
            "monthly" -> Recurrence(
                "monthly",
                monthDays = parts.getOrNull(1)?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet()
                    ?: emptySet()
            )
            "every" -> Recurrence("every", intervalDays = parts.getOrNull(1)?.toIntOrNull() ?: 1)
            else -> null
        }
    }

    fun nextOccurrence(from: LocalDateTime, r: Recurrence): LocalDateTime? {
        val time = from.toLocalTime()
        var date = from.toLocalDate()
        return when (r.type) {
            "daily" -> date.plusDays(1).atTime(time)
            "workdays" -> nextWorkday(date).atTime(time)
            "yearly" -> yearlyNext(date, date).atTime(time)
            "every" -> date.plusDays(r.intervalDays.toLong().coerceAtLeast(1)).atTime(time)
            "weekly" -> {
                val days = r.weekdays.filter { it in 1..7 }
                if (days.isEmpty()) null else nextWeekdayIn(date, days.toSet()).atTime(time)
            }
            "monthly" -> {
                val days = r.monthDays.filter { it in 1..31 }
                if (days.isEmpty()) null else nextMonthDay(date, days.toSet()).atTime(time)
            }
            else -> null
        }
    }

    private fun nextWorkday(date: LocalDate): LocalDate {
        var d = date.plusDays(1)
        while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) d = d.plusDays(1)
        return d
    }

    private fun nextWeekdayIn(from: LocalDate, days: Set<Int>): LocalDate {
        var d = from.plusDays(1)
        while (d.dayOfWeek.value !in days) d = d.plusDays(1)
        return d
    }

    private fun nextMonthDay(from: LocalDate, days: Set<Int>): LocalDate {
        var cursor = from
        repeat(14) {
            cursor = cursor.plusDays(1)
            if (cursor.dayOfMonth in days) return cursor
        }
        return from.plusMonths(1)
    }

    private fun yearlyNext(from: LocalDate, original: LocalDate): LocalDate {
        var year = from.year
        if (from > original) year = from.year + 1
        val day = minOf(original.dayOfMonth, LocalDate.of(year, original.monthValue, 1).lengthOfMonth())
        return LocalDate.of(year, original.monthValue, day)
    }
}
