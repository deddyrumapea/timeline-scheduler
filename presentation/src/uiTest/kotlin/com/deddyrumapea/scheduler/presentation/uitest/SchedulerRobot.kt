package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerScreen
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerViewModel
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalTestApi::class)
class SchedulerRobot(val test: ComposeUiTest) {

    val zone: TimeZone = TimeZone.currentSystemDefault()
    lateinit var samples: SampleTasks
        private set
    lateinit var repository: InMemoryScheduleRepository
        private set
    lateinit var viewModel: SchedulerViewModel
        private set
    private val viewModelStore = ViewModelStore()

    val state: SchedulerUiState get() = viewModel.uiState

    val pxPerMinute: Float get() = state.config.unitWidthDp * test.density.density / MinutesPerHour

    val rowHeightPx: Float get() = state.config.rowHeightDp * test.density.density

    fun launch(dark: Boolean) {
        samples = SampleTasks(
            now = Clock.System.now(),
            zone = zone,
        )
        repository = InMemoryScheduleRepository(
            initial = Schedule(
                tasks = samples.all,
                config = TimelineConfig.Default,
            ),
        )
        test.runOnUiThread {
            viewModel = ViewModelProvider.create(
                store = viewModelStore,
                factory = viewModelFactory {
                    initializer {
                        SchedulerViewModel(
                            repository = repository,
                            clock = Clock.System,
                            timeZone = zone,
                        )
                    }
                },
            )[SchedulerViewModel::class]
        }
        test.setContent {
            SchedulerTheme(dark = dark) {
                SchedulerScreen(viewModel = viewModel)
            }
        }
        test.waitUntil(timeoutMillis = WaitMillis) { state.hasLoadedSchedule }
        waitUntilShown(matcher = barWithTitle(title = SampleTasks.TeamSync))
        settle()
    }

    fun close() {
        test.runOnUiThread { viewModelStore.clear() }
    }

    fun settle() {
        test.mainClock.advanceTimeBy(milliseconds = SettleMillis)
        test.waitForIdle()
    }

    fun screenshot(fileName: String) {
        settle()
        saveScreenshot(
            image = test.onAllNodes(matcher = isRoot())[0].captureToImage(),
            fileName = fileName,
        )
    }

    fun task(title: String): Task = state.tasks.first { it.title == title }

