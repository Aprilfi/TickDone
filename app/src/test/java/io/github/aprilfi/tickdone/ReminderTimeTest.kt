package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.reminder.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeTest {

    @Test
    fun timedTaskTriggersOffsetBeforeDue() {
        val due = 1_000_000_000_000L
        assertEquals(due, ReminderScheduler.computeTriggerTime(due, hasTime = true, offsetMinutes = 0))
        assertEquals(due - 10 * 60_000L, ReminderScheduler.computeTriggerTime(due, hasTime = true, offsetMinutes = 10))
        assertEquals(due - 60 * 60_000L, ReminderScheduler.computeTriggerTime(due, hasTime = true, offsetMinutes = 60))
    }

    @Test
    fun allDayTaskTriggersAtOffsetFromMidnight() {
        val due = 1_000_000_000_000L
        assertEquals(
            due + 540 * 60_000L,
            ReminderScheduler.computeTriggerTime(due, hasTime = false, offsetMinutes = 540)
        )
        assertEquals(
            due,
            ReminderScheduler.computeTriggerTime(due, hasTime = false, offsetMinutes = 0)
        )
    }
}
