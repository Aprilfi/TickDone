package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.data.model.Countdown
import io.github.aprilfi.tickdone.util.CountdownUtil
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CountdownUtilTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    @Test
    fun upcomingBirthdayStaysThisYear() {
        val c = Countdown(name = "生日", type = Countdown.TYPE_BIRTHDAY, month = 12, day = 31, year = null)
        assertEquals(LocalDate.of(2026, 12, 31), CountdownUtil.nextOccurrence(c, today))
        assertEquals(6L, CountdownUtil.daysUntil(c, today))
    }

    @Test
    fun passedBirthdayRollsToNextYear() {
        val c = Countdown(name = "生日", type = Countdown.TYPE_BIRTHDAY, month = 11, day = 5, year = null)
        assertEquals(LocalDate.of(2027, 11, 5), CountdownUtil.nextOccurrence(c, today))
    }

    @Test
    fun oneShotCountdownKeepsItsDate() {
        val c = Countdown(
            name = "考试",
            type = Countdown.TYPE_COUNTDOWN,
            year = 2027,
            month = 6,
            day = 7,
            repeatYearly = false
        )
        assertEquals(LocalDate.of(2027, 6, 7), CountdownUtil.nextOccurrence(c, today))
    }
}
