package io.github.aprilfi.tickdone.data.sync

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.util.TimeZone

object SystemCalendarSync {
    const val ACCOUNT_NAME = "TickDone"
    const val ACCOUNT_TYPE = "local.tickdone"
    const val KEY_PREFIX = "tickdone:"

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    fun keyForTask(taskId: Long) = "${KEY_PREFIX}task:$taskId"

    fun keyForCountdown(id: Long) = "${KEY_PREFIX}cd:$id"

    fun hasEvent(context: Context, key: String): Boolean {
        if (!hasPermission(context)) return false
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            arrayOf(CalendarContract.Events._ID),
            "${CalendarContract.Events.DESCRIPTION} = ?",
            arrayOf(key),
            null
        )?.use { return it.moveToFirst() }
        return false
    }

    private fun ensureCalendar(context: Context): Long {
        val resolver = context.contentResolver
        resolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID),
            "${CalendarContract.Calendars.ACCOUNT_NAME} = ? AND ${CalendarContract.Calendars.ACCOUNT_TYPE} = ?",
            arrayOf(ACCOUNT_NAME, ACCOUNT_TYPE),
            null
        )?.use { c ->
            if (c.moveToFirst()) return c.getLong(0)
        }
        // 部分厂商（如小米）在日历提供者冷启动时首次插入会静默返回 null，重试两次
        repeat(2) {
            val uri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT_NAME)
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, ACCOUNT_TYPE)
                .build()
            val values = ContentValues().apply {
                put(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT_NAME)
                put(CalendarContract.Calendars.ACCOUNT_TYPE, ACCOUNT_TYPE)
                put(CalendarContract.Calendars.NAME, "TickDone")
                put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "TickDone")
                put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFFC8102E.toInt())
                put(
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                    CalendarContract.Calendars.CAL_ACCESS_OWNER
                )
                put(CalendarContract.Calendars.OWNER_ACCOUNT, "local")
                put(CalendarContract.Calendars.VISIBLE, 1)
                put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            }
            resolver.insert(uri, values)?.lastPathSegment?.toLongOrNull()?.let { return it }
        }
        // 兜底：复用系统里已有的可见本地日历，保证事件仍能写入
        resolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID),
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            "${CalendarContract.Calendars._ID} ASC"
        )?.use { c ->
            if (c.moveToFirst()) return c.getLong(0)
        }
        return -1L
    }

    fun upsert(
        context: Context,
        key: String,
        title: String,
        startMillis: Long,
        durationMinutes: Int = 30
    ) {
        if (!hasPermission(context)) return
        if (startMillis <= System.currentTimeMillis()) return
        remove(context, key)
        val resolver = context.contentResolver
        val calendarId = ensureCalendar(context)
        if (calendarId <= 0L) return
        val eventValues = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, key)
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.DTEND, startMillis + durationMinutes * 60_000L)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            put(CalendarContract.Events.ALL_DAY, 0)
        }
        val eventUri = resolver.insert(CalendarContract.Events.CONTENT_URI, eventValues) ?: return
        val eventId = ContentUris.parseId(eventUri)
        val reminderValues = ContentValues().apply {
            put(CalendarContract.Reminders.EVENT_ID, eventId)
            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            put(CalendarContract.Reminders.MINUTES, 0)
        }
        resolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
    }

    fun remove(context: Context, key: String) {
        if (!hasPermission(context)) return
        context.contentResolver.delete(
            CalendarContract.Events.CONTENT_URI,
            "${CalendarContract.Events.DESCRIPTION} = ?",
            arrayOf(key)
        )
    }
}
