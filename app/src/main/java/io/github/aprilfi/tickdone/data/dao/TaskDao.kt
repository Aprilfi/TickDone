package io.github.aprilfi.tickdone.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskReminder
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Transaction
    @Query("SELECT * FROM tasks WHERE listId = :listId ORDER BY completed ASC, sortOrder ASC, createdAt DESC")
    fun observeByList(listId: Long): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE completed = 0 ORDER BY sortOrder ASC, createdAt DESC")
    fun observeOpenTasks(): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY completed ASC, sortOrder ASC, createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeTask(id: Long): Flow<TaskWithDetails?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskWithDetails?

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE tasks SET completed = :completed, completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?)

    @Query("UPDATE tasks SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Query("UPDATE tasks SET listId = :listId, sortOrder = :sortOrder WHERE id = :id")
    suspend fun moveTask(id: Long, listId: Long, sortOrder: Int)

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertReplace(task: Task)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM tasks WHERE listId = :listId")
    suspend fun nextSortOrder(listId: Long): Int

    @Query("SELECT COALESCE(MIN(sortOrder), 0) - 1 FROM tasks WHERE listId = :listId")
    suspend fun minSortOrder(listId: Long): Int

    @Insert
    suspend fun insertSubtask(st: SubTask): Long

    @Update
    suspend fun updateSubtask(st: SubTask)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteSubtask(id: Long)

    @Insert
    suspend fun insertReminder(r: TaskReminder): Long

    @Query("DELETE FROM reminders WHERE taskId = :taskId")
    suspend fun clearReminders(taskId: Long)

    @Transaction
    @Query("SELECT * FROM tasks WHERE completed = 0 AND dueAt IS NOT NULL")
    suspend fun getOpenTasksWithDue(): List<TaskWithDetails>

    @Transaction
    @Query("SELECT * FROM tasks WHERE listId = :listId AND completed = 0 AND dueAt IS NOT NULL")
    suspend fun getOpenTasksWithDueByList(listId: Long): List<TaskWithDetails>
}
