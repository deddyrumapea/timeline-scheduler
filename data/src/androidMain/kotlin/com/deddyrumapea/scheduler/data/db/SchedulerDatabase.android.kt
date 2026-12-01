package com.deddyrumapea.scheduler.data.db

import android.content.Context
import androidx.room.Room

@Volatile
private var processWideDatabase: SchedulerDatabase? = null

fun schedulerDatabase(context: Context): SchedulerDatabase =
    processWideDatabase ?: synchronized(SchedulerDatabase::class) {
        processWideDatabase ?: run {
            val app = context.applicationContext
            Room.databaseBuilder<SchedulerDatabase>(
                context = app,
                name = app.getDatabasePath(SchedulerDatabase.FILE_NAME).absolutePath,
            )
                .buildWithBundledDriver()
                .also { processWideDatabase = it }
        }
    }
