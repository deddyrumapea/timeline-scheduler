package com.deddyrumapea.scheduler

import androidx.compose.runtime.Composable
import com.deddyrumapea.scheduler.ui.SchedulerScreen
import com.deddyrumapea.scheduler.ui.theme.SchedulerTheme

@Composable
fun App() {
    SchedulerTheme {
        SchedulerScreen()
    }
}
