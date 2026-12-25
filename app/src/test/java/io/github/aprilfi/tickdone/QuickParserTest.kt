package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.util.QuickParser
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickParserTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val now: Long =
        LocalDateTime.of(2026, 12, 25, 16, 0).atZone(zone).toInstant().toEpochMilli()

    private fun at(day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun parsesDateAndTimeAndTagsAndPriority() {
        val parsed = QuickParser.parse("明天下午3点 开会 #工作 高优先级", now, zone)
        assertEquals("开会", parsed.title)
        assertEquals(at(26, 15, 0), parsed.dueAt)
        assertEquals(true, parsed.hasTime)
        assertEquals(Task.PRIORITY_HIGH, parsed.priority)
        assertEquals(listOf("工作"), parsed.tags)
    }

    @Test
    fun bareTimeDefaultsToLaterToday() {
        val parsed = QuickParser.parse("9点 健身", now, zone)
        assertEquals("健身", parsed.title)
        assertEquals(at(25, 21, 0), parsed.dueAt)
        assertEquals(true, parsed.hasTime)
    }

    @Test
    fun halfHourAndNightTime() {
        val parsed = QuickParser.parse("晚上8点半 散步", now, zone)
        assertEquals("散步", parsed.title)
        assertEquals(at(25, 20, 30), parsed.dueAt)
    }

    @Test
    fun weekDayAndRelativeDay() {
        val sunday = QuickParser.parse("周日下午2点 打球", now, zone)
        // 2026-12-25 是周五，周日 = 27 日
        assertEquals(at(27, 14, 0), sunday.dueAt)
        assertEquals("打球", sunday.title)

        val afterThree = QuickParser.parse("3天后 交报告", now, zone)
        assertEquals(
            LocalDateTime.of(2026, 12, 28, 0, 0).atZone(zone).toInstant().toEpochMilli(),
            afterThree.dueAt
        )
        assertEquals("交报告", afterThree.title)
    }

    @Test
    fun monthDayWithoutYear() {
        val parsed = QuickParser.parse("12月26日 买菜", now, zone)
        assertEquals("买菜", parsed.title)
        assertEquals(LocalDateTime.of(2026, 12, 26, 0, 0).atZone(zone).toInstant().toEpochMilli(), parsed.dueAt)
        assertEquals(false, parsed.hasTime)
    }

    @Test
    fun plainTextStaysUntouched() {
        val parsed = QuickParser.parse("买牛奶", now, zone)
        assertEquals("买牛奶", parsed.title)
        assertNull(parsed.dueAt)
        assertEquals(Task.PRIORITY_NONE, parsed.priority)
    }
}
