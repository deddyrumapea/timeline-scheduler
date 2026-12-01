package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.deddyrumapea.scheduler.presentation.uitest.SchedulerRobot.Companion.withSchedulerRobot

@OptIn(ExperimentalTestApi::class)
actual fun runSchedulerUiTest(block: SchedulerRobot.() -> Unit) {
    runComposeUiTest { withSchedulerRobot(block = block) }
}
