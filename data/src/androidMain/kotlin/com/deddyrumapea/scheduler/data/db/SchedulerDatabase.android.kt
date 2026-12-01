package com.deddyrumapea.scheduler.data.db

import android.content.Context
import androidx.room.Room

@Volatile
private var instance: SchedulerDatabase? = null

/** One database per process, so a recreated activity reuses the open connection. */
fun schedulerDatabase(context: Context): SchedulerDatabase =
    instance ?: synchronized(SchedulerDatabase::class) {
        instance ?: run {
            val app = context.applicationContext
            Room.databaseBuilder<SchedulerDatabase>(
                context = app,
                name = app.getDatabasePath(SchedulerDatabase.FILE_NAME).absolutePath,
            )
                .buildWithBundledDriver()
                .also { instance = it }
        }
    }
