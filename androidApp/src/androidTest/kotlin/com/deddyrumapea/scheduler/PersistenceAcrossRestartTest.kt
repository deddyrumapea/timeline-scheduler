package com.deddyrumapea.scheduler

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.deddyrumapea.scheduler.data.RoomScheduleRepository
import com.deddyrumapea.scheduler.data.db.SchedulerDatabase
import com.deddyrumapea.scheduler.data.db.schedulerDatabase
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PersistenceAcrossRestartTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val zone = TimeZone.currentSystemDefault()

    @Test
    fun tc20_changesSurviveARestartWithTheRealDatabase() {
        context.deleteDatabase(SchedulerDatabase.FILE_NAME)
        val repository = RoomScheduleRepository(
            database = schedulerDatabase(context = context),
            clock = Clock.System,
            timeZone = zone,
        )

        val moved = ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(timeoutMillis = WaitMillis) {
                compose.onAllNodes(
                    matcher = hasContentDescription(
                        value = "$StandupTitle, ",
                        substring = true,
                    ),
                ).fetchSemanticsNodes().isNotEmpty()
            }
            val seeded = taskTitled(
                repository = repository,
                title = StandupTitle,
            )
            waitForBar(task = seeded)
            compose.onNode(matcher = barMatcher(task = seeded)).performCustomAccessibilityActionWithLabel(label = "Move later")
            val expected = seeded.copy(
                start = seeded.start + 15.minutes,
                end = seeded.end + 15.minutes,
            )
            waitForBar(task = expected)
            compose.waitUntil(timeoutMillis = WaitMillis) {
                taskTitled(
                    repository = repository,
                    title = StandupTitle,
                ) == expected
            }
            expected
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForBar(task = moved)
            assertEquals(
                moved,
                taskTitled(
                    repository = repository,
                    title = StandupTitle,
                ),
            )
            compose.waitForIdle()
            saveScreenshot(
                image = compose.onAllNodes(matcher = isRoot())[0].captureToImage(),
                fileName = "TC-20-persistence-after-restart",
            )
        }
    }

    private fun taskTitled(
        repository: RoomScheduleRepository,
        title: String,
    ): Task = runBlocking { repository.loadOrSeed() }.tasks.first { it.title == title }

    private fun barMatcher(task: Task): SemanticsMatcher {
        val range = TimeFormat.range(
            start = task.start,
            end = task.end,
            zone = zone,
        )
        return hasContentDescription(value = "${task.title}, $range") and
            SemanticsMatcher.keyIsDefined(key = SemanticsProperties.Selected)
    }

    private fun waitForBar(task: Task) {
        compose.waitUntil(timeoutMillis = WaitMillis) {
            compose.onAllNodes(matcher = barMatcher(task = task)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val StandupTitle = "Standup"
        const val WaitMillis = 10_000L
    }
}
