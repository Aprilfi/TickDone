package io.github.aprilfi.tickdone.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.aprilfi.tickdone.data.dao.ListDao
import io.github.aprilfi.tickdone.data.dao.TagDao
import io.github.aprilfi.tickdone.data.dao.TaskDao
import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskReminder
import io.github.aprilfi.tickdone.data.model.TaskTagCrossRef
import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.RewardState
import io.github.aprilfi.tickdone.data.dao.RewardDao

@Database(
    entities = [
        TaskList::class,
        Task::class,
        Tag::class,
        TaskTagCrossRef::class,
        SubTask::class,
        TaskReminder::class,
        RewardState::class,
        CompletionEvent::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listDao(): ListDao
    abstract fun taskDao(): TaskDao
    abstract fun tagDao(): TagDao
    abstract fun rewardDao(): RewardDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reward_state` (" +
                        "`id` INTEGER NOT NULL, `totalPoints` INTEGER NOT NULL, `currentStreak` INTEGER NOT NULL, " +
                        "`longestStreak` INTEGER NOT NULL, `lastCompletedDate` TEXT, `dailyGoal` INTEGER NOT NULL, " +
                        "`notifyMilestones` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `completion_events` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, " +
                        "`count` INTEGER NOT NULL, `points` INTEGER NOT NULL, `isMakeup` INTEGER NOT NULL)"
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "tickdone.db"
            ).addMigrations(MIGRATION_1_2).build()
    }
}
