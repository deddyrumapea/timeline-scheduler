package com.deddyrumapea.scheduler.presentation.ui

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import com.deddyrumapea.scheduler.presentation.state.DeletedTask
import com.deddyrumapea.scheduler.presentation.ui.components.UndoBar
import com.deddyrumapea.scheduler.presentation.ui.timeline.TaskActions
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
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.presentation.state.SchedulerViewModel
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import com.deddyrumapea.scheduler.presentation.ui.components.IconButton
import com.deddyrumapea.scheduler.presentation.ui.components.Icons
import com.deddyrumapea.scheduler.presentation.ui.components.NewTaskButton
import com.deddyrumapea.scheduler.presentation.ui.components.SegmentedControl
import com.deddyrumapea.scheduler.presentation.ui.components.SnapChip
import com.deddyrumapea.scheduler.presentation.ui.components.TextAction
import com.deddyrumapea.scheduler.presentation.ui.components.Toast
import com.deddyrumapea.scheduler.presentation.ui.components.ZoomPill
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.timeline.DragController
import com.deddyrumapea.scheduler.presentation.ui.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.ui.timeline.DragSession
import com.deddyrumapea.scheduler.presentation.ui.timeline.Timeline
import com.deddyrumapea.scheduler.presentation.ui.timeline.rememberTimelineState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val ZoomStep = 1.25f

