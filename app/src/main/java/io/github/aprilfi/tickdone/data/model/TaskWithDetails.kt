package io.github.aprilfi.tickdone.data.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class TaskWithDetails(
    @Embedded val task: Task,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val subtasks: List<SubTask> = emptyList(),
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val reminders: List<TaskReminder> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TaskTagCrossRef::class,
            parentColumn = "taskId",
            entityColumn = "tagId"
        )
    )
    val tags: List<Tag> = emptyList()
)
