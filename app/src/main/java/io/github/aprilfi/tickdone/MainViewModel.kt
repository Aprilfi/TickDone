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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repo: TaskRepository) : ViewModel() {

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
        priority: Int,
        reminderOffset: Int?,
        tagIds: List<Long>
    ) = viewModelScope.launch {
        repo.addTask(listId, title, dueAt, hasTime, priority, reminderOffset, tagIds)
    }

    fun addTaskWithTagNames(
        listId: Long,
        title: String,
        dueAt: Long?,
        hasTime: Boolean,
        priority: Int,
        reminderOffset: Int?,
        tagNames: List<String>
    ) = viewModelScope.launch {
        repo.addTaskWithTagNames(listId, title, dueAt, hasTime, priority, reminderOffset, tagNames)
    }

    fun toggleCompleted(task: Task) = viewModelScope.launch { repo.setCompleted(task.id, !task.completed) }

    fun setCompleted(task: Task, completed: Boolean) =
        viewModelScope.launch { repo.setCompleted(task.id, completed) }

    fun setDue(task: Task, dueAt: Long?, hasTime: Boolean) =
        viewModelScope.launch { repo.setDue(task.id, dueAt, hasTime) }

    fun setTime(task: Task, hour: Int, minute: Int) =
        viewModelScope.launch { repo.setTime(task.id, hour, minute) }

    fun setPriority(task: Task, priority: Int) =
        viewModelScope.launch { repo.setPriority(task.id, priority) }

    fun setReminder(task: Task, offsetMinutes: Int?) =
        viewModelScope.launch { repo.setReminder(task.id, offsetMinutes) }

    fun updateTexts(task: Task, title: String, notes: String) =
        viewModelScope.launch { repo.updateTexts(task.id, title, notes) }

    fun quickSave(task: Task, rawTitle: String, notes: String) =
        viewModelScope.launch { repo.applyQuickSave(task.id, rawTitle, notes) }

    fun setTaskTags(task: Task, tagIds: List<Long>) =
        viewModelScope.launch { repo.setTaskTags(task.id, tagIds) }

    fun addTag(name: String) = viewModelScope.launch { repo.addTag(name) }

    fun addSubtask(taskId: Long, title: String, sortOrder: Int) =
        viewModelScope.launch { repo.addSubtask(taskId, title, sortOrder) }

    fun toggleSubtask(st: SubTask) = viewModelScope.launch { repo.toggleSubtask(st) }

    fun deleteSubtask(id: Long) = viewModelScope.launch { repo.deleteSubtask(id) }

    fun deleteTask(task: Task) = viewModelScope.launch { repo.deleteTask(task.id) }

    private var lastDeleted: List<Task>? = null

    fun deleteTaskWithUndo(task: Task) {
        lastDeleted = listOf(task)
        viewModelScope.launch { repo.deleteTask(task.id) }
    }

    fun batchDelete(tasks: List<Task>) {
        lastDeleted = tasks
        viewModelScope.launch { tasks.forEach { repo.deleteTask(it.id) } }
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

    fun addList(name: String) = viewModelScope.launch { repo.addList(name) }

    fun renameList(list: TaskList, name: String) = viewModelScope.launch { repo.renameList(list.id, name) }

    fun deleteList(list: TaskList) = viewModelScope.launch { repo.deleteList(list.id) }

    class Factory(private val app: TickDoneApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(app.repository) as T
    }
}
