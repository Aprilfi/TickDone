package io.github.aprilfi.tickdone.data.sync

import io.github.aprilfi.tickdone.data.AppDatabase
import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.RewardState
import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskReminder
import io.github.aprilfi.tickdone.data.model.TaskTagCrossRef
import io.github.aprilfi.tickdone.reminder.ReminderScheduler
import io.github.aprilfi.tickdone.util.CountdownUtil
import androidx.room.withTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class SyncStatus(
    val running: Boolean = false,
    val lastResult: String? = null,
    val lastSyncAt: Long? = null
)

class SyncManager(
    private val context: android.content.Context,
    private val db: AppDatabase,
    private val settings: AppSettings,
    private val scheduler: ReminderScheduler,
    private val client: WebDavClient = WebDavClient()
) {

    private val _status = MutableStateFlow(SyncStatus(lastSyncAt = settings.lastSyncAt.takeIf { it > 0 }))
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    fun notifyResult(message: String) {
        _status.value = _status.value.copy(running = false, lastResult = message)
    }

    private val fileUrl: String
        get() {
            val base = settings.webdavUrl.trim()
            return if (base.endsWith("/")) base + FILE_NAME else "$base/$FILE_NAME"
        }

    suspend fun syncNow(): Result<Unit> {
        if (!settings.isWebdavConfigured(context)) {
            val message = "请先填写 WebDAV 服务器信息"
            _status.value = _status.value.copy(running = false, lastResult = message)
            return Result.failure(IllegalStateException(message))
        }
        _status.value = _status.value.copy(running = true)
        val user = settings.webdavUser
        val pass = settings.webdavPassword(context) ?: run {
            _status.value = _status.value.copy(running = false, lastResult = "密码读取失败")
            return Result.failure(IllegalStateException("password"))
        }

        return try {
            val remoteText = client.fetch(fileUrl, user, pass).getOrElse {
                _status.value = _status.value.copy(running = false, lastResult = "下载失败：${it.message}")
                return Result.failure(it)
            }
            val now = System.currentTimeMillis()
            val local = snapshot()

            val merged = if (remoteText == null) {
                local.copy(syncedAt = now)
            } else {
                val remote = SyncJson.parse(remoteText)
                when {
                    remote.syncedAt == settings.lastSyncAt && settings.lastSyncAt > 0L ->
                        local.copy(syncedAt = now)
                    remote.syncedAt > settings.lastSyncAt -> merge(local, remote, settings.lastSyncAt, now)
                    else -> local.copy(syncedAt = now)
                }
            }
            applySnapshot(merged)
            client.upload(fileUrl, user, pass, SyncJson.export(merged)).getOrElse {
                _status.value = _status.value.copy(running = false, lastResult = "上传失败：${it.message}")
                return Result.failure(it)
            }
            settings.lastSyncAt = now
            _status.value = SyncStatus(
                running = false,
                lastResult = "同步完成",
                lastSyncAt = now
            )
            Result.success(Unit)
        } catch (e: Exception) {
            _status.value = _status.value.copy(running = false, lastResult = "同步失败：${e.message}")
            Result.failure(e)
        }
    }

    suspend fun testConnection(): Result<Unit> {
        if (!settings.isWebdavConfigured(context)) {
            return Result.failure(IllegalStateException("请先保存服务器信息"))
        }
        val pass = settings.webdavPassword(context) ?: return Result.failure(IllegalStateException("密码读取失败"))
        val base = settings.webdavUrl.trim()
        val folder = if (base.endsWith("/")) base else "$base/"
        return client.test(folder, settings.webdavUser, pass)
    }

    suspend fun exportJson(): String = SyncJson.export(snapshot())

    suspend fun importBackup(text: String): Result<Unit> = try {
        val parsed = SyncJson.parse(text)
        replaceAll(parsed)
        settings.lastSyncAt = parsed.syncedAt
        _status.value = SyncStatus(
            running = false,
            lastResult = "导入完成",
            lastSyncAt = parsed.syncedAt.takeIf { it > 0 }
        )
        Result.success(Unit)
    } catch (e: Exception) {
        _status.value = _status.value.copy(running = false, lastResult = "导入失败：${e.message}")
        Result.failure(e)
    }

    private suspend fun snapshot(): SyncSnapshot {
        val taskDao = db.taskDao()
        val listDao = db.listDao()
        val tagDao = db.tagDao()
        val rewardDao = db.rewardDao()
        return SyncSnapshot(
            syncedAt = System.currentTimeMillis(),
            lists = listDao.getAll(),
            tasks = taskDao.getAll(),
            tags = tagDao.getAll(),
            taskTags = tagDao.getAllLinks(),
            subtasks = taskDao.getAllSubtasks(),
            reminders = taskDao.getAllReminders(),
            reward = rewardDao.getState(),
            events = rewardDao.getAllEvents(),
            countdowns = db.countdownDao().getAll()
        )
    }

    private fun merge(
        local: SyncSnapshot,
        remote: SyncSnapshot,
        lastSyncAt: Long,
        now: Long
    ): SyncSnapshot {
        val taskMerge = mergeTasks(local.tasks, remote.tasks, lastSyncAt)

        val maxExistingId = (local.tasks.map { it.id } + remote.tasks.map { it.id }).maxOrNull() ?: 0L
        val conflictMapping = mutableMapOf<Long, Long>()
        val conflictCopies = mutableListOf<Task>()
        taskMerge.conflictCopies.forEachIndexed { index, (originalId, copy) ->
            val copyId = maxExistingId + index + 1
            conflictMapping[originalId] = copyId
            conflictCopies += copy.copy(id = copyId)
        }

        // 清单与标签：本地优先，远端缺失的补齐
        val localListIds = local.lists.map { it.id }.toSet()
        val remoteLists = remote.lists.filter { it.id !in localListIds }
        val lists = local.lists + remoteLists

        val localTagIds = local.tags.map { it.id }.toSet()
        val remoteTags = remote.tags.filter { it.id !in localTagIds }
        val tags = local.tags + remoteTags

        // 任务合并
        val localTasksById = local.tasks.associateBy { it.id }
        val kept = local.tasks.toMutableList()
        val appliedIds = mutableSetOf<Long>()
        taskMerge.toUpdate.forEach { rt ->
            kept.removeAll { it.id == rt.id }
            kept += rt
            appliedIds += rt.id
        }
        taskMerge.toInsert.forEach { rt ->
            kept += rt
            appliedIds += rt.id
        }
        val tasks = kept + conflictCopies

        // 子任务/提醒：远端应用的任务用远端的；冲突副本用远端的（重映射到新 id）；其余保留本地
        val subtasks = mutableListOf<SubTask>()
        val reminders = mutableListOf<TaskReminder>()
        val localSubs = local.subtasks.filter { it.taskId in localTasksById }
        val localRems = local.reminders.filter { it.taskId in localTasksById }
        val replacedIds = appliedIds + conflictMapping.keys
        subtasks += localSubs.filter { it.taskId !in replacedIds }
        reminders += localRems.filter { it.taskId !in replacedIds }
        remote.subtasks.filter { it.taskId in appliedIds }.forEach { subtasks += it }
        remote.reminders.filter { it.taskId in appliedIds }.forEach { reminders += it }
        remote.subtasks.filter { it.taskId in conflictMapping.keys }.forEach {
            subtasks += it.copy(id = 0L, taskId = conflictMapping[it.taskId]!!)
        }
        remote.reminders.filter { it.taskId in conflictMapping.keys }.forEach {
            reminders += it.copy(id = 0L, taskId = conflictMapping[it.taskId]!!)
        }

        // 标签关联：本地保留 + 远端应用任务的关联 + 冲突副本关联
        val localLinks = local.taskTags.filter { it.taskId in localTasksById }
        val links = mutableListOf<TaskTagCrossRef>()
        links += localLinks.filter { it.taskId !in replacedIds }
        links += remote.taskTags.filter { it.taskId in appliedIds }
        remote.taskTags.filter { it.taskId in conflictMapping.keys }.forEach {
            links += TaskTagCrossRef(taskId = conflictMapping[it.taskId]!!, tagId = it.tagId)
        }

        // 奖励数据：事件按日期取并集（数量/积分取大），状态取各字段最大值
        val eventByDate = mutableMapOf<String, CompletionEvent>()
        local.events.forEach { eventByDate[it.date] = it }
        remote.events.forEach { r ->
            val l = eventByDate[r.date]
            eventByDate[r.date] = if (l == null) r else CompletionEvent(
                date = r.date,
                count = maxOf(l.count, r.count),
                points = maxOf(l.points, r.points),
                isMakeup = l.isMakeup || r.isMakeup
            )
        }
        val reward = if (local.reward == null && remote.reward == null) null else RewardState(
            totalPoints = maxOf(local.reward?.totalPoints ?: 0, remote.reward?.totalPoints ?: 0),
            currentStreak = maxOf(local.reward?.currentStreak ?: 0, remote.reward?.currentStreak ?: 0),
            longestStreak = maxOf(local.reward?.longestStreak ?: 0, remote.reward?.longestStreak ?: 0),
            lastCompletedDate = local.reward?.lastCompletedDate ?: remote.reward?.lastCompletedDate,
            dailyGoal = local.reward?.dailyGoal ?: remote.reward?.dailyGoal ?: 5,
            notifyMilestones = local.reward?.notifyMilestones ?: true
        )

        val localCountdownIds = local.countdowns.map { it.id }.toSet()
        val mergedCountdowns = local.countdowns + remote.countdowns.filter { it.id !in localCountdownIds }

        return SyncSnapshot(
            syncedAt = now,
            lists = lists,
            tasks = tasks,
            tags = tags,
            taskTags = links.distinct(),
            subtasks = subtasks,
            reminders = reminders,
            reward = reward,
            events = eventByDate.values.sortedBy { it.date },
            countdowns = mergedCountdowns
        )
    }

    private suspend fun applySnapshot(snapshot: SyncSnapshot) {
        db.withTransaction {
            val taskDao = db.taskDao()
            val listDao = db.listDao()
            val tagDao = db.tagDao()
            val rewardDao = db.rewardDao()

            listDao.deleteAll()
            snapshot.lists.forEach { listDao.insertReplace(it) }
            tagDao.deleteAll()
            snapshot.tags.forEach { tagDao.insertReplace(it) }
            taskDao.deleteAll()
            snapshot.tasks.forEach { taskDao.insertReplace(it) }
            tagDao.deleteAllLinks()
            snapshot.taskTags.forEach { tagDao.link(it) }
            taskDao.deleteAllSubtasks()
            snapshot.subtasks.forEach { taskDao.insertSubtaskReplace(it) }
            taskDao.deleteAllReminders()
            snapshot.reminders.forEach { taskDao.insertReminderReplace(it) }
            snapshot.reward?.let { rewardDao.upsertState(it) }
            rewardDao.deleteAllEvents()
            snapshot.events.forEach { rewardDao.upsertEvent(it) }
            db.countdownDao().deleteAll()
            snapshot.countdowns.forEach { db.countdownDao().insertReplace(it) }
        }
        val ids = (snapshot.reminders.map { it.taskId } + snapshot.tasks.map { it.id }).distinct()
        ids.forEach { scheduler.cancel(it) }
        val openWithReminders = snapshot.tasks
            .filter { !it.completed && it.dueAt != null && snapshot.reminders.any { r -> r.taskId == it.id } }
        openWithReminders.forEach { task ->
            val reminder = snapshot.reminders.first { it.taskId == task.id }
            scheduler.schedule(
                task.id,
                task.title,
                task.dueAt ?: return@forEach,
                task.hasTime,
                reminder.offsetMinutes
            )
        }
        refreshCountdowns(snapshot)
    }

    private fun refreshCountdowns(snapshot: SyncSnapshot) {
        snapshot.countdowns.forEach { c ->
            scheduler.cancelCountdown(c.id)
            if (!c.reminderEnabled) return@forEach
            val next = CountdownUtil.nextOccurrence(c) ?: return@forEach
            val zone = java.time.ZoneId.systemDefault()
            val trigger = next.atTime(9, 0).atZone(zone).toInstant().toEpochMilli() - c.advanceMinutes * 60_000L
            if (trigger > System.currentTimeMillis()) {
                scheduler.scheduleCountdown(c.id, c.name, trigger)
            }
        }
    }

    private suspend fun replaceAll(snapshot: SyncSnapshot) {
        applySnapshot(snapshot)
    }

    companion object {
        private const val FILE_NAME = "tickdone-backup.json"
    }
}
