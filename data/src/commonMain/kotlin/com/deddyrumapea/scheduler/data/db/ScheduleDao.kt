package com.deddyrumapea.scheduler.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM tasks ORDER BY position")
    suspend fun tasksInRowOrder(): List<TaskEntity>

    @Query("SELECT * FROM settings WHERE id = 0")
    suspend fun settingsIfSavedBefore(): SettingsEntity?

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Insert
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Upsert
    suspend fun upsertSettings(settings: SettingsEntity)

    @Transaction
    suspend fun replaceEverything(
        tasks: List<TaskEntity>,
        settings: SettingsEntity,
    ) {
        clearTasks()
        insertTasks(tasks = tasks)
        upsertSettings(settings = settings)
    }
}
