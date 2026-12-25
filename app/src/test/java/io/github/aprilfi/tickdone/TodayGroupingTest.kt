package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.util.groupToday
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayGroupingTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val now: Long =
        LocalDateTime.of(2026, 12, 25, 10, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun overdueGoesToOverdueGroup() {
        val task = Task(listId = 1, title = "old", dueAt = now - 86_400_000L)
        val groups = groupToday(listOf(TaskWithDetails(task = task)), now, zone)
        assertEquals(1, groups.overdue.size)
        assertTrue(groups.today.isEmpty())
    }

    @Test
    fun todayWindowIsStartToEndOfDay() {
        val morning = LocalDateTime.of(2026, 12, 25, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val tomorrow = LocalDateTime.of(2026, 12, 26, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val groups = groupToday(
            listOf(
                TaskWithDetails(task = Task(listId = 1, title = "a", dueAt = morning)),
                TaskWithDetails(task = Task(listId = 1, title = "b", dueAt = tomorrow))
            ),
            now,
            zone
        )
        assertEquals(1, groups.today.size)
        assertTrue(groups.overdue.isEmpty())
    }

    @Test
    fun completedTasksAreIgnored() {
        val task = Task(listId = 1, title = "done", dueAt = now, completed = true, completedAt = now)
        val groups = groupToday(listOf(TaskWithDetails(task = task)), now, zone)
        assertTrue(groups.isEmpty)
    }
}
