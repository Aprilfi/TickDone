package io.github.aprilfi.tickdone.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "lists")
data class TaskList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isInbox: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskList::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId"), Index("dueAt"), Index("completedAt")]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val listId: Long,
    val title: String,
    val notes: String = "",
    val priority: Int = PRIORITY_NONE,
    val quadrant: Int = QUADRANT_UNCLASSIFIED,
    val dueAt: Long? = null,
    val hasTime: Boolean = false,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    val repeatRule: String? = null,
    val repeatFromCompletion: Boolean = false,
    val repeatParentId: Long = 0L,
    val repeatBase: Long? = null,
    val continuousReminder: Boolean = false,
    val calendarReminder: Boolean = false,
    val calendarOffsetMinutes: Int? = null
) {
    companion object {
        const val PRIORITY_NONE = 0
        const val PRIORITY_LOW = 1
        const val PRIORITY_MEDIUM = 2
        const val PRIORITY_HIGH = 3
        const val QUADRANT_UNCLASSIFIED = -1
        const val QUADRANT_IMPORTANT_URGENT = 0
        const val QUADRANT_IMPORTANT_NOT_URGENT = 1
        const val QUADRANT_NOT_IMPORTANT_URGENT = 2
        const val QUADRANT_NOT_IMPORTANT_NOT_URGENT = 3
    }
}

@Entity(tableName = "countdowns")
data class Countdown(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: Int = TYPE_FESTIVAL,
    val isLunar: Boolean = false,
    val year: Int? = null,
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean = false,
    val reminderEnabled: Boolean = true,
    val advanceMinutes: Int = 0,
    val reminderTimeMinutes: Int = 540,
    val repeatYearly: Boolean = true,
    val calendarReminder: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_FESTIVAL = 0
        const val TYPE_BIRTHDAY = 1
        const val TYPE_COUNTDOWN = 2
        const val TYPE_ANNIVERSARY = 3
    }
}

@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Long
)

@Entity(
    tableName = "task_tags",
    primaryKeys = ["taskId", "tagId"],
    indices = [Index("tagId")]
)
data class TaskTagCrossRef(
    val taskId: Long,
    val tagId: Long
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val title: String,
    val completed: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class TaskReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val offsetMinutes: Int = 0
)
