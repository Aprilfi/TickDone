package io.github.aprilfi.tickdone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aprilfi.tickdone.data.TaskRepository
import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.RewardState
import io.github.aprilfi.tickdone.data.model.Countdown
import io.github.aprilfi.tickdone.data.sync.AppSettings
import io.github.aprilfi.tickdone.data.sync.SyncManager
import io.github.aprilfi.tickdone.data.sync.SyncStatus
import io.github.aprilfi.tickdone.data.sync.ThemePrefs
import io.github.aprilfi.tickdone.data.sync.SystemCalendarSync
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repo: TaskRepository,
    val settings: AppSettings,
    private val syncManager: SyncManager,
    private val app: TickDoneApp
) : ViewModel() {

    init {
        viewModelScope.launch { repo.ensureDefaultLists() }
    }

    val lists: StateFlow<List<TaskList>> =
        repo.lists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tags: StateFlow<List<Tag>> =
        repo.tags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val openTasks: StateFlow<List<TaskWithDetails>> =
        repo.openTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allTasks: StateFlow<List<TaskWithDetails>> =
        repo.allTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val rewardState: StateFlow<RewardState?> =
        repo.rewardState.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val completionEvents: StateFlow<List<CompletionEvent>> =
        repo.completionEvents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val theme: StateFlow<ThemePrefs> = settings.theme
    val syncStatus: StateFlow<SyncStatus> = syncManager.status
    val countdowns: StateFlow<List<Countdown>> =
        repo.countdowns.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val listFlows = mutableMapOf<Long, StateFlow<List<TaskWithDetails>>>()
    private val taskFlows = mutableMapOf<Long, StateFlow<TaskWithDetails?>>()

    fun tasksFor(listId: Long): StateFlow<List<TaskWithDetails>> =
        listFlows.getOrPut(listId) {
            repo.tasksFor(listId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun taskFor(id: Long): StateFlow<TaskWithDetails?> =
        taskFlows.getOrPut(id) {
            repo.observeTask(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun ensureInbox() = viewModelScope.launch { repo.ensureInbox() }

    fun addTask(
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
    ) = viewModelScope.launch {
        repo.addTask(listId, title, dueAt, hasTime, quadrant, reminderOffset, tagIds, notes, repeatRule, continuousReminder)
    }

    fun addTaskWithTagNames(
        listId: Long,
        title: String,
        dueAt: Long?,
        hasTime: Boolean,
        quadrant: Int,
        reminderOffset: Int?,
        tagNames: List<String>,
        notes: String = "",
        repeatRule: String? = null,
        continuousReminder: Boolean = false,
        calendarReminder: Boolean = false
    ) = viewModelScope.launch {
        val context = app.applicationContext
        val calActive = calendarReminder && SystemCalendarSync.hasPermission(context)
        val appOffset = if (calActive) null else reminderOffset
        repo.addTaskWithTagNames(
            listId, title, dueAt, hasTime, quadrant, appOffset,
            tagNames, notes, repeatRule, continuousReminder,
            calendarReminder = calActive,
            calendarOffsetMinutes = if (calActive) reminderOffset else null
        )
    }

    fun toggleCompleted(task: Task) = viewModelScope.launch { repo.setCompleted(task.id, !task.completed) }

    fun setCompleted(task: Task, completed: Boolean) =
        viewModelScope.launch { repo.setCompleted(task.id, completed) }

    fun setDue(task: Task, dueAt: Long?, hasTime: Boolean) =
        viewModelScope.launch { repo.setDue(task.id, dueAt, hasTime) }

    fun setTime(task: Task, hour: Int, minute: Int) =
        viewModelScope.launch { repo.setTime(task.id, hour, minute) }

    fun setQuadrant(task: Task, quadrant: Int) =
        viewModelScope.launch { repo.setQuadrant(task.id, quadrant) }

    fun setDueWithScope(task: Task, dueAt: Long?, hasTime: Boolean, onlyThis: Boolean) =
        viewModelScope.launch { repo.setDueWithScope(task.id, dueAt, hasTime, onlyThis) }

    fun setRepeat(task: Task, repeatRule: String?) =
        viewModelScope.launch { repo.setRepeat(task.id, repeatRule) }

    fun setContinuous(task: Task, continuous: Boolean) =
        viewModelScope.launch { repo.setContinuous(task.id, continuous) }

    fun setReminder(task: Task, offsetMinutes: Int?) =
        viewModelScope.launch { repo.setReminder(task.id, offsetMinutes) }

    fun updateTexts(task: Task, title: String, notes: String) =
        viewModelScope.launch { repo.updateTexts(task.id, title, notes) }

    fun quickSave(task: Task, rawTitle: String, notes: String) =
        viewModelScope.launch { repo.applyQuickSave(task.id, rawTitle, notes) }

    fun setTaskTags(task: Task, tagIds: List<Long>) =
        viewModelScope.launch { repo.setTaskTags(task.id, tagIds) }

    fun setTaskTagsByName(task: Task, names: List<String>) =
        viewModelScope.launch { repo.setTaskTagsByName(task.id, names) }

    fun applyTaskEdit(
        task: Task,
        rawTitle: String,
        notes: String,
        dueAt: Long?,
        hasTime: Boolean,
        quadrant: Int,
        repeatRule: String?,
        appReminderOffset: Int?,
        calendarReminderOffset: Int?,
        tagNames: List<String>,
        targetListId: Long
    ) = viewModelScope.launch {
        repo.applyTaskEdit(
            task.id, rawTitle, notes, dueAt, hasTime, quadrant,
            repeatRule, tagNames, targetListId
        )
        val calActive = calendarReminderOffset != null &&
            SystemCalendarSync.hasPermission(app.applicationContext)
        repo.setReminder(task.id, if (calActive) null else appReminderOffset)
        repo.setCalendarChannels(task.id, calActive, calendarReminderOffset)
    }

    fun addTag(name: String) = viewModelScope.launch { repo.addTag(name) }

    fun addSubtask(taskId: Long, title: String, sortOrder: Int) =
        viewModelScope.launch { repo.addSubtask(taskId, title, sortOrder) }

    fun toggleSubtask(st: SubTask) = viewModelScope.launch { repo.toggleSubtask(st) }

    fun deleteSubtask(id: Long) = viewModelScope.launch { repo.deleteSubtask(id) }

    fun deleteTask(task: Task) = viewModelScope.launch {
        repo.deleteTask(task.id)
    }

    private var lastDeleted: List<Task>? = null

    fun deleteTaskWithUndo(task: Task) {
        lastDeleted = listOf(task)
        viewModelScope.launch {
            repo.deleteTask(task.id)
        }
    }

    fun batchDelete(tasks: List<Task>) {
        lastDeleted = tasks
        viewModelScope.launch {
            tasks.forEach {
                repo.deleteTask(it.id)
            }
        }
    }

    fun batchComplete(tasks: List<Task>) =
        viewModelScope.launch { tasks.forEach { repo.setCompleted(it.id, true) } }

    fun undoDelete() {
        val tasks = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { tasks.forEach { repo.restoreTask(it) } }
    }

    fun moveTask(task: Task, targetListId: Long) =
        viewModelScope.launch { repo.moveTask(task.id, targetListId) }

    fun togglePinned(task: Task) =
        viewModelScope.launch { repo.togglePinned(task.id) }

    fun reorderTasks(orderedIds: List<Long>) =
        viewModelScope.launch { repo.reorderTasks(orderedIds) }

    fun setDailyGoal(goal: Int) = viewModelScope.launch { repo.setDailyGoal(goal) }

    fun setNotifyMilestones(enabled: Boolean) =
        viewModelScope.launch { repo.setNotifyMilestones(enabled) }

    fun makeUpYesterday() = viewModelScope.launch { repo.makeUpYesterday() }

    fun setAccent(index: Int) = settings.setAccent(index.coerceIn(0, 7))

    fun setDarkMode(mode: Int) = settings.setDarkMode(mode.coerceIn(0, 2))

    fun saveWebdav(url: String, user: String, password: String) {
        settings.webdavUrl = url
        settings.webdavUser = user
        if (password.isNotEmpty()) {
            settings.saveWebdavPassword(app, password)
        }
    }

    fun testWebdav() = viewModelScope.launch {
        syncManager.testConnection().fold(
            onSuccess = { syncManager.notifyResult("连接成功") },
            onFailure = { syncManager.notifyResult("连接失败：${it.message}") }
        )
    }

    fun syncNow() = viewModelScope.launch { syncManager.syncNow() }

    fun setSyncInterval(minutes: Int) {
        settings.syncIntervalMinutes = minutes
        app.schedulePeriodicSync(minutes)
    }

    suspend fun exportJson(): String? = runCatching { syncManager.exportJson() }.getOrNull()

    fun importBackup(text: String) = viewModelScope.launch { syncManager.importBackup(text) }

    fun addCountdown(c: Countdown, calendarReminder: Boolean = false) = viewModelScope.launch {
        repo.addCountdown(c.copy(calendarReminder = calendarReminder))
    }

    fun updateCountdown(c: Countdown, calendarReminder: Boolean = false) = viewModelScope.launch {
        repo.updateCountdown(c.copy(calendarReminder = calendarReminder))
    }

    fun deleteCountdown(id: Long) = viewModelScope.launch {
        repo.deleteCountdown(id)
    }

    fun addList(name: String) = viewModelScope.launch { repo.addList(name) }

    fun renameList(list: TaskList, name: String) = viewModelScope.launch { repo.renameList(list.id, name) }

    fun deleteList(list: TaskList) = viewModelScope.launch { repo.deleteList(list.id) }

    class Factory(private val app: TickDoneApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(app.repository, app.settings, app.syncManager, app) as T
    }
}
