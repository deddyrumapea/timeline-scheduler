package com.deddyrumapea.scheduler.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** [position] is the task's row, since rows follow list order. */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val hue: String,
    val position: Int,
)

/**
 * A single row. Its presence also marks that the app has saved before, which is how a first
 * launch (seed sample data) differs from a user who deleted every task.
 */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int,
    val timeScale: String,
    val unitWidthDp: Float,
    /** Null when snapping is off. */
    val snapMinutes: Long?,
    val rowHeightDp: Float,
) {
    companion object {
        const val SINGLE_ROW = 0
    }
}