    fun barDescription(task: Task): String = "${task.title}, ${
        TimeFormat.range(
            start = task.start,
            end = task.end,
            zone = zone,
        )
    }"

    fun barWithTitle(title: String): SemanticsMatcher =
        hasContentDescription(
            value = "$title, ",
            substring = true,
        ) and SemanticsMatcher.keyIsDefined(key = SemanticsProperties.Selected)

    fun bar(title: String): SemanticsNodeInteraction = test.onNode(matcher = barWithTitle(title = title))

    fun bars(title: String): SemanticsNodeInteractionCollection = test.onAllNodes(matcher = barWithTitle(title = title))

    fun assertBarShows(task: Task) {
        waitUntilShown(
            matcher = hasContentDescription(value = barDescription(task = task)) and
                SemanticsMatcher.keyIsDefined(key = SemanticsProperties.Selected),
        )
    }

    fun boundsOf(node: SemanticsNodeInteraction): Rect {
        val semanticsNode = node.fetchSemanticsNode()
        return Rect(
            offset = semanticsNode.positionInRoot,
            size = semanticsNode.size.toSize(),
        )
    }

    fun exists(matcher: SemanticsMatcher): Boolean =
        test.onAllNodes(matcher = matcher).fetchSemanticsNodes().isNotEmpty()

    fun waitUntilShown(matcher: SemanticsMatcher) {
        test.waitUntil(timeoutMillis = WaitMillis) { exists(matcher = matcher) }
    }

    fun waitUntilGone(matcher: SemanticsMatcher) {
        test.waitUntil(timeoutMillis = WaitMillis) { !exists(matcher = matcher) }
    }

    fun select(title: String) {
        bar(title = title).performClick()
        waitUntilShown(matcher = hasContentDescription(value = "Task actions"))
        settle()
    }

    fun longPressDrag(
        node: SemanticsNodeInteraction,
        from: Offset,
        by: Offset,
        release: Boolean,
    ) {
        node.performTouchInput {
            down(position = from)
            repeat(times = LongPressHoldSteps) {
                moveBy(
                    delta = Offset.Zero,
                    delayMillis = LongPressHoldStepMillis,
                )
            }
            repeat(times = DragSteps) {
                moveBy(
                    delta = by / DragSteps.toFloat(),
                    delayMillis = DragStepMillis,
                )
            }
            if (release) up()
        }
        if (release) {
            settle()
        } else {
            driveClockManually()
            advanceClockBy(milliseconds = SettleMillis)
        }
    }

    fun liftHeldFinger(node: SemanticsNodeInteraction) {
        driveClockAutomatically()
        node.performTouchInput { up() }
        settle()
    }

    fun driveClockManually() {
        test.mainClock.autoAdvance = false
    }

    fun driveClockAutomatically() {
        test.mainClock.autoAdvance = true
    }

    fun advanceClockBy(milliseconds: Long) {
        test.mainClock.advanceTimeBy(milliseconds = milliseconds)
        test.waitForIdle()
    }

    fun nowPillLabel(): String = TimeFormat.timePillLabel(
        scale = state.config.timeScale,
        time = state.now,
        zone = zone,
    )

    fun nowPill(): SemanticsNodeInteraction = test.onNode(matcher = hasText(text = nowPillLabel()))

    fun root(): SemanticsNodeInteraction = test.onAllNodes(matcher = isRoot())[0]

    fun emptyGridRowY(): Float = boundsOf(node = bar(title = SampleTasks.TeamSync)).center.y + rowHeightPx

    fun drag(
        node: SemanticsNodeInteraction,
        by: Offset,
    ) {
        dragFrom(
            node = node,
            from = boundsOf(node = node).size.center,
            by = by,
        )
    }

    fun dragFrom(
        node: SemanticsNodeInteraction,
        from: Offset,
        by: Offset,
    ) {
        node.performTouchInput {
            down(position = from)
            repeat(times = DragSteps) {
                moveBy(
                    delta = by / DragSteps.toFloat(),
                    delayMillis = DragStepMillis,
                )
            }
            moveBy(
                delta = Offset.Zero,
                delayMillis = StillBeforeReleaseMillis,
            )
            up()
        }
        settle()
    }

    fun expandTaskSheet() {
        val compactSummary = hasText(
            text = "Time and color",
            substring = true,
        )
        if (exists(matcher = compactSummary)) test.onNode(matcher = compactSummary).performClick()
        waitUntilShown(
            matcher = hasContentDescription(
                value = "Starts ",
                substring = true,
            ),
        )
        settle()
    }

    fun headerImage(): ImageBitmap = test.onNode(
        matcher = hasContentDescription(
            value = "Time axis",
            substring = true,
        ),
    ).captureToImage()

    fun fractionOfDifferingPixels(
        first: ImageBitmap,
        second: ImageBitmap,
        secondShiftedByPx: Int,
    ): Float {
        val a = first.toPixelMap()
        val b = second.toPixelMap()
        var compared = 0
        var differing = 0
        val height = minOf(
            a.height,
            b.height,
        )
        val width = minOf(
            a.width,
            b.width,
        )
        for (y in 0 until height step PixelSampleStep) {
            for (x in 0 until width step PixelSampleStep) {
                val shiftedX = x + secondShiftedByPx
                if (shiftedX !in 0 until width) continue
                compared++
                val difference = abs(a[x, y].luminance() - b[shiftedX, y].luminance())
                if (difference > LuminanceTolerance) differing++
            }
        }
        return if (compared == 0) 1f else differing.toFloat() / compared
    }

    fun meanLuminance(image: ImageBitmap): Float {
        val pixels = image.toPixelMap()
        var sum = 0f
        var count = 0
        for (y in 0 until pixels.height step PixelSampleStep) {
            for (x in 0 until pixels.width step PixelSampleStep) {
                sum += pixels[x, y].luminance()
                count++
            }
        }
        return sum / count
    }

    companion object {
        const val WaitMillis = 10_000L
        const val SettleMillis = 1_500L
        private const val MinutesPerHour = 60f
        private const val LongPressHoldSteps = 6
        private const val LongPressHoldStepMillis = 100L
        private const val DragSteps = 24
        private const val DragStepMillis = 16L
        private const val StillBeforeReleaseMillis = 200L
        private const val PixelSampleStep = 3
        private const val LuminanceTolerance = 0.12f

        fun ComposeUiTest.withSchedulerRobot(block: SchedulerRobot.() -> Unit) {
            val robot = SchedulerRobot(test = this)
            try {
                robot.block()
            } finally {
                robot.close()
            }
        }
    }
}
