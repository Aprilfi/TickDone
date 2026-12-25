package io.github.aprilfi.tickdone.util

import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar
import io.github.aprilfi.tickdone.data.model.Countdown
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object CountdownUtil {

    fun nextOccurrence(c: Countdown, today: LocalDate = LocalDate.now()): LocalDate? {
        if (c.isLunar) {
            var year = c.year ?: (if (lunarToSolar(today.year, c.month, c.day, c.isLeapMonth).isBefore(today)) today.year + 1 else today.year)
            var date = lunarToSolar(year, c.month, c.day, c.isLeapMonth)
            if (date.isBefore(today)) {
                if (c.repeatYearly || c.year == null) {
                    date = lunarToSolar(year + 1, c.month, c.day, c.isLeapMonth)
                }
            }
            return date
        }
        var year = c.year ?: today.year
        var date = solarDate(year, c.month, c.day)
        if (date.isBefore(today)) {
            if (c.repeatYearly || c.year == null) {
                date = solarDate(year + 1, c.month, c.day)
            }
        }
        return date
    }

    fun daysUntil(c: Countdown, today: LocalDate = LocalDate.now()): Long? {
        val next = nextOccurrence(c, today) ?: return null
        return ChronoUnit.DAYS.between(today, next)
    }

    fun lunarLabel(c: Countdown): String {
        val leap = if (c.isLeapMonth) "闰" else ""
        return if (c.isLunar) "农历$leap${c.month}月${c.day}日" else "${c.month}月${c.day}日"
    }

    fun typeLabel(type: Int): String = when (type) {
        Countdown.TYPE_FESTIVAL -> "节日"
        Countdown.TYPE_BIRTHDAY -> "生日"
        Countdown.TYPE_COUNTDOWN -> "倒数日"
        else -> "纪念日"
    }

    private fun solarDate(year: Int, month: Int, day: Int): LocalDate {
        val m = month.coerceIn(1, 12)
        val maxDay = LocalDate.of(year, m, 1).lengthOfMonth()
        return LocalDate.of(year, m, day.coerceIn(1, maxDay))
    }

    private fun lunarToSolar(year: Int, month: Int, day: Int, isLeap: Boolean): LocalDate {
        val lunar = Lunar.fromYmd(year, if (isLeap) -month else month, day)
        val solar: Solar = lunar.solar
        return LocalDate.of(solar.year, solar.month, solar.day)
    }
}
