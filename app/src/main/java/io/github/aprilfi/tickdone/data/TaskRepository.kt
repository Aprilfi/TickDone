package io.github.aprilfi.tickdone.data

import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskReminder
import io.github.aprilfi.tickdone.data.model.TaskTagCrossRef
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.reminder.ReminderScheduler
import io.github.aprilfi.tickdone.util.QuickParser
import io.github.aprilfi.tickdone.util.RecurrenceCodec
import io.github.aprilfi.tickdone.util.CountdownUtil
import io.github.aprilfi.tickdone.data.model.Countdown
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TaskRepository(
    private val db: AppDatabase,
    private val scheduler: ReminderScheduler,
    private val rewards: RewardManager? = null
) {
    private val listDao = db.listDao()
    private val taskDao = db.taskDao()
    private val tagDao = db.tagDao()
    private val inboxMutex = Mutex()

    val lists: Flow<List<TaskList>> = listDao.observeAll()
    val tags: Flow<List<Tag>> = tagDao.observeAll()
    val openTasks: Flow<List<TaskWithDetails>> = taskDao.observeOpenTasks()
    val allTasks: Flow<List<TaskWithDetails>> = taskDao.observeAllTasks()
    val rewardState: Flow<io.github.aprilfi.tickdone.data.model.RewardState?> =
        db.rewardDao().observeState()
    val completionEvents: Flow<List<io.github.aprilfi.tickdone.data.model.CompletionEvent>> =
        db.rewardDao().observeAllEvents()
    val countdowns: Flow<List<Countdown>> = db.countdownDao().observeAll()

    fun tasksFor(listId: Long): Flow<List<TaskWithDetails>> = taskDao.observeByList(listId)

    fun observeTask(id: Long): Flow<TaskWithDetails?> = taskDao.observeTask(id)

    suspend fun ensureInbox(): TaskList = inboxMutex.withLock {
        listDao.getInbox() ?: run {
            val id = listDao.insert(TaskList(name = "收件箱", isInbox = true, sortOrder = 0))
            TaskList(id = id, name = "收件箱", isInbox = true, sortOrder = 0)
        }
    }

    suspend fun addTask(
        listId: Long,
        title: String,
        dueAt: Long?,
        hasTime: Boolean,
        quadrant: Int,
        reminderOffset: Int?,
        tagIds: List<Long>,
        notes: String = "",
        repeatRule: String? = null,
        continuousReminder: Boolean = false
    ): Long {
        val actualListId = if (listId <= 0L) ensureInbox().id else listId
        val order = taskDao.nextSortOrder(actualListId)
        val id = taskDao.insert(
            Task(
                listId = actualListId,
                title = title.trim(),
        quadrant = quadrant,
                dueAt = dueAt,
                hasTime = hasTime,
                sortOrder = order,
                notes = notes.trim(),
                repeatRule = repeatRule,
                continuousReminder = continuousReminder
            )
        )
        tagIds.forEach { tagDao.link(TaskTagCrossRef(taskId = id, tagId = it)) }
        if (dueAt != null && reminderOffset != null) {
            taskDao.insertReminder(TaskReminder(taskId = id, offsetMinutes = reminderOffset))
            scheduler.schedule(id, title.trim(), dueAt, hasTime, reminderOffset)
        }
        return id
    }

    suspend fun addTaskWithTagNames(
        listId: Long,
        title: String,
        dueAt: Long?,
        hasTime: Boolean,
        quadrant: Int,
        reminderOffset: Int?,
        tagNames: List<String>,
        notes: String = "",
        repeatRule: String? = null,
        continuousReminder: Boolean = false
    ): Long {
        val tagIds = resolveTagIds(tagNames)
        return addTask(listId, title, dueAt, hasTime, quadrant, reminderOffset, tagIds, notes, repeatRule, continuousReminder)
    }

    suspend fun setCompleted(taskId: Long, completed: Boolean) {
        val details = taskDao.getById(taskId)
        taskDao.setCompleted(
            taskId,
            completed,
            if (completed) System.currentTimeMillis() else null
        )
        if (completed) scheduler.cancel(taskId) else reschedule(taskId)
        if (details != null) {
            if (completed) {
                rewards?.onTaskCompleted(details.task)
                generateNextOccurrence(details.task)
            } else {
                rewards?.onTaskUncompleted(details.task)
                if (details.task.repeatParentId != 0L) {
                    taskDao.delete(details.task.repeatParentId)
                    scheduler.cancel(details.task.repeatParentId)
                }
            }
        }
    }

    suspend fun setDueWithScope(taskId: Long, dueAt: Long?, hasTime: Boolean, onlyThis: Boolean) {
        val details = taskDao.getById(taskId) ?: return
        val updated = if (onlyThis && details.task.repeatRule != null) {
            details.task.copy(
                dueAt = dueAt,
                hasTime = hasTime,
                repeatBase = details.task.repeatBase ?: details.task.dueAt,
                updatedAt = now()
            )
        } else {
            details.task.copy(dueAt = dueAt, hasTime = hasTime, repeatBase = null, updatedAt = now())
        }
        taskDao.update(updated)
        reschedule(taskId)
    }

    private suspend fun generateNextOccurrence(parent: Task) {
        val rule = RecurrenceCodec.decode(parent.repeatRule) ?: return
        val base = parent.repeatBase ?: parent.dueAt ?: return
        val zone = ZoneId.systemDefault()
        val baseLdt = Instant.ofEpochMilli(base).atZone(zone).toLocalDateTime()
        val next = RecurrenceCodec.nextOccurrence(baseLdt, rule) ?: return
        val nextDue = next.atZone(zone).toInstant().toEpochMilli()
        if (taskDao.countChildOnDate(parent.id, nextDue) > 0) return
        val order = taskDao.nextSortOrder(parent.listId)
        val childId = taskDao.insert(
            parent.copy(
                id = 0L,
                dueAt = nextDue,
                completed = false,
                completedAt = null,
                createdAt = now(),
                updatedAt = now(),
                sortOrder = order,
            repeatParentId = parent.id,
            repeatBase = null
            )
        )
        val parentDetails = taskDao.getById(parent.id)
        parentDetails?.reminders?.forEach { reminder ->
            taskDao.insertReminder(TaskReminder(taskId = childId, offsetMinutes = reminder.offsetMinutes))
            scheduler.schedule(childId, parent.title, nextDue, parent.hasTime, reminder.offsetMinutes)
        }
    }

    suspend fun setDue(taskId: Long, dueAt: Long?, hasTime: Boolean) {
        val details = taskDao.getById(taskId) ?: return
        taskDao.update(details.task.copy(dueAt = dueAt, hasTime = hasTime, updatedAt = now()))
        reschedule(taskId)
    }

    suspend fun setTime(taskId: Long, hour: Int, minute: Int) {
        val details = taskDao.getById(taskId) ?: return
        val due = details.task.dueAt ?: return
        val newDue = Instant.ofEpochMilli(due)
            .atZone(ZoneId.systemDefault())
            .withHour(hour)
            .withMinute(minute)
            .toInstant()
            .toEpochMilli()
        taskDao.update(details.task.copy(dueAt = newDue, hasTime = true, updatedAt = now()))
        reschedule(taskId)
    }

    suspend fun setQuadrant(taskId: Long, quadrant: Int) {
        val details = taskDao.getById(taskId) ?: return
        taskDao.update(details.task.copy(quadrant = quadrant, updatedAt = now()))
    }

    suspend fun setRepeat(taskId: Long, repeatRule: String?) {
        val details = taskDao.getById(taskId) ?: return
        taskDao.update(details.task.copy(repeatRule = repeatRule, repeatBase = null, updatedAt = now()))
    }

    suspend fun setContinuous(taskId: Long, continuous: Boolean) {
        val details = taskDao.getById(taskId) ?: return
        taskDao.update(details.task.copy(continuousReminder = continuous, updatedAt = now()))
    }

    suspend fun setReminder(taskId: Long, offsetMinutes: Int?) {
        val details = taskDao.getById(taskId) ?: return
        taskDao.clearReminders(taskId)
        scheduler.cancel(taskId)
        val due = details.task.dueAt ?: return
        if (offsetMinutes != null) {
            taskDao.insertReminder(TaskReminder(taskId = taskId, offsetMinutes = offsetMinutes))
            scheduler.schedule(taskId, details.task.title, due, details.task.hasTime, offsetMinutes)
        }
    }

    suspend fun updateTexts(taskId: Long, title: String, notes: String) {
        val details = taskDao.getById(taskId) ?: return
        val trimmed = title.trim()
        taskDao.update(
            details.task.copy(
                title = trimmed.ifBlank { details.task.title },
                notes = notes.trim(),
                updatedAt = now()
            )
        )
        if (trimmed.isNotBlank() && trimmed != details.task.title) reschedule(taskId)
    }

    suspend fun applyQuickSave(taskId: Long, rawTitle: String, notes: String) {
        val details = taskDao.getById(taskId) ?: return
        val parsed = QuickParser.parse(rawTitle)
        var task = details.task.copy(
            title = parsed.title.ifBlank { details.task.title },
            notes = notes.trim(),
            updatedAt = now()
        )
        if (parsed.dueAt != null) {
            task = task.copy(dueAt = parsed.dueAt, hasTime = parsed.hasTime)
        }
        taskDao.update(task)
        if (parsed.tags.isNotEmpty()) {
            setTaskTags(taskId, resolveTagIds(parsed.tags))
        }
        if (parsed.dueAt != null) reschedule(taskId)
    }

    suspend fun setTaskTags(taskId: Long, tagIds: List<Long>) {
        tagDao.unlinkAll(taskId)
        tagIds.forEach { tagDao.link(TaskTagCrossRef(taskId = taskId, tagId = it)) }
    }

    suspend fun addTag(name: String): Long {
        return resolveTagIds(listOf(name)).first()
    }

    private suspend fun resolveTagIds(names: List<String>): List<Long> {
        val palette = longArrayOf(
            0xFF4772FA, 0xFF14B8A6, 0xFFF59E0B, 0xFFEC4899, 0xFF8B5CF6, 0xFFB45309
        )
        return names.mapNotNull { name ->
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            tagDao.getByName(trimmed)?.id ?: tagDao.insert(
                Tag(name = trimmed, colorArgb = palette[(tagDao.count() % palette.size).toInt()])
            )
        }
    }

    suspend fun addSubtask(taskId: Long, title: String, sortOrder: Int) {
        taskDao.insertSubtask(SubTask(taskId = taskId, title = title.trim(), sortOrder = sortOrder))
    }

    suspend fun toggleSubtask(st: SubTask) {
        taskDao.updateSubtask(st.copy(completed = !st.completed))
    }

    suspend fun deleteSubtask(id: Long) {
        taskDao.deleteSubtask(id)
    }

    suspend fun deleteTask(taskId: Long) {
        scheduler.cancel(taskId)
        taskDao.delete(taskId)
    }

    suspend fun moveTask(taskId: Long, targetListId: Long) {
        val details = taskDao.getById(taskId) ?: return
        val order = taskDao.nextSortOrder(targetListId)
        taskDao.moveTask(taskId, targetListId, order)
    }

    suspend fun togglePinned(taskId: Long) {
        val details = taskDao.getById(taskId) ?: return
        val newOrder = if (details.task.sortOrder < 0) {
            taskDao.nextSortOrder(details.task.listId)
        } else {
            taskDao.minSortOrder(details.task.listId)
        }
        taskDao.update(details.task.copy(sortOrder = newOrder, updatedAt = now()))
    }

    suspend fun reorderTasks(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> taskDao.updateSortOrder(id, index) }
    }

    suspend fun setDailyGoal(goal: Int) = rewards?.setDailyGoal(goal)

    suspend fun setNotifyMilestones(enabled: Boolean) = rewards?.setNotifyMilestones(enabled)

    suspend fun makeUpYesterday() = rewards?.makeUpYesterday()

    suspend fun addCountdown(c: Countdown): Long {
        val id = db.countdownDao().insert(c)
        refreshCountdownReminders()
        return id
    }

    suspend fun updateCountdown(c: Countdown) {
        db.countdownDao().update(c)
        refreshCountdownReminders()
    }

    suspend fun deleteCountdown(id: Long) {
        scheduler.cancelCountdown(id)
        db.countdownDao().delete(id)
    }

    suspend fun refreshCountdownReminders() {
        db.countdownDao().getAll().forEach { c ->
            scheduler.cancelCountdown(c.id)
            if (!c.reminderEnabled) return@forEach
            val next = CountdownUtil.nextOccurrence(c) ?: return@forEach
            val zone = ZoneId.systemDefault()
            val trigger = next.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                - c.advanceMinutes * 60_000L
            if (trigger > System.currentTimeMillis()) {
                scheduler.scheduleCountdown(c.id, c.name, trigger)
            }
        }
    }

    suspend fun restoreTask(task: Task) {
        taskDao.insertReplace(task)
        reschedule(task.id)
    }

    suspend fun addList(name: String): Long =
        listDao.insert(TaskList(name = name.trim(), sortOrder = listDao.nextSortOrder()))

    suspend fun renameList(listId: Long, name: String) {
        val list = listDao.getById(listId) ?: return
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        listDao.update(list.copy(name = trimmed))
    }

    suspend fun deleteList(listId: Long) {
        val inbox = listDao.getInbox()
        if (inbox?.id == listId) return
        taskDao.getOpenTasksWithDueByList(listId).forEach { scheduler.cancel(it.task.id) }
        listDao.delete(listId)
    }

    suspend fun rescheduleAllReminders() {
        taskDao.getOpenTasksWithDue().forEach { details ->
            scheduler.cancel(details.task.id)
            val due = details.task.dueAt ?: return@forEach
            details.reminders.firstOrNull()?.let { reminder ->
                scheduler.schedule(
                    details.task.id,
                    details.task.title,
                    due,
                    details.task.hasTime,
                    reminder.offsetMinutes
                )
            }
        }
    }

    private suspend fun reschedule(taskId: Long) {
        val details = taskDao.getById(taskId) ?: return
        scheduler.cancel(taskId)
        val due = details.task.dueAt ?: return
        if (details.task.completed) return
        details.reminders.firstOrNull()?.let { reminder ->
            scheduler.schedule(taskId, details.task.title, due, details.task.hasTime, reminder.offsetMinutes)
        }
    }

    private fun now(): Long = System.currentTimeMillis()
}
