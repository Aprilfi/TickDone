package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.util.Lunar
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class LunarTest {

    @Test
    fun springFestivalAnchors() {
        assertEquals("正月", Lunar.dayLabel(LocalDate.of(2024, 2, 10)))
        assertEquals("正月", Lunar.dayLabel(LocalDate.of(2025, 1, 29)))
        assertEquals("正月", Lunar.dayLabel(LocalDate.of(2026, 2, 17)))
        assertEquals("正月", Lunar.dayLabel(LocalDate.of(2027, 2, 6)))
        assertEquals("正月", Lunar.dayLabel(LocalDate.of(2028, 1, 26)))
    }

    @Test
    fun newYearEve() {
        assertEquals("三十", Lunar.dayLabel(LocalDate.of(2024, 2, 9)))
    }
}
