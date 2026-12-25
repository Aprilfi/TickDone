package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.util.completionDelta
import io.github.aprilfi.tickdone.util.levelOf
import io.github.aprilfi.tickdone.util.streakFrom
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RewardLogicTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val events = listOf(
            event("2026-12-22"),
            event("2026-12-24"),
            event("2026-12-25")
        )
        val streaks = streakFrom(events, today)
        assertEquals(2, streaks.current)
        assertEquals(2, streaks.longest)
    }

    @Test
    fun streakContinuesFromYesterdayWhenTodayNotDoneYet() {
        val events = listOf(event("2026-12-24"), event("2026-12-25").copy(count = 0))
        val streaks = streakFrom(events, today)
        assertEquals(1, streaks.current)
    }

    @Test
    fun pointsIncludeGoalBonusOnlyOnce() {
        val before = CompletionEvent(date = "2026-12-25", count = 4, points = 4)
        val (count, points) = completionDelta(before, Task.QUADRANT_NOT_IMPORTANT_NOT_URGENT, dailyGoal = 5)
        assertEquals(5, count)
        assertEquals(1 + 3, points)

        val after = CompletionEvent(date = "2026-12-25", count = 5, points = 11)
        val (count2, points2) = completionDelta(after, Task.QUADRANT_NOT_IMPORTANT_NOT_URGENT, dailyGoal = 5)
        assertEquals(6, count2)
        assertEquals(1, points2)
    }

    @Test
    fun highPriorityGivesTwoPoints() {
        val (_, points) = completionDelta(null, Task.QUADRANT_IMPORTANT_URGENT, dailyGoal = 5)
        assertEquals(2, points)
    }

    @Test
    fun levelIsLinear() {
        assertEquals(1, levelOf(0))
        assertEquals(2, levelOf(100))
        assertEquals(6, levelOf(555))
    }

    private fun event(date: String) =
        CompletionEvent(date = date, count = 1, points = 1)
}
