package io.github.aprilfi.tickdone.util

import io.github.aprilfi.tickdone.data.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class ParsedInput(
    val title: String,
    val dueAt: Long? = null,
    val hasTime: Boolean = false,
    val priority: Int = Task.PRIORITY_NONE,
    val tags: List<String> = emptyList()
)

object QuickParser {

    private val tagRegex = Regex("#([\\p{L}\\p{N}_]+)")
    private val priorityRules = listOf(
        Regex("!!|！！") to Task.PRIORITY_HIGH,
        Regex("高优先级|高优先|高优") to Task.PRIORITY_HIGH,
        Regex("中优先级|中优先|中优") to Task.PRIORITY_MEDIUM,
        Regex("低优先级|低优先|低优") to Task.PRIORITY_LOW
    )
    private val timePatterns = listOf(
        Regex("(凌晨|清晨|早上|早晨|上午|中午|下午|傍晚|晚上|夜里)?(\\d{1,2})[:：](\\d{2})"),
        Regex("(凌晨|清晨|早上|早晨|上午|中午|下午|傍晚|晚上|夜里)?(\\d{1,2})点(半|(\\d{1,2})分)?"),
        Regex("(凌晨|清晨|早上|早晨|上午|中午|下午|傍晚|晚上|夜里)?(\\d{1,2})时(半|(\\d{1,2})分)?")
    )
    private val relativeDates = listOf(
        Regex("大后天") to 3L,
        Regex("后天") to 2L,
        Regex("明天|明早|明日") to 1L,
        Regex("今天|今晚|今日") to 0L,
        Regex("昨天|昨日") to -1L
    )

    fun parse(
        input: String,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): ParsedInput {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val today = now.toLocalDate()
        var text = input.trim()

        val tags = tagRegex.findAll(text).map { it.groupValues[1] }.toList()
        text = tagRegex.replace(text, "")

        var priority = Task.PRIORITY_NONE
        for ((rule, value) in priorityRules) {
            if (rule.containsMatchIn(text)) {
                priority = value
                text = rule.replace(text, "")
                break
            }
        }

        var hour: Int? = null
        var minute = 0
        var hasTime = false
        timeLoop@ for (pattern in timePatterns) {
            val match = pattern.find(text) ?: continue
            val period = match.groupValues[1]
            val rawHour = match.groupValues[2].toIntOrNull() ?: continue
            if (rawHour !in 0..23) continue
            val rawMinute = match.groupValues[3]
            minute = when {
                rawMinute == "半" -> 30
                rawMinute.endsWith("分") -> rawMinute.removeSuffix("分").toIntOrNull() ?: 0
                rawMinute.isNotEmpty() -> rawMinute.toIntOrNull() ?: 0
                else -> 0
            }
            var resolved = rawHour
            when {
                period == "凌晨" || period == "清晨" ->
                    resolved = if (rawHour == 12) 0 else rawHour
                period == "中午" ->
                    resolved = if (rawHour < 11) 12 + rawHour else rawHour
                period == "下午" || period == "傍晚" || period == "晚上" || period == "夜里" ->
                    resolved = if (rawHour < 12) 12 + rawHour else rawHour
                period.isEmpty() && rawHour < 12 -> {
                    val nowHm = now.hour * 100 + now.minute
                    if (rawHour * 100 + minute <= nowHm) resolved = rawHour + 12
                }
            }
            if (resolved in 0..23) {
                hour = resolved
                hasTime = true
                text = text.replaceFirst(match.value, "")
                break@timeLoop
            }
        }

        var date: LocalDate? = null
        dateLoop@ for ((rule, delta) in relativeDates) {
            if (rule.containsMatchIn(text)) {
                date = today.plusDays(delta)
                text = rule.replace(text, "")
                break@dateLoop
            }
        }
        if (date == null) {
            val match = Regex("(\\d{1,3})天后").find(text)
            if (match != null) {
                date = today.plusDays(match.groupValues[1].toLong())
                text = text.replaceFirst(match.value, "")
            }
        }
        if (date == null) {
            val match = Regex("(下周|下个)?(周|星期|礼拜)([一二三四五六日天])").find(text)
            if (match != null) {
                val nextWeek = match.groupValues[1].isNotEmpty()
                val rawDay = match.groupValues[3]
                val target = when (rawDay) {
                    "日", "天" -> 7
                    else -> "一二三四五六".indexOf(rawDay) + 1
                }
                if (target > 0) {
                    val delta = ((target - today.dayOfWeek.value + 7) % 7)
                    date = today.plusDays((delta + if (nextWeek) 7 else 0).toLong())
                    text = text.replaceFirst(match.value, "")
                }
            }
        }
        if (date == null) {
            val match = Regex("(\\d{1,2})月(\\d{1,2})[日号]").find(text)
            if (match != null) {
                val month = match.groupValues[1].toInt()
                val day = match.groupValues[2].toInt()
                if (month in 1..12 && day in 1..31) {
                    var candidate = LocalDate.of(today.year, month, day)
                    if (candidate.isBefore(today)) candidate = candidate.plusYears(1)
                    date = candidate
                    text = text.replaceFirst(match.value, "")
                }
            }
        }
        if (date == null) {
            val match = Regex("(\\d{1,2})[日号]").find(text)
            if (match != null) {
                val day = match.groupValues[1].toInt()
                if (day in 1..31) {
                    var candidate = today.withDayOfMonth(day)
                    if (candidate.isBefore(today)) candidate = candidate.plusMonths(1)
                    date = candidate
                    text = text.replaceFirst(match.value, "")
                }
            }
        }

        var dueAt: Long? = null
        when {
            date != null && hour != null ->
                dueAt = LocalDateTime.of(date, LocalTime.of(hour, minute))
                    .atZone(zone).toInstant().toEpochMilli()
            date != null ->
                dueAt = date.atStartOfDay(zone).toInstant().toEpochMilli()
            hour != null ->
                dueAt = LocalDateTime.of(today, LocalTime.of(hour, minute))
                    .atZone(zone).toInstant().toEpochMilli()
        }

        text = text.replace(Regex("提醒我|记得"), "")
            .replace(Regex("[，,。\\s]+$"), "")
            .trim()

        return ParsedInput(
            title = text,
            dueAt = dueAt,
            hasTime = hasTime && dueAt != null,
            priority = priority,
            tags = tags
        )
    }
}
