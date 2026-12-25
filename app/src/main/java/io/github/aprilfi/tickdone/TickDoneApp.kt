package io.github.aprilfi.tickdone

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import io.github.aprilfi.tickdone.data.AppDatabase
import io.github.aprilfi.tickdone.data.TaskRepository
import io.github.aprilfi.tickdone.reminder.ReminderReceiver
import io.github.aprilfi.tickdone.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TickDoneApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val scheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
    val rewards: io.github.aprilfi.tickdone.data.RewardManager by lazy { io.github.aprilfi.tickdone.data.RewardManager(database, this) }
    val repository: TaskRepository by lazy { TaskRepository(database, scheduler, rewards) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        appScope.launch { repository.ensureInbox() }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            ReminderReceiver.CHANNEL_ID,
            "任务提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "任务到期提醒"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
