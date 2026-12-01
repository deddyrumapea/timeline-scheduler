package com.deddyrumapea.scheduler

import androidx.compose.ui.window.ComposeUIViewController
import com.deddyrumapea.scheduler.data.RoomScheduleRepository
import com.deddyrumapea.scheduler.data.db.schedulerDatabase
import com.deddyrumapea.scheduler.presentation.App
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

private val repository by lazy {
    RoomScheduleRepository(
        database = schedulerDatabase(),
        clock = Clock.System,
        timeZone = TimeZone.currentSystemDefault(),
    )
}

fun MainViewController() = ComposeUIViewController { App(repository = repository) }
