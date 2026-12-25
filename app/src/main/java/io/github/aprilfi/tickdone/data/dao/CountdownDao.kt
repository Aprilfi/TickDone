package io.github.aprilfi.tickdone.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.aprilfi.tickdone.data.model.Countdown
import kotlinx.coroutines.flow.Flow

@Dao
interface CountdownDao {

    @Query("SELECT * FROM countdowns ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Countdown>>

    @Query("SELECT * FROM countdowns")
    suspend fun getAll(): List<Countdown>

    @Query("SELECT * FROM countdowns WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Countdown?

    @Insert
    suspend fun insert(c: Countdown): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplace(c: Countdown)

    @Update
    suspend fun update(c: Countdown)

    @Query("DELETE FROM countdowns WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM countdowns")
    suspend fun deleteAll()
}
