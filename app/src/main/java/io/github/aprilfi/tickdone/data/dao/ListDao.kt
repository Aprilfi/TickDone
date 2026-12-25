package io.github.aprilfi.tickdone.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.OnConflictStrategy
import io.github.aprilfi.tickdone.data.model.TaskList
import kotlinx.coroutines.flow.Flow

@Dao
interface ListDao {

    @Query("SELECT * FROM lists ORDER BY isInbox DESC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<TaskList>>

    @Query("SELECT * FROM lists WHERE isInbox = 1 LIMIT 1")
    suspend fun getInbox(): TaskList?

    @Query("SELECT * FROM lists WHERE id = :id")
    suspend fun getById(id: Long): TaskList?

    @Query("SELECT * FROM lists ORDER BY isInbox DESC, sortOrder ASC, name ASC")
    suspend fun getAll(): List<TaskList>

    @Insert
    suspend fun insert(list: TaskList): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplace(list: TaskList)

    @Update
    suspend fun update(list: TaskList)

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM lists")
    suspend fun deleteAll()

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM lists")
    suspend fun nextSortOrder(): Int

    @Query("SELECT COUNT(*) FROM tasks WHERE listId = :listId AND completed = 0")
    fun observeOpenCount(listId: Long): Flow<Int>
}
