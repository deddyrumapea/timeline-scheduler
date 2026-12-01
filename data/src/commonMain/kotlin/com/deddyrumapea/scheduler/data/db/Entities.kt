package com.deddyrumapea.scheduler.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One task. [position] is its row, since rows follow list order. Times are epoch milliseconds. */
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
 * The timeline settings, a single row. Its presence also marks that the app has saved before,
 * which is how a first launch (seed sample data) differs from a user who deleted every task.
 */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW,
    val timeScale: String,
    val unitWidthDp: Float,
    /** Snap step in minutes, or null when snapping is off. */
    val snapMinutes: Long?,
    val rowHeightDp: Float,
) {
    companion object {
        const val SINGLE_ROW = 0
    }
}
