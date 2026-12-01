package com.deddyrumapea.scheduler.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(entities = [TaskEntity::class, SettingsEntity::class], version = 1)
@ConstructedBy(SchedulerDatabaseConstructor::class)
abstract class SchedulerDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        const val FILE_NAME = "scheduler.db"
    }
}

// Room's compiler generates the actual implementations for each platform.
@Suppress("KotlinNoActualForExpect")
expect object SchedulerDatabaseConstructor : RoomDatabaseConstructor<SchedulerDatabase> {
    override fun initialize(): SchedulerDatabase
}

/**
 * Shared builder setup. The platforms only supply where the file lives.
 *
 * Not named `build()`: Room's own member `build()` would win over an extension of that name, and
 * the driver and dispatcher here would silently never be set.
 */
fun RoomDatabase.Builder<SchedulerDatabase>.buildWithBundledDriver(): SchedulerDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
