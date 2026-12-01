package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import com.deddyrumapea.scheduler.presentation.uitest.SchedulerRobot.Companion.withSchedulerRobot
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private val IPhone16ProScreenPx = Size(
    width = 1206f,
    height = 2622f,
)
private const val IPhone16ProScale = 3f

@OptIn(
    ExperimentalTestApi::class,
    ExperimentalCoroutinesApi::class,
)
actual fun runSchedulerUiTest(block: SchedulerRobot.() -> Unit) {
    val sharedWithViewModelScope = TestCoroutineScheduler()
    Dispatchers.setMain(dispatcher = StandardTestDispatcher(scheduler = sharedWithViewModelScope))
    try {
        runSkikoComposeUiTest(
            size = IPhone16ProScreenPx,
            density = Density(density = IPhone16ProScale),
            effectContext = StandardTestDispatcher(scheduler = sharedWithViewModelScope),
            runTestContext = StandardTestDispatcher(scheduler = TestCoroutineScheduler()),
            testTimeout = 5.minutes,
        ) { withSchedulerRobot(block = block) }
    } finally {
        Dispatchers.resetMain()
    }
}
