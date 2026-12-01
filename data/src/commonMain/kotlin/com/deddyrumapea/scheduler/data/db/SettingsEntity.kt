package com.deddyrumapea.scheduler.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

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
