package com.deddyrumapea.scheduler.presentation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import com.deddyrumapea.scheduler.presentation.state.SchedulerViewModel
import com.deddyrumapea.scheduler.presentation.ui.SchedulerScreen
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme

/**
 * The whole app. The platform passes in the [repository] it built from the data layer; this
 * layer only knows the domain interface.
 */
@Composable
fun App(repository: ScheduleRepository) {
    SchedulerTheme {
        SchedulerScreen(viewModel { SchedulerViewModel(repository) })
    }
}
