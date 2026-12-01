package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.rules.TimeMath
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.common.defaultUnitWidth
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.common.rowHeight
import com.deddyrumapea.scheduler.presentation.common.unitWidth
import com.deddyrumapea.scheduler.presentation.designsystem.IconButton
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.NewTaskButton
import com.deddyrumapea.scheduler.presentation.designsystem.SegmentedControl
import com.deddyrumapea.scheduler.presentation.designsystem.SnapChip
import com.deddyrumapea.scheduler.presentation.designsystem.TextAction
import com.deddyrumapea.scheduler.presentation.designsystem.Toast
import com.deddyrumapea.scheduler.presentation.designsystem.UndoBar
import com.deddyrumapea.scheduler.presentation.designsystem.ZoomPill
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.settings.SettingsSheet
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskSheet
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskSheetActions
import com.deddyrumapea.scheduler.presentation.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.timeline.DragSession
import com.deddyrumapea.scheduler.presentation.timeline.TaskActions
import com.deddyrumapea.scheduler.presentation.timeline.Timeline
import com.deddyrumapea.scheduler.presentation.timeline.TimelineState
import com.deddyrumapea.scheduler.presentation.timeline.rememberTimelineState
import kotlin.time.Duration
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

private const val ZoomStep = 1.25f
private const val DraftFollowAnchor = 0.3f
private val RevealMargin = 16.dp
private val ZoomPillAndNewTaskButtonHeight = 104.dp
private val TimelineBottomPadding = 120.dp
private val SheetClearance = 24.dp

