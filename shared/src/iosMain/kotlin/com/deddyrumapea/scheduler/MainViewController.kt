package com.deddyrumapea.scheduler

import androidx.compose.ui.window.ComposeUIViewController
import com.deddyrumapea.scheduler.data.RoomScheduleRepository
import com.deddyrumapea.scheduler.data.db.schedulerDatabase
import com.deddyrumapea.scheduler.presentation.App

private val repository by lazy { RoomScheduleRepository(schedulerDatabase()) }

fun MainViewController() = ComposeUIViewController { App(repository) }
