package io.github.aprilfi.tickdone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.aprilfi.tickdone.data.AppDatabase
import io.github.aprilfi.tickdone.data.TaskRepository
import io.github.aprilfi.tickdone.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetToggleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE) return
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.build(context)
                val repo = TaskRepository(db, ReminderScheduler(context), io.github.aprilfi.tickdone.data.RewardManager(db, context))
                val details = db.taskDao().getById(taskId)
                if (details != null) {
                    repo.setCompleted(taskId, !details.task.completed)
                }
                val manager = AppWidgetManager.getInstance(context)
                manager.getAppWidgetIds(
                    android.content.ComponentName(context, TodayWidgetProvider::class.java)
                ).forEach { id -> manager.notifyAppWidgetViewDataChanged(id, io.github.aprilfi.tickdone.R.id.widget_list) }
                db.close()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "io.github.aprilfi.tickdone.widget.TOGGLE"
        const val EXTRA_TASK_ID = "task_id"

        fun toggleTemplate(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, WidgetToggleReceiver::class.java).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
