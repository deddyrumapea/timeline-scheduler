package com.deddyrumapea.scheduler

import androidx.compose.ui.window.ComposeUIViewController
import com.deddyrumapea.scheduler.data.db.RoomSchedulerStore
import com.deddyrumapea.scheduler.data.db.schedulerDatabase

private val store by lazy { RoomSchedulerStore(schedulerDatabase()) }

fun MainViewController() = ComposeUIViewController { App(store) }
