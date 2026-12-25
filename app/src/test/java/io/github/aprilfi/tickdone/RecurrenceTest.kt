package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.util.Recurrence
import io.github.aprilfi.tickdone.util.RecurrenceCodec
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurrenceTest {

    private val from = LocalDateTime.of(2026, 12, 25, 9, 0) // 周五

    @Test
    fun weeklyAdvancesToNextSelectedWeekday() {
        val r = Recurrence("weekly", weekdays = setOf(1, 3, 5))
        assertEquals(LocalDateTime.of(2026, 12, 28, 9, 0), RecurrenceCodec.nextOccurrence(from, r)) // 下周一
    }

    @Test
    fun workdaysSkipsWeekend() {
        assertEquals(LocalDateTime.of(2026, 12, 28, 9, 0), RecurrenceCodec.nextOccurrence(from, Recurrence("workdays")))
    }

    @Test
    fun everyNDays() {
        assertEquals(
            LocalDateTime.of(2026, 12, 28, 9, 0),
            RecurrenceCodec.nextOccurrence(from, Recurrence("every", intervalDays = 3))
        )
    }

    @Test
    fun monthlySkipsMissingDays() {
        val r = Recurrence("monthly", monthDays = setOf(31))
        assertEquals(LocalDateTime.of(2026, 12, 31, 9, 0), RecurrenceCodec.nextOccurrence(from, r))
    }

    @Test
    fun codecRoundTrip() {
        val encoded = "weekly:1,3,5"
        val decoded = RecurrenceCodec.decode(encoded)
        assertEquals(encoded, RecurrenceCodec.encode(decoded!!))
    }
}
