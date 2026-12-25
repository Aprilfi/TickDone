package io.github.aprilfi.tickdone.data.sync

import io.github.aprilfi.tickdone.data.model.Task
import java.time.LocalDate

data class TaskMergeResult(
    val toUpdate: List<Task>,
    val toInsert: List<Task>,
    val conflictCopies: List<Pair<Long, Task>>
)

fun mergeTasks(
    local: List<Task>,
    remote: List<Task>,
    lastSyncAt: Long,
    now: LocalDate = LocalDate.now()
): TaskMergeResult {
    val localById = local.associateBy { it.id }
    val toUpdate = mutableListOf<Task>()
    val toInsert = mutableListOf<Task>()
    val conflicts = mutableListOf<Pair<Long, Task>>()

    remote.forEach { remoteTask ->
        val localTask = localById[remoteTask.id]
        when {
            localTask == null -> toInsert += remoteTask
            else -> {
                val localChanged = localTask.updatedAt > lastSyncAt
                val remoteChanged = remoteTask.updatedAt > lastSyncAt
                when {
                    localChanged && remoteChanged && localTask.updatedAt != remoteTask.updatedAt ->
                        conflicts += remoteTask.id to remoteTask.copy(
                            id = 0L,
                            title = remoteTask.title + " (冲突副本-${now.year}-${now.monthValue}-${now.dayOfMonth})",
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                    !localChanged && remoteChanged -> toUpdate += remoteTask
                    else -> Unit
                }
            }
        }
    }
    return TaskMergeResult(toUpdate, toInsert, conflicts)
}
