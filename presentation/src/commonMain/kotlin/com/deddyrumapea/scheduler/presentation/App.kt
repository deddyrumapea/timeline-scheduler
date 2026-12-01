package com.deddyrumapea.scheduler.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerScreen
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerViewModel
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

@Composable
fun App(repository: ScheduleRepository) {
    SchedulerTheme(dark = isSystemInDarkTheme()) {
        SchedulerScreen(
            viewModel = viewModel {
                SchedulerViewModel(
                    repository = repository,
                    clock = Clock.System,
                    timeZone = TimeZone.currentSystemDefault(),
                )
            },
        )
    }
}
