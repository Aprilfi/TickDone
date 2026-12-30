package io.github.aprilfi.tickdone.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.aprilfi.tickdone.MainActivity
import io.github.aprilfi.tickdone.R
import io.github.aprilfi.tickdone.TickDoneApp
import kotlinx.coroutines.runBlocking
import io.github.aprilfi.tickdone.util.CountdownUtil

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SHOW_COUNTDOWN) {
            showCountdown(context, intent)
            return
        }
        if (intent.action != ACTION_SHOW_REMINDER) return
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "任务提醒"
        val app = context.applicationContext as TickDoneApp
        val task = runBlocking { app.database.taskDao().getById(taskId)?.task }
        if (task == null || task.completed) return

        val contentIntent = PendingIntent.getActivity(
            context,
            taskId.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("TickDone")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
        if (task.continuousReminder) {
            if (canUseFullScreenIntent(context)) {
                builder.setFullScreenIntent(
                    PendingIntent.getActivity(
                        context,
                        (taskId.toInt() * 31),
                        Intent(context, AlarmReminderActivity::class.java)
                            .putExtra(AlarmReminderActivity.EXTRA_TASK_ID, taskId)
                            .putExtra(AlarmReminderActivity.EXTRA_TITLE, title)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    ),
                    true
                )
            } else {
                app.scheduler.scheduleAt(taskId, title, System.currentTimeMillis() + 5 * 60_000L)
            }
        }
        val notification = builder.build()
        try {
            NotificationManagerCompat.from(context).notify(taskId.toInt(), notification)
        } catch (e: SecurityException) {
            Log.w("ReminderReceiver", "通知权限未授予", e)
        }
    }

    private fun showCountdown(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_TASK_ID, 0L)
        val name = intent.getStringExtra(EXTRA_TITLE) ?: "纪念日提醒"
        val app = context.applicationContext as TickDoneApp
        val countdown = runBlocking { app.database.countdownDao().getById(id) }
        val contentIntent = PendingIntent.getActivity(
            context,
            (id.toInt() + 4000),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val days = countdown?.let { CountdownUtil.daysUntil(it) }
        val text = when {
            days == null -> "「$name」"
            days <= 0 -> "「$name」就是今天 🎉"
            else -> "「$name」还有 $days 天"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("TickDone · 纪念日")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((id.toInt() + 4000), notification)
        } catch (_: SecurityException) {
        }
        if (countdown != null && countdown.repeatYearly) {
            runBlocking {
                val app = context.applicationContext as TickDoneApp
                app.repository.refreshCountdownReminders()
                app.repository.refreshAllCalendarReminders()
            }
        }
    }

    private fun canUseFullScreenIntent(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return if (Build.VERSION.SDK_INT >= 34) manager.canUseFullScreenIntent() else true
    }

    companion object {
        const val ACTION_SHOW_REMINDER = "io.github.aprilfi.tickdone.action.SHOW_REMINDER"
        const val ACTION_SHOW_COUNTDOWN = "io.github.aprilfi.tickdone.action.SHOW_COUNTDOWN"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TITLE = "title"
        const val CHANNEL_ID = "task_reminders"
    }
}
