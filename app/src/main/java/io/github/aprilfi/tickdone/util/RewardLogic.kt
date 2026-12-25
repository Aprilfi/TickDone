package io.github.aprilfi.tickdone.util

import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.Task
import java.time.LocalDate
import kotlin.math.max

data class StreakInfo(val current: Int, val longest: Int)

fun streakFrom(events: List<CompletionEvent>, today: LocalDate): StreakInfo {
    val dates = events.filter { it.count > 0 }
        .map { LocalDate.parse(it.date) }
        .toSet()
        .sortedDescending()
    if (dates.isEmpty()) return StreakInfo(0, 0)

    var longest = 0
    var run = 0
    var prev: LocalDate? = null
    for (date in dates) {
        run = if (prev == null || prev.minusDays(1) == date) run + 1 else 1
        longest = max(longest, run)
        prev = date
    }

    var current = 0
    var cursor = if (today in dates) today else today.minusDays(1)
    while (cursor in dates) {
        current++
        cursor = cursor.minusDays(1)
    }
    return StreakInfo(current, longest)
}

fun completionDelta(event: CompletionEvent?, quadrant: Int, dailyGoal: Int): Pair<Int, Int> {
    val base = if (quadrant == Task.QUADRANT_IMPORTANT_URGENT) 2 else 1
    val oldCount = event?.count ?: 0
    val newCount = oldCount + 1
    val bonus = if (dailyGoal > 0 && oldCount < dailyGoal && newCount >= dailyGoal) 3 else 0
    return newCount to (base + bonus)
}

fun levelOf(totalPoints: Int): Int = totalPoints / 100 + 1
