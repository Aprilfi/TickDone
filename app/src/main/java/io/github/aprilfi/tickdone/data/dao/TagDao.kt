package io.github.aprilfi.tickdone.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.TaskTagCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags ORDER BY name")
    fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Tag?

    @Query("SELECT * FROM tags ORDER BY name")
    suspend fun getAll(): List<Tag>

    @Insert
    suspend fun insert(tag: Tag): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplace(tag: Tag)

    @Update
    suspend fun update(tag: Tag)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM tags")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM tags")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(cross: TaskTagCrossRef)

    @Query("SELECT * FROM task_tags")
    suspend fun getAllLinks(): List<TaskTagCrossRef>

    @Query("DELETE FROM task_tags WHERE taskId = :taskId")
    suspend fun unlinkAll(taskId: Long)

    @Query("DELETE FROM task_tags")
    suspend fun deleteAllLinks()
}
