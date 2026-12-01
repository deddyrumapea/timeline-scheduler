package com.deddyrumapea.scheduler

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deddyrumapea.scheduler.data.SchedulerStore
import com.deddyrumapea.scheduler.state.SchedulerViewModel
import com.deddyrumapea.scheduler.ui.SchedulerScreen
import com.deddyrumapea.scheduler.ui.theme.SchedulerTheme

/** @param store where the schedule is saved; null keeps it in memory (previews). */
@Composable
fun App(store: SchedulerStore? = null) {
    SchedulerTheme {
        SchedulerScreen(viewModel { SchedulerViewModel(store = store) })
    }
}
