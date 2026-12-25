package io.github.aprilfi.tickdone.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import io.github.aprilfi.tickdone.data.dao.ListDao
import io.github.aprilfi.tickdone.data.dao.TagDao
import io.github.aprilfi.tickdone.data.dao.TaskDao
import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskReminder
import io.github.aprilfi.tickdone.data.model.TaskTagCrossRef

@Database(
    entities = [
        TaskList::class,
        Task::class,
        Tag::class,
        TaskTagCrossRef::class,
        SubTask::class,
        TaskReminder::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listDao(): ListDao
    abstract fun taskDao(): TaskDao
    abstract fun tagDao(): TagDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "tickdone.db"
            ).build()
    }
}
