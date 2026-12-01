package com.deddyrumapea.scheduler

import androidx.compose.ui.window.ComposeUIViewController
import com.deddyrumapea.scheduler.data.RoomScheduleRepository
import com.deddyrumapea.scheduler.data.db.schedulerDatabase
import com.deddyrumapea.scheduler.presentation.App
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

private val repository by lazy {
    RoomScheduleRepository(
        database = schedulerDatabase(),
        clock = Clock.System,
        timeZone = TimeZone.currentSystemDefault(),
    )
}

fun MainViewController() = ComposeUIViewController { App(repository = repository) }
