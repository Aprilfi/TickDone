package io.github.aprilfi.tickdone.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.aprilfi.tickdone.R
import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.RewardState
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.util.StreakInfo
import io.github.aprilfi.tickdone.util.streakFrom
import io.github.aprilfi.tickdone.util.completionDelta
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

class RewardManager(private val db: AppDatabase, private val context: Context) {

    private val dao = db.rewardDao()

    val state: Flow<RewardState?> = dao.observeState()

    suspend fun onTaskCompleted(task: Task) {
        val today = LocalDate.now()
        val state = getOrCreateState()
        val event = dao.getEvent(today.toString())
        val (newCount, addPoints) = completionDelta(event, task.quadrant, state.dailyGoal)
        val newEvent = CompletionEvent(
            id = event?.id ?: 0L,
            date = today.toString(),
            count = newCount,
            points = (event?.points ?: 0) + addPoints,
            isMakeup = event?.isMakeup ?: false
        )
        dao.upsertEvent(newEvent)

        val events = dao.getAllEvents()
        val streaks = streakFrom(events, today)
        var updated = state.copy(
            totalPoints = state.totalPoints + addPoints,
            lastCompletedDate = today.toString()
        )
        if (streaks.current != updated.currentStreak) {
            updated = updated.copy(currentStreak = streaks.current)
            if (streaks.current > updated.longestStreak) {
                updated = updated.copy(longestStreak = streaks.current)
            }
            if (updated.notifyMilestones && streaks.current > 1 && streaks.current % 7 == 0) {
                notify("连续打卡 ${streaks.current} 天 🔥", "习惯正在养成，继续保持！")
            }
        }
        if (state.dailyGoal > 0 && newCount == state.dailyGoal && updated.notifyMilestones) {
            notify("今日目标达成 ✅", "已完成 ${newCount} 个任务，获得 +3 分")
        }
        dao.upsertState(updated)
    }

    suspend fun onTaskUncompleted(task: Task) {
        val completedAt = task.completedAt ?: return
        val date = Instant.ofEpochMilli(completedAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        val event = dao.getEvent(date) ?: return
        val state = getOrCreateState()
        val base = if (task.quadrant == Task.QUADRANT_IMPORTANT_URGENT) 2 else 1
        val newCount = event.count - 1
        val loseGoalBonus = state.dailyGoal > 0 && event.count >= state.dailyGoal && newCount < state.dailyGoal
        val subtract = base + if (loseGoalBonus) 3 else 0
        if (newCount <= 0) {
            dao.deleteEvent(date)
        } else {
            dao.upsertEvent(event.copy(count = newCount, points = max(0, event.points - subtract)))
        }
        val streaks = streakFrom(dao.getAllEvents(), LocalDate.now())
        dao.upsertState(
            state.copy(
                totalPoints = max(0, state.totalPoints - subtract),
                currentStreak = streaks.current,
                longestStreak = streaks.longest,
                lastCompletedDate = if (newCount <= 0) null else date
            )
        )
    }

    suspend fun makeUpYesterday(): Boolean {
        val yesterday = LocalDate.now().minusDays(1)
        if (dao.getEvent(yesterday.toString()) != null) return false
        val state = getOrCreateState()
        if (state.totalPoints < MAKEUP_COST) return false
        dao.upsertEvent(CompletionEvent(date = yesterday.toString(), count = 1, points = 0, isMakeup = true))
        val streaks = streakFrom(dao.getAllEvents(), LocalDate.now())
        dao.upsertState(
            state.copy(
                totalPoints = state.totalPoints - MAKEUP_COST,
                currentStreak = streaks.current,
                longestStreak = streaks.longest,
                lastCompletedDate = yesterday.toString()
            )
        )
        return true
    }

    suspend fun setDailyGoal(goal: Int) {
        val state = getOrCreateState()
        dao.upsertState(state.copy(dailyGoal = goal.coerceIn(1, 99)))
    }

    suspend fun setNotifyMilestones(enabled: Boolean) {
        val state = getOrCreateState()
        dao.upsertState(state.copy(notifyMilestones = enabled))
    }

    suspend fun getEvents(): List<CompletionEvent> = dao.getAllEvents()

    private suspend fun getOrCreateState(): RewardState {
        return dao.getState() ?: RewardState().also { dao.upsertState(it) }
    }

    private fun notify(title: String, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "成就与打卡", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "连续打卡与每日目标提醒"
            }
        )
        try {
            NotificationManagerCompat.from(context).notify(
                NOTIFICATION_ID,
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setAutoCancel(true)
                    .build()
            )
        } catch (_: SecurityException) {
            // 通知权限未授予时静默
        }
    }

    companion object {
        const val CHANNEL_ID = "rewards"
        const val NOTIFICATION_ID = 3001
        const val MAKEUP_COST = 5
    }
}
