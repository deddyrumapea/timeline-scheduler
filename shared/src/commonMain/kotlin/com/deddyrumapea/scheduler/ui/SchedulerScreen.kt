package com.deddyrumapea.scheduler.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deddyrumapea.scheduler.model.TimeScale
import com.deddyrumapea.scheduler.state.SchedulerViewModel
import com.deddyrumapea.scheduler.timeline.TimeFormat
import com.deddyrumapea.scheduler.timeline.TimeMath
import com.deddyrumapea.scheduler.ui.components.IconButton
import com.deddyrumapea.scheduler.ui.components.Icons
import com.deddyrumapea.scheduler.ui.components.NewTaskButton
import com.deddyrumapea.scheduler.ui.components.SegmentedControl
import com.deddyrumapea.scheduler.ui.components.SnapChip
import com.deddyrumapea.scheduler.ui.components.TextAction
import com.deddyrumapea.scheduler.ui.components.Toast
import com.deddyrumapea.scheduler.ui.components.ZoomPill
import com.deddyrumapea.scheduler.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.ui.timeline.DragController
import com.deddyrumapea.scheduler.ui.timeline.DragMode
import com.deddyrumapea.scheduler.ui.timeline.DragSession
import com.deddyrumapea.scheduler.ui.timeline.Timeline
import com.deddyrumapea.scheduler.ui.timeline.rememberTimelineState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val ZoomStep = 1.25f

@Composable
fun SchedulerScreen(viewModel: SchedulerViewModel = viewModel { SchedulerViewModel() }) {
    val ui = viewModel.uiState
    val config = ui.config
    val colors = SchedulerTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val timeline = rememberTimelineState(ui.range, config)
    // Config is the source of truth; the viewport follows it, keeping the center time in place.
    // Pinch updates the viewport first (around the fingers) and then config, so this is a no-op then.
    LaunchedEffect(config.timeScale, config.unitWidth) { timeline.setGeometry(config.timeScale, config.unitWidth) }

    val drag = remember(timeline) {
        DragController(
            timeline = timeline,
            snapStep = { viewModel.uiState.config.snap },
            onSnapStep = { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) },
        )
    }
    val session = drag.session
    val now by rememberNow()
    val verticalScroll = rememberScrollState()
    var showSettings by remember { mutableStateOf(false) }

    fun zoomTo(width: Dp) {
        timeline.setGeometry(timeline.scale, width)
        viewModel.setUnitWidth(timeline.unitWidth)
    }

    Box(Modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            AppBar(
                overline = TimeFormat.overline(now.toLocalDateTime(ui.timeZone).date),
                session = session,
                onJumpToNow = { scope.launch { timeline.animateTo(now) } },
                onSettings = { showSettings = true },
                onCancel = { drag.cancel() },
            )
            Row(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                    .alpha(if (session != null) 0.4f else 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SegmentedControl(
                    options = TimeScale.entries,
                    selected = config.timeScale,
                    label = { it.label },
                    onSelect = viewModel::setTimeScale,
                    enabled = session == null,
                    modifier = Modifier.weight(1f),
                )
                SnapChip(
                    label = TimeFormat.snapChip(config.snap),
                    onCycle = viewModel::cycleSnap,
                    onOpenSettings = { showSettings = true },
                    enabled = session == null,
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            Timeline(
                state = timeline,
                drag = drag,
                tasks = ui.tasks,
                config = config,
                selectedId = ui.selectedId,
                now = now,
                zone = ui.timeZone,
                verticalScroll = verticalScroll,
                bottomPadding = 120.dp,
                onSelect = viewModel::select,
                onCommit = viewModel::commitTask,
                onPinchZoom = viewModel::setUnitWidth,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()) {
            val idle = session == null
            AnimatedVisibility(
                visible = idle,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 28.dp),
            ) {
                ZoomPill(
                    percent = config.zoomPercent,
                    onZoomOut = { zoomTo(timeline.unitWidth / ZoomStep) },
                    onReset = { zoomTo(config.timeScale.defaultUnitWidth) },
                    onZoomIn = { zoomTo(timeline.unitWidth * ZoomStep) },
                )
            }
            AnimatedVisibility(
                visible = idle,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.8f),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.8f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 24.dp),
            ) {
                NewTaskButton(onClick = {
                    viewModel.addTask(around = timeline.timeAtViewport(timeline.viewportWidth / 2f))
                    scope.launch {
                        withFrameNanos { } // let the new row lay out so maxValue includes it
                        verticalScroll.animateScrollTo(verticalScroll.maxValue)
                    }
                })
            }
            AnimatedVisibility(
                visible = !idle,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp),
            ) {
                val s = session
                if (s != null) {
                    Toast(
                        text = dragToastText(s, config.snap),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }

        if (showSettings) {
            SettingsSheet(
                config = config,
                onTimeScale = viewModel::setTimeScale,
                onUnitWidth = ::zoomTo,
                onSnap = viewModel::setSnap,
                onRowHeight = viewModel::setRowHeight,
                onReset = viewModel::resetConfig,
                onDismiss = { showSettings = false },
            )
        }
    }
}

private fun dragToastText(session: DragSession, snap: kotlin.time.Duration?): String = when {
    session.hitMinimum -> "Minimum length ${TimeFormat.snapLong(TimeMath.minDuration(snap))}"
    snap == null -> "Snap off, free drag"
    else -> "Snapping to ${TimeFormat.snapLong(snap)}"
}

@Composable
private fun AppBar(
    overline: String,
    session: DragSession?,
    onJumpToNow: () -> Unit,
    onSettings: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            val (eyebrow, eyebrowColor) = when (session?.mode) {
                null -> overline to colors.ink3
                DragMode.Move -> "Moving task" to colors.accentInk
                DragMode.ResizeStart -> "Resizing start" to colors.accentInk
                DragMode.ResizeEnd -> "Resizing end" to colors.accentInk
            }
            BasicText(eyebrow.uppercase(), style = type.overline.copy(color = eyebrowColor))
            BasicText(
                session?.original?.title ?: "Schedule",
                style = type.display.copy(color = colors.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp).semantics { heading() },
            )
        }
        if (session == null) {
            IconButton(Icons.Clock, "Jump to now", onJumpToNow)
            IconButton(Icons.Sliders, "Timeline settings", onSettings)
        } else {
            TextAction("Cancel", onCancel)
        }
    }
}

/** Current time, ticking on each minute boundary so the now line and past states stay current. */
@Composable
private fun rememberNow() = produceState(Clock.System.now()) {
    while (true) {
        val current = Clock.System.now()
        value = current
        delay(60_000 - current.toEpochMilliseconds() % 60_000)
    }
}
