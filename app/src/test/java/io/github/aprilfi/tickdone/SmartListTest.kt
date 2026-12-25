package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.util.SmartListType
import io.github.aprilfi.tickdone.util.buildSmartList
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartListTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val now: Long =
        LocalDateTime.of(2026, 12, 25, 10, 0).atZone(zone).toInstant().toEpochMilli()

    private fun task(title: String, day: Int, completed: Boolean = false): TaskWithDetails {
        val due = LocalDateTime.of(2026, 12, day, 9, 0).atZone(zone).toInstant().toEpochMilli()
        return TaskWithDetails(
            task = Task(
                listId = 1,
                title = title,
                dueAt = due,
                completed = completed,
                completedAt = if (completed) due else null
            )
        )
    }

    @Test
    fun tomorrowOnlyContainsTomorrow() {
        val sections = buildSmartList(
            listOf(task("a", 26), task("b", 25), task("c", 27)),
            SmartListType.TOMORROW,
            now,
            zone
        )
        assertEquals(1, sections.size)
        assertEquals(listOf("a"), sections[0].tasks.map { it.task.title })
    }

    @Test
    fun nextSevenDaysGroupsByDay() {
        val sections = buildSmartList(
            listOf(task("old", 24), task("today", 25), task("tmr", 26), task("far", 31)),
            SmartListType.NEXT_7_DAYS,
            now,
            zone
        )
        val titles = sections.flatMap { it.tasks.map { t -> t.task.title } }
        assertEquals(listOf("old", "today", "tmr", "far"), titles)
        assertEquals("已逾期", sections.first().title)
    }

    @Test
    fun completedListOnlyCompleted() {
        val sections = buildSmartList(
            listOf(task("done", 24, completed = true), task("open", 26)),
            SmartListType.COMPLETED,
            now,
            zone
        )
        assertEquals(1, sections.size)
        assertEquals(listOf("done"), sections[0].tasks.map { it.task.title })
    }
}
