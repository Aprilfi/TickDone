package io.github.aprilfi.tickdone.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.RewardState
import kotlinx.coroutines.flow.Flow

@Dao
interface RewardDao {

    @Query("SELECT * FROM reward_state WHERE id = 1")
    fun observeState(): Flow<RewardState?>

    @Query("SELECT * FROM reward_state WHERE id = 1")
    suspend fun getState(): RewardState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: RewardState)

    @Query("SELECT * FROM completion_events ORDER BY date DESC")
    suspend fun getAllEvents(): List<CompletionEvent>

    @Query("SELECT * FROM completion_events ORDER BY date DESC")
    fun observeAllEvents(): Flow<List<CompletionEvent>>

    @Query("SELECT * FROM completion_events WHERE date = :date LIMIT 1")
    suspend fun getEvent(date: String): CompletionEvent?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: CompletionEvent)

    @Query("DELETE FROM completion_events")
    suspend fun deleteAllEvents()

    @Query("DELETE FROM completion_events WHERE date = :date")
    suspend fun deleteEvent(date: String)
}
