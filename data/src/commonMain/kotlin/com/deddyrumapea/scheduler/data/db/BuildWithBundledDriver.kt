package com.deddyrumapea.scheduler.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

// Not named build(): Room's member build() would win and the driver would silently never be set.
fun RoomDatabase.Builder<SchedulerDatabase>.buildWithBundledDriver(): SchedulerDatabase =
    setDriver(driver = BundledSQLiteDriver())
        .setQueryCoroutineContext(context = Dispatchers.IO)
        .build()
