package io.github.aprilfi.tickdone.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reward_state")
data class RewardState(
    @PrimaryKey val id: Int = 1,
    val totalPoints: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastCompletedDate: String? = null,
    val dailyGoal: Int = 5,
    val notifyMilestones: Boolean = true
)

@Entity(tableName = "completion_events")
data class CompletionEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val count: Int,
    val points: Int,
    val isMakeup: Boolean = false
)
