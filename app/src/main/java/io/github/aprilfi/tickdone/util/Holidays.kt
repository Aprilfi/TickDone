package io.github.aprilfi.tickdone.util

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class Holiday(
    val date: LocalDate,
    val name: String,
    val isLegal: Boolean = false,
    val priority: Int = 2
)

object HolidayData {

    private const val PRIORITY_LEGAL = 0
    private const val PRIORITY_LUNAR = 1
    private const val PRIORITY_SOLAR = 2

    private val legalRanges = listOf(
        2026 to listOf(
            "元旦" to (LocalDate.of(2026, 1, 1)..LocalDate.of(2026, 1, 3)),
            "春节" to (LocalDate.of(2026, 2, 15)..LocalDate.of(2026, 2, 23)),
            "清明节" to (LocalDate.of(2026, 4, 4)..LocalDate.of(2026, 4, 6)),
            "劳动节" to (LocalDate.of(2026, 5, 1)..LocalDate.of(2026, 5, 5)),
            "端午节" to (LocalDate.of(2026, 6, 19)..LocalDate.of(2026, 6, 21)),
            "中秋节" to (LocalDate.of(2026, 9, 25)..LocalDate.of(2026, 9, 27)),
            "国庆节" to (LocalDate.of(2026, 10, 1)..LocalDate.of(2026, 10, 7))
        ),
        2027 to listOf(
            "元旦" to (LocalDate.of(2027, 1, 1)..LocalDate.of(2027, 1, 3)),
            "春节" to (LocalDate.of(2027, 2, 5)..LocalDate.of(2027, 2, 13)),
            "清明节" to (LocalDate.of(2027, 4, 3)..LocalDate.of(2027, 4, 5)),
            "劳动节" to (LocalDate.of(2027, 5, 1)..LocalDate.of(2027, 5, 5)),
            "端午节" to (LocalDate.of(2027, 6, 9)..LocalDate.of(2027, 6, 9)),
            "中秋节" to (LocalDate.of(2027, 9, 15)..LocalDate.of(2027, 9, 15)),
            "国庆节" to (LocalDate.of(2027, 10, 1)..LocalDate.of(2027, 10, 7))
        )
    )

    private val byDate: Map<LocalDate, MutableList<Holiday>> = buildMap {
        // 法定节假日（含调休放假区间）
        legalRanges.forEach { (_, ranges) ->
            ranges.forEach { (name, range) ->
                var cursor = range.start
                while (!cursor.isAfter(range.endInclusive)) {
                    putOrAdd(Holiday(cursor, name, isLegal = true, priority = PRIORITY_LEGAL))
                    cursor = cursor.plusDays(1)
                }
            }
        }
        // 农历传统节日（2026-2028）
        (2026..2028).forEach { year ->
            lunarFestivals(year).forEach { (solar, name) ->
                putOrAdd(Holiday(solar, name, priority = PRIORITY_LUNAR))
            }
        }
        // 公历常见节日
        (2026..2028).forEach { year ->
            solarFestivals(year).forEach { (date, name) ->
                putOrAdd(Holiday(date, name, priority = PRIORITY_SOLAR))
            }
        }
    }

    fun holidaysOfDay(date: LocalDate): List<Holiday> =
        (byDate[date] ?: emptyList()).sortedBy { it.priority }

    fun primaryName(date: LocalDate): String? = holidaysOfDay(date).firstOrNull()?.name

    fun isLegalDay(date: LocalDate): Boolean = holidaysOfDay(date).any { it.isLegal }

    private fun MutableMap<LocalDate, MutableList<Holiday>>.putOrAdd(holiday: Holiday) {
        getOrPut(holiday.date) { mutableListOf() }.add(holiday)
    }

    private fun lunarFestivals(year: Int): List<Pair<LocalDate, String>> {
        fun solarOf(lunarMonth: Int, lunarDay: Int): LocalDate {
            val solar = Lunar.fromYmd(year, lunarMonth, lunarDay).solar
            return LocalDate.of(solar.year, solar.month, solar.day)
        }
        val list = mutableListOf(
            solarOf(1, 1) to "春节",
            solarOf(1, 15) to "元宵节",
            solarOf(5, 5) to "端午节",
            solarOf(7, 7) to "七夕",
            solarOf(8, 15) to "中秋节",
            solarOf(9, 9) to "重阳节",
            solarOf(12, 8) to "腊八"
        )
        val lastDay = LunarMonth.fromYm(year, 12).dayCount
        list += solarOf(12, lastDay) to "除夕"
        return list
    }

    private fun solarFestivals(year: Int): List<Pair<LocalDate, String>> {
        val mothersDay = LocalDate.of(year, 5, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY))
        val fathersDay = LocalDate.of(year, 6, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SUNDAY))
        return listOf(
            LocalDate.of(year, 1, 1) to "元旦",
            LocalDate.of(year, 2, 14) to "情人节",
            LocalDate.of(year, 3, 8) to "妇女节",
            LocalDate.of(year, 3, 12) to "植树节",
            LocalDate.of(year, 4, 1) to "愚人节",
            LocalDate.of(year, 5, 4) to "青年节",
            LocalDate.of(year, 6, 1) to "儿童节",
            LocalDate.of(year, 7, 1) to "建党节",
            LocalDate.of(year, 8, 1) to "建军节",
            LocalDate.of(year, 9, 10) to "教师节",
            LocalDate.of(year, 12, 24) to "平安夜",
            LocalDate.of(year, 12, 25) to "圣诞节",
            mothersDay to "母亲节",
            fathersDay to "父亲节"
        )
    }
}
