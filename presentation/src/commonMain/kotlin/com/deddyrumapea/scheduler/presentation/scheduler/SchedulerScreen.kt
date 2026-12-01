package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.common.defaultUnitWidth
import com.deddyrumapea.scheduler.presentation.common.unitWidth
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.settings.SettingsSheet
import com.deddyrumapea.scheduler.presentation.timeline.Timeline
import com.deddyrumapea.scheduler.presentation.timeline.TimelineState
import com.deddyrumapea.scheduler.presentation.timeline.rememberTimelineState
import com.deddyrumapea.scheduler.presentation.undo.UndoBar
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

private const val ZoomStep = 1.25f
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

    ScrollRowsClearOfOverlays(
        viewModel = viewModel,
        timeline = timeline,
        verticalScroll = verticalScroll,
        sheetHeightIncludingKeyboardPx = sheetHeightIncludingKeyboardPx,
    )

    LaunchedEffect(key1 = session?.snapStepsCrossed) {
        if ((session?.snapStepsCrossed ?: 0) > 0) {
            haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.SegmentFrequentTick)
        }
    }

    val actions = rememberTaskActions(
        viewModel = viewModel,
        timeline = timeline,
    )
    val sheetActions = rememberTaskSheetActions(viewModel = viewModel)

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

    FollowDraftHorizontally(
        viewModel = viewModel,
        timeline = timeline,
    )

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
            if (ui.runsInMemoryOnly) MemoryOnlyNotice()
            ScaleAndSnapToolbar(
                visible = mode !is ScreenMode.Editing,
                enabled = browseControlsEnabled,
                config = config,
                onTimeScale = viewModel::setTimeScale,
                onCycleSnap = viewModel::cycleSnap,
                onOpenSettings = viewModel::openSettings,
            )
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

        BottomControls(
            browseControlsEnabled = browseControlsEnabled,
            session = session,
            config = config,
            onZoomOut = { zoomTo(width = timeline.unitWidth / ZoomStep) },
            onResetZoom = { zoomTo(width = config.timeScale.defaultUnitWidth) },
            onZoomIn = { zoomTo(width = timeline.unitWidth * ZoomStep) },
            onNewTask = {
                viewModel.startCreate(around = timeline.timeAtViewport(viewportX = timeline.viewportWidth / 2f))
            },
            modifier = Modifier
                .align(alignment = Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        )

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

        SlidingTaskSheet(
            editor = editor,
            picker = ui.picker,
            showsTimeWheel = ui.pickersOfferTimeWheel,
            today = ui.today,
            zone = ui.timeZone,
            actions = sheetActions,
            onHeightIncludingKeyboardChanged = { sheetHeightIncludingKeyboardPx = it },
            modifier = Modifier.align(alignment = Alignment.BottomCenter),
        )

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