@Composable
fun SchedulerScreen(viewModel: SchedulerViewModel) {
    val ui = viewModel.uiState
    val isWaitingForSavedSchedule = !ui.hasLoadedSchedule
    if (isWaitingForSavedSchedule) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color = SchedulerTheme.colors.bg),
        )
        return
    }
    val config = ui.config
    val colors = SchedulerTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val timeline = rememberTimelineState(
        range = ui.range,
        config = config,
    )
    FollowConfigGeometryKeepingCenterTime(
        timeline = timeline,
        config = config,
    )

    val session = ui.session
    val mode = ui.mode
    val browseControlsEnabled = ui.browseControlsEnabled
    val now = ui.now
    val editor = ui.editor
    val verticalScroll = rememberScrollState()
    var sheetHeightIncludingKeyboardPx by remember { mutableIntStateOf(value = 0) }
    val density = LocalDensity.current

    suspend fun scrollRowClearOfBottom(
        index: Int,
        coveredBottomPx: Float,
    ) {
        if (index < 0) return
        awaitContentResize()
        val rowPx = with(density) { viewModel.uiState.config.rowHeight.toPx() }
        val marginPx = with(density) { RevealMargin.toPx() }
        val rowTop = index * rowPx
        val rowBottom = rowTop + rowPx
        val visibleHeight = timeline.viewportHeight - coveredBottomPx
        val scroll = verticalScroll.value
        val target = when {
            rowBottom > scroll + visibleHeight - marginPx -> rowBottom - visibleHeight + marginPx
            rowTop < scroll -> rowTop - marginPx
            else -> return
        }
        verticalScroll.animateScrollTo(value = target.toInt().coerceAtLeast(0))
    }

    LaunchedEffect(key1 = ui.reveal) {
        val request = ui.reveal ?: return@LaunchedEffect
        scrollRowClearOfBottom(
            index = viewModel.uiState.tasks.indexOfFirst { it.id == request.taskId },
            coveredBottomPx = with(density) { ZoomPillAndNewTaskButtonHeight.toPx() },
        )
        viewModel.onRevealHandled(request = request)
    }

    LaunchedEffect(key1 = session?.snapStepsCrossed) {
        if ((session?.snapStepsCrossed ?: 0) > 0) {
            haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.SegmentFrequentTick)
        }
    }

    val actions = remember(
        key1 = viewModel,
        key2 = timeline,
    ) {
        TaskActions(
            onSelect = viewModel::select,
            onEdit = viewModel::startEdit,
            onDuplicate = {
                viewModel.duplicate(id = it)
                haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
            },
            onDelete = {
                if (viewModel.delete(id = it)) {
                    haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
                }
            },
            onCycleHue = viewModel::cycleHue,
            onNudge = viewModel::nudge,
            onStartBarDrag = viewModel::startDrag,
            onStartDrawOnEmptyGrid = viewModel::startDraw,
            onDragBy = {
                viewModel.dragBy(
                    dxPx = it,
                    pxPerMs = timeline.pxPerMs,
                )
            },
            onAutoScrolled = {
                viewModel.autoScrolled(
                    dxPx = it,
                    pxPerMs = timeline.pxPerMs,
                )
            },
            onEndDrag = viewModel::endDrag,
            onCancelDrag = viewModel::cancelDrag,
        )
    }
    val sheetActions = remember(key1 = viewModel) {
        TaskSheetActions(
            onTitle = viewModel::setTitle,
            onTitleFocus = viewModel::onTitleFocusChanged,
            onKeyboardVisibilityChange = viewModel::onKeyboardChanged,
            onTogglePicker = viewModel::togglePicker,
            onToggleCalendar = viewModel::toggleCalendar,
            onShowMonth = viewModel::showMonth,
            onPickDate = viewModel::pickDate,
            onPickTime = viewModel::pickTime,
            onHue = viewModel::setHue,
            onSubmit = {
                if (viewModel.submitEditor()) {
                    haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
                }
            },
            onCancel = viewModel::cancelEditor,
            onDelete = {
                viewModel.uiState.editor?.let {
                    if (viewModel.delete(id = it.draft.id)) {
                        haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
                    }
                }
            },
        )
    }

    val hasLayerToStepOutOf = mode != ScreenMode.Idle
    NavigationBackHandler(
        state = rememberNavigationEventState(
            currentInfo = NavigationEventInfo.None,
            backInfo = emptyList(),
            forwardInfo = emptyList(),
        ),
        isBackEnabled = hasLayerToStepOutOf,
        onBackCompleted = viewModel::stepBack,
    )

    LaunchedEffect(
        key1 = editor?.draft?.id,
        key2 = sheetHeightIncludingKeyboardPx,
        key3 = config.rowHeight,
    ) {
        val openEditor = viewModel.uiState.editor ?: return@LaunchedEffect
        scrollRowClearOfBottom(
            index = viewModel.uiState.tasksWithLiveDraft.indexOfFirst { it.id == openEditor.draft.id },
            coveredBottomPx = sheetHeightIncludingKeyboardPx.toFloat(),
        )
    }

    LaunchedEffect(
        key1 = editor?.draft?.start,
        key2 = editor?.draft?.end,
    ) {
        val draft = viewModel.uiState.editor?.draft ?: return@LaunchedEffect
        val draftLeft = timeline.timeToContentX(time = draft.start) - timeline.scrollX
        val draftRight = timeline.timeToContentX(time = draft.end) - timeline.scrollX
        val draftOffscreen = draftRight < 0f || draftLeft > timeline.viewportWidth
        if (draftOffscreen) {
            timeline.animateTimeToViewportFraction(
                time = draft.start,
                viewportFraction = DraftFollowAnchor,
            )
        }
    }

    fun zoomTo(width: Dp) {
        timeline.setGeometryAroundFocalX(
            scale = timeline.scale,
            unitWidth = width,
            focalX = timeline.viewportWidth / 2f,
        )
        viewModel.setUnitWidth(width = timeline.unitWidth)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color = colors.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    insets = WindowInsets.safeDrawing.only(sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
        ) {
            AppBar(
                overline = TimeFormat.appBarOverline(date = now.toLocalDateTime(timeZone = ui.timeZone).date),
                mode = mode,
                onSettings = viewModel::openSettings,
                onCancel = viewModel::stepBack,
            )
            if (ui.runsInMemoryOnly) {
                BasicText(
                    text = "Couldn't open your saved tasks. Changes in this session won't be saved.",
                    style = SchedulerTheme.type.caption.copy(color = colors.danger),
                    modifier = Modifier
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = 12.dp,
                        )
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            AnimatedVisibility(
                visible = mode !is ScreenMode.Editing,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Row(
                    modifier = Modifier
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = 16.dp,
                        )
                        .alpha(alpha = if (browseControlsEnabled) 1f else 0.4f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                ) {
                    SegmentedControl(
                        options = TimeScale.entries,
                        selected = config.timeScale,
                        label = { it.label },
                        onSelect = viewModel::setTimeScale,
                        enabled = browseControlsEnabled,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    SnapChip(
                        label = TimeFormat.snapChip(step = config.snap),
                        onCycle = viewModel::cycleSnap,
                        onOpenSettings = viewModel::openSettings,
                        enabled = browseControlsEnabled,
                        modifier = Modifier,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height = 1.dp)
                    .background(color = colors.line),
            )
            Timeline(
                state = timeline,
                session = session,
                tasks = ui.tasksWithLiveDraft,
                config = config,
                selectedId = ui.selectedId,
                now = now,
                zone = ui.timeZone,
                verticalScroll = verticalScroll,
                bottomPadding = if (editor != null) {
                    maxOf(TimelineBottomPadding, with(density) { sheetHeightIncludingKeyboardPx.toDp() } + SheetClearance)
                } else {
                    TimelineBottomPadding
                },
                actions = actions,
                draft = editor?.draft,
                draftIsNew = editor?.isNew == true,
                exiting = ui.undoableDeletion,
                onPinchZoom = viewModel::setUnitWidth,
                onJumpToNow = {
                    scope.launch {
                        timeline.animateTimeToViewportFraction(
                            time = now,
                            viewportFraction = TimelineState.NowViewportFraction,
                        )
                    }
                },
                modifier = Modifier
                    .weight(weight = 1f)
                    .fillMaxWidth(),
            )
        }

        Box(
            modifier = Modifier
                .align(alignment = Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            AnimatedVisibility(
                visible = browseControlsEnabled,
                enter = fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = fadeOut(animationSpec = tween(durationMillis = 120)),
                modifier = Modifier
                    .align(alignment = Alignment.BottomStart)
                    .padding(
                        start = 20.dp,
                        bottom = 28.dp,
                    ),
            ) {
                ZoomPill(
                    percent = config.zoomPercent,
                    onZoomOut = { zoomTo(width = timeline.unitWidth / ZoomStep) },
                    onReset = { zoomTo(width = config.timeScale.defaultUnitWidth) },
                    onZoomIn = { zoomTo(width = timeline.unitWidth * ZoomStep) },
                    modifier = Modifier,
                )
            }
            AnimatedVisibility(
                visible = browseControlsEnabled,
                enter = fadeIn(animationSpec = tween(durationMillis = 180)) + scaleIn(initialScale = 0.8f),
                exit = fadeOut(animationSpec = tween(durationMillis = 120)) + scaleOut(targetScale = 0.8f),
                modifier = Modifier
                    .align(alignment = Alignment.BottomEnd)
                    .padding(
                        end = 20.dp,
                        bottom = 24.dp,
                    ),
            ) {
                NewTaskButton(
                    onClick = {
                        viewModel.startCreate(around = timeline.timeAtViewport(viewportX = timeline.viewportWidth / 2f))
                    },
                    modifier = Modifier,
                )
            }
            AnimatedVisibility(
                visible = !browseControlsEnabled,
                enter = fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = fadeOut(animationSpec = tween(durationMillis = 150)),
                modifier = Modifier
                    .align(alignment = Alignment.BottomCenter)
                    .padding(bottom = 28.dp),
            ) {
                val dragSession = session
                if (dragSession != null) {
                    Toast(
                        text = dragToastText(
                            session = dragSession,
                            snap = config.snap,
                        ),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }

        UndoBar(
            deleted = ui.undoableDeletion,
            onUndo = viewModel::undoDelete,
            modifier = Modifier
                .align(alignment = Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 96.dp,
                ),
        )

        val lastEditor = rememberUntilExitFinishes(value = editor)
        AnimatedVisibility(
            visible = editor != null,
            enter = slideInVertically(animationSpec = tween(durationMillis = 280)) { it } +
                fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = slideOutVertically(animationSpec = tween(durationMillis = 200)) { it } +
                fadeOut(animationSpec = tween(durationMillis = 200)),
            modifier = Modifier.align(alignment = Alignment.BottomCenter),
        ) {
            lastEditor?.let { shownEditor ->
                TaskSheet(
                    editor = shownEditor,
                    picker = if (editor != null) ui.picker else null,
                    showsTimeWheel = ui.pickersOfferTimeWheel,
                    today = ui.today,
                    zone = ui.timeZone,
                    open = editor != null,
                    actions = sheetActions,
                    modifier = Modifier.onSizeChanged { sheetHeightIncludingKeyboardPx = it.height },
                )
            }
        }

        if (ui.showSettings) {
            SettingsSheet(
                config = config,
                onTimeScale = viewModel::setTimeScale,
                onUnitWidth = ::zoomTo,
                onSnap = viewModel::setSnap,
                onRowHeight = viewModel::setRowHeight,
                onReset = viewModel::resetConfig,
                onDismiss = viewModel::closeSettings,
            )
        }
    }
}

@Composable
private fun FollowConfigGeometryKeepingCenterTime(
    timeline: TimelineState,
    config: TimelineConfig,
) {
    LaunchedEffect(
        key1 = config.timeScale,
        key2 = config.unitWidth,
    ) {
        val viewportCenterX = timeline.viewportWidth / 2f
        timeline.setGeometryAroundFocalX(
            scale = config.timeScale,
            unitWidth = config.unitWidth,
            focalX = viewportCenterX,
        )
    }
}

private suspend fun awaitContentResize() {
    withFrameNanos { }
}

private fun isEditingExistingTask(editor: TaskEditor): Boolean = !editor.isNew

private fun dragToastText(
    session: DragSession,
    snap: Duration?,
): String = when {
    session.isPinnedAtMinimumLength -> "Minimum length ${TimeFormat.snapToastLabel(step = TimeMath.minDuration(step = snap))}"
    snap == null -> "Snap off, free drag"
    else -> "Snapping to ${TimeFormat.snapToastLabel(step = snap)}"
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 20.dp,
                end = 12.dp,
                top = 24.dp,
                bottom = 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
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
            BasicText(
                text = eyebrow.uppercase(),
                style = type.overline.copy(color = eyebrowColor),
            )
            BasicText(
                text = title,
                style = type.display.copy(color = colors.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .semantics { heading() },
            )
        }
        when (mode) {
            ScreenMode.Idle, is ScreenMode.Selected -> IconButton(
                icon = Icons.Sliders,
                description = "Timeline settings",
                onClick = onSettings,
                modifier = Modifier,
            )
            is ScreenMode.Dragging -> TextAction(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier,
                emphasis = false,
            )
            is ScreenMode.Editing -> if (isEditingExistingTask(editor = mode.editor)) {
                TextAction(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier,
                    emphasis = false,
                )
            }
        }
    }
}
