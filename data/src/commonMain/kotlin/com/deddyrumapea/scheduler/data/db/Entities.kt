package com.deddyrumapea.scheduler.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val hue: String,
    val position: Int,
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int,
    val timeScale: String,
    val unitWidthDp: Float,
    val snapMinutes: Long?,
    val rowHeightDp: Float,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}
