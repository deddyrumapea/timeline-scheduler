package com.deddyrumapea.scheduler.data.db

import androidx.room.Room
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun schedulerDatabase(): SchedulerDatabase {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val documentsPath = requireNotNull(documents?.path) { "No documents directory" }
    val path = documentsPath + "/" + SchedulerDatabase.FILE_NAME
    return Room.databaseBuilder<SchedulerDatabase>(name = path).buildWithBundledDriver()
}
