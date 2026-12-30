package io.github.aprilfi.tickdone

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import io.github.aprilfi.tickdone.data.AppDatabase
import io.github.aprilfi.tickdone.data.TaskRepository
import io.github.aprilfi.tickdone.reminder.ReminderReceiver
import io.github.aprilfi.tickdone.reminder.ReminderScheduler
import io.github.aprilfi.tickdone.data.sync.AppSettings
import io.github.aprilfi.tickdone.data.sync.SyncManager
import io.github.aprilfi.tickdone.sync.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class TickDoneApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val scheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
    val rewards: io.github.aprilfi.tickdone.data.RewardManager by lazy { io.github.aprilfi.tickdone.data.RewardManager(database, this) }
    val repository: TaskRepository by lazy { TaskRepository(database, scheduler, rewards, this) }
    val settings: AppSettings by lazy { AppSettings(this) }
    val syncManager: SyncManager by lazy { SyncManager(this, database, settings, scheduler) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        appScope.launch { repository.ensureInbox() }
        appScope.launch { repository.refreshCountdownReminders() }
        appScope.launch { repository.refreshAllCalendarReminders() }
        schedulePeriodicSync(settings.syncIntervalMinutes)
        if (settings.isWebdavConfigured(this)) {
            appScope.launch { runCatching { syncManager.syncNow() } }
        }
    }

    fun schedulePeriodicSync(intervalMinutes: Int) {
        val workManager = WorkManager.getInstance(this)
        workManager.cancelUniqueWork(SYNC_WORK)
        if (intervalMinutes >= 15) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(
                intervalMinutes.toLong(), TimeUnit.MINUTES
            ).build()
            workManager.enqueueUniquePeriodicWork(
                SYNC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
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

    companion object {
        private const val SYNC_WORK = "tickdone_sync"
    }
}
