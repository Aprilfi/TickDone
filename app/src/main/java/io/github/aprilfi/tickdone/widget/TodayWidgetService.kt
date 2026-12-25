package io.github.aprilfi.tickdone.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import io.github.aprilfi.tickdone.MainActivity
import io.github.aprilfi.tickdone.R
import io.github.aprilfi.tickdone.data.AppDatabase
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.util.formatDue
import kotlinx.coroutines.runBlocking
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class TodayWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        TodayFactory(applicationContext)

    class TodayFactory(private val context: Context) : RemoteViewsFactory {

        private var items: List<TaskWithDetails> = emptyList()

        override fun onCreate() {
            load()
        }

        override fun onDataSetChanged() {
            load()
        }

        private fun load() {
            val db = AppDatabase.build(context)
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now()
            items = runBlocking { db.taskDao().getOpenTasksWithDue() }
                .filter {
                    it.task.dueAt != null &&
                        !Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate().isAfter(today)
                }
                .sortedBy { it.task.dueAt }
            db.close()
        }

        override fun getViewAt(position: Int): RemoteViews {
            val details = items[position]
            val views = RemoteViews(context.packageName, R.layout.widget_today_item)
            views.setTextViewText(R.id.item_title, details.task.title)
            views.setTextViewText(R.id.item_due, details.task.dueAt?.let { formatDue(details.task) } ?: "")
            views.setImageViewResource(
                R.id.item_toggle,
                if (details.task.completed) R.drawable.ic_widget_done else R.drawable.ic_widget_open
            )
            views.setOnClickFillInIntent(
                R.id.item_toggle,
                Intent().putExtra(WidgetToggleReceiver.EXTRA_TASK_ID, details.task.id)
            )
            val openIntent = Intent(context, MainActivity::class.java)
                .setData(Uri.parse("tickdone://task/${details.task.id}"))
            val openPi = PendingIntent.getActivity(
                context,
                details.task.id.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.item_title, openPi)
            views.setOnClickPendingIntent(R.id.item_due, openPi)
            return views
        }

        override fun getCount(): Int = items.size
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = items[position].task.id
        override fun hasStableIds(): Boolean = true
        override fun getLoadingView(): RemoteViews? = null
        override fun onDestroy() = Unit
    }
}
