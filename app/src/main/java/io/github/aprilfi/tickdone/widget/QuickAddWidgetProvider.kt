package io.github.aprilfi.tickdone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.aprilfi.tickdone.MainActivity
import io.github.aprilfi.tickdone.R

class QuickAddWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_add)
            views.setOnClickPendingIntent(
                R.id.widget_add_btn,
                PendingIntent.getActivity(
                    context,
                    888,
                    Intent(context, MainActivity::class.java)
                        .putExtra(MainActivity.EXTRA_QUICK_ADD, true),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            manager.updateAppWidget(id, views)
        }
    }
}