@Composable
fun SchedulerScreen(viewModel: SchedulerViewModel) {
    val ui = viewModel.uiState
    // Reading the saved schedule takes a few milliseconds. Wait for it rather than laying out a
    // timeline whose range and zoom would change under it a frame later.
    if (!ui.loaded) {
        Box(Modifier.fillMaxSize().background(SchedulerTheme.colors.bg))
        return
    }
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
    val mode = screenMode(ui.mode, session)
    // Browsing: nothing in flight and no sheet. The floating buttons and the toolbar are live.
    val browsing = mode is ScreenMode.Idle || mode is ScreenMode.Selected
    val now by rememberNow()
    val verticalScroll = rememberScrollState()
    var showSettings by remember { mutableStateOf(false) }
    val editor = ui.editor
    var deleted by remember { mutableStateOf<DeletedTask?>(null) }
    var sheetHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    // Scrolls rows so [index] sits clear of whatever covers the bottom of the timeline.
    suspend fun revealRow(index: Int, coveredBottom: Float) {
        if (index < 0) return
        withFrameNanos { } // let the content resize first
        val rowPx = with(density) { viewModel.uiState.config.rowHeight.toPx() }
        val margin = with(density) { 16.dp.toPx() }
        val top = index * rowPx
        val bottom = top + rowPx
        val visibleH = timeline.viewportHeight - coveredBottom
        val scroll = verticalScroll.value
        val target = when {
            bottom > scroll + visibleH - margin -> bottom - visibleH + margin
            top < scroll -> top - margin
            else -> return
        }
        verticalScroll.animateScrollTo(target.toInt().coerceAtLeast(0))
    }

    /** After Add or Duplicate: show the selected row above the zoom pill and + button. */
    fun revealSelected() {
        scope.launch {
            val ui = viewModel.uiState
            revealRow(ui.tasks.indexOfFirst { it.id == ui.selectedId }, with(density) { 104.dp.toPx() })
        }
    }

    fun delete(id: String) {
        viewModel.delete(id)?.let {
            deleted = it
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        }
    }

    val actions = remember(viewModel) {
        TaskActions(
            onSelect = viewModel::select,
            onCommit = viewModel::commitTask,
            onEdit = viewModel::startEdit,
            onDuplicate = {
                viewModel.duplicate(it)
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                revealSelected()
            },
            onDelete = ::delete,
            onCycleHue = viewModel::cycleHue,
            onDrawn = { start, end, row -> viewModel.startCreateDrawn(start, end, row) },
        )
    }

    // System back steps out of one layer at a time: a drag in flight, then the task sheet (same as
    // Cancel), then the selection. Only with nothing open does back leave the app. The keyboard and
    // the settings sheet handle back themselves before this sees it.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = mode != ScreenMode.Idle,
        onBackCompleted = { stepBack(screenMode(viewModel.uiState.mode, drag.session), drag, viewModel) },
    )

    // A drag can't continue under the sheet: opening it ends any drag still in flight.
    LaunchedEffect(mode is ScreenMode.Editing) {
        if (mode is ScreenMode.Editing) drag.cancel()
    }

    // Keep the draft's row visible above the sheet (and the keyboard, which grows the sheet).
    LaunchedEffect(editor?.draft?.id, sheetHeight, config.rowHeight) {
        val e = viewModel.uiState.editor ?: return@LaunchedEffect
        revealRow(viewModel.uiState.visibleTasks.indexOfFirst { it.id == e.draft.id }, sheetHeight.toFloat())
    }

    // Follow the draft sideways when the sheet's pickers move it out of view, to another day say.
    LaunchedEffect(editor?.draft?.start, editor?.draft?.end) {
        val d = viewModel.uiState.editor?.draft ?: return@LaunchedEffect
        val left = timeline.timeToX(d.start) - timeline.scrollX
        val right = timeline.timeToX(d.end) - timeline.scrollX
        if (right < 0f || left > timeline.viewportWidth) timeline.animateTo(d.start, anchor = 0.3f)
    }

    fun zoomTo(width: Dp) {
        timeline.setGeometry(timeline.scale, width)
        viewModel.setUnitWidth(timeline.unitWidth)
    }

    Box(Modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            AppBar(
                overline = TimeFormat.overline(now.toLocalDateTime(ui.timeZone).date),
                mode = mode,
                onSettings = { showSettings = true },
                onCancel = { stepBack(mode, drag, viewModel) },
            )
            if (ui.storageUnavailable) {
                BasicText(
                    "Couldn't open your saved tasks. Changes in this session won't be saved.",
                    style = SchedulerTheme.type.caption.copy(color = colors.danger),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            // The scale toolbar steps aside while a task is open, to give the timeline room.
            AnimatedVisibility(visible = mode !is ScreenMode.Editing, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                    .alpha(if (browsing) 1f else 0.4f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SegmentedControl(
                    options = TimeScale.entries,
                    selected = config.timeScale,
                    label = { it.label },
                    onSelect = viewModel::setTimeScale,
                    enabled = browsing,
                    modifier = Modifier.weight(1f),
                )
                SnapChip(
                    label = TimeFormat.snapChip(config.snap),
                    onCycle = viewModel::cycleSnap,
                    onOpenSettings = { showSettings = true },
                    enabled = browsing,
                )
            }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            Timeline(
                state = timeline,
                drag = drag,
                tasks = ui.visibleTasks,
                config = config,
                selectedId = ui.selectedId,
                now = now,
                zone = ui.timeZone,
                verticalScroll = verticalScroll,
                bottomPadding = if (editor != null) maxOf(120.dp, with(density) { sheetHeight.toDp() } + 24.dp) else 120.dp,
                actions = actions,
                draft = editor?.draft,
                draftIsNew = editor?.isNew == true,
                exiting = deleted,
                onPinchZoom = viewModel::setUnitWidth,
                onJumpToNow = { scope.launch { timeline.animateTo(now) } },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()) {
            AnimatedVisibility(
                visible = browsing,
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
                visible = browsing,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.8f),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.8f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 24.dp),
            ) {
                NewTaskButton(onClick = {
                    viewModel.startCreate(around = timeline.timeAtViewport(timeline.viewportWidth / 2f))
                })
            }
            AnimatedVisibility(
                visible = !browsing,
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

        UndoBar(
            deleted = deleted,
            onUndo = { d ->
                viewModel.restore(d)
                deleted = null
            },
            onTimeout = { deleted = null },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 96.dp),
        )

        // The task sheet. Remembers the last editor so it can slide out with its content.
        val lastEditor = rememberLastNonNull(editor)
        AnimatedVisibility(
            visible = editor != null,
            enter = slideInVertically(tween(280)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            lastEditor?.let { e ->
                TaskSheet(
                    editor = e,
                    open = editor != null,
                    config = config,
                    range = ui.range,
                    zone = ui.timeZone,
                    onTitle = { title -> viewModel.updateDraft { copy(title = title) } },
                    onTimes = { start, end -> viewModel.updateDraft { copy(start = start, end = end) } },
                    onHue = { hue -> viewModel.updateDraft { copy(hue = hue) } },
                    onSubmit = {
                        if (viewModel.submitEditor()) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            revealSelected()
                        }
                    },
                    onCancel = viewModel::cancelEditor,
                    onDelete = {
                        viewModel.cancelEditor()
                        delete(e.draft.id)
                    },
                    modifier = Modifier.onSizeChanged { sheetHeight = it.height },
                )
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

/**
 * Back and the app bar's Cancel step out of the current mode: a drag is dropped where it started,
 * the sheet is cancelled, a selection is cleared. Idle has nothing to step out of.
 */
private fun stepBack(mode: ScreenMode, drag: DragController, viewModel: SchedulerViewModel) {
    when (mode) {
        is ScreenMode.Dragging -> drag.cancel()
        is ScreenMode.Editing -> viewModel.cancelEditor()
        is ScreenMode.Selected -> viewModel.select(null)
        ScreenMode.Idle -> Unit
    }
}

@Composable
private fun AppBar(
    overline: String,
    mode: ScreenMode,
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
            val (eyebrow, eyebrowColor) = when (mode) {
                ScreenMode.Idle, is ScreenMode.Selected -> overline to colors.ink3
                is ScreenMode.Dragging -> when (mode.session.mode) {
                    DragMode.Move -> "Moving task"
                    DragMode.ResizeStart -> "Resizing start"
                    DragMode.ResizeEnd -> "Resizing end"
                    DragMode.Draw -> "New task"
                } to colors.accentInk
                is ScreenMode.Editing -> (if (mode.editor.isNew) "New task" else "Editing task") to colors.accentInk
            }
            val title = when (mode) {
                ScreenMode.Idle, is ScreenMode.Selected -> "Schedule"
                is ScreenMode.Dragging -> if (mode.session.mode == DragMode.Draw) "Untitled" else mode.session.original.title
                is ScreenMode.Editing -> mode.editor.draft.title.ifBlank { "Untitled" }
            }
            BasicText(eyebrow.uppercase(), style = type.overline.copy(color = eyebrowColor))
            BasicText(
                title,
                style = type.display.copy(color = colors.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp).semantics { heading() },
            )
        }
        when (mode) {
            ScreenMode.Idle, is ScreenMode.Selected -> IconButton(Icons.Sliders, "Timeline settings", onSettings)
            is ScreenMode.Dragging -> TextAction("Cancel", onCancel)
            // A new task cancels from its sheet; an edit also cancels here.
            is ScreenMode.Editing -> if (!mode.editor.isNew) TextAction("Cancel", onCancel)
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
