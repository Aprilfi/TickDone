package io.github.aprilfi.tickdone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.widget.RemoteViews
import io.github.aprilfi.tickdone.MainActivity
import io.github.aprilfi.tickdone.R
import java.time.LocalDate
import java.time.YearMonth

class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, build(context)) }
    }

    companion object {
        fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)
            val now = LocalDate.now()
            val month = YearMonth.from(now)
            views.setTextViewText(R.id.cal_title, "${month.year}年${month.monthValue}月")
            val offset = month.atDay(1).dayOfWeek.value - 1
            for (i in 0 until 42) {
                val id = context.resources.getIdentifier("w${i + 1}", "id", context.packageName)
                val day = i - offset + 1
                if (day in 1..month.lengthOfMonth()) {
                    views.setTextViewText(id, "$day")
                    if (day == now.dayOfMonth) {
                        views.setTextColor(id, Color.WHITE)
                        views.setInt(id, "setBackgroundResource", R.drawable.widget_cell_today)
                    } else {
                        views.setTextColor(id, Color.BLACK)
                        views.setInt(id, "setBackgroundResource", 0)
                    }
                    views.setOnClickPendingIntent(
                        id,
                        PendingIntent.getActivity(
                            context,
                            1000 + i,
                            Intent(context, MainActivity::class.java)
                                .setData(Uri.parse("tickdone://widget/cal/$day")),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                } else {
                    views.setTextViewText(id, "")
                    views.setInt(id, "setBackgroundResource", 0)
                    views.setOnClickPendingIntent(id, null)
                }
            }
            return views
        }
    }
}
