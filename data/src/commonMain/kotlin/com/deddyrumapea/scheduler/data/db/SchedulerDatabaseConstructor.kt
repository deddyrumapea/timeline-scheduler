package com.deddyrumapea.scheduler.data.db

import androidx.room.RoomDatabaseConstructor

@Suppress("KotlinNoActualForExpect")
expect object SchedulerDatabaseConstructor : RoomDatabaseConstructor<SchedulerDatabase> {
    override fun initialize(): SchedulerDatabase
}
