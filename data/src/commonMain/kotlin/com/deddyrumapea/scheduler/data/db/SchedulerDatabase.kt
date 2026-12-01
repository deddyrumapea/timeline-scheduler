package com.deddyrumapea.scheduler.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
)
@ConstructedBy(SchedulerDatabaseConstructor::class)
abstract class SchedulerDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        const val FILE_NAME = "scheduler.db"
    }
}
