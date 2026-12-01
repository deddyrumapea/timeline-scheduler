package com.deddyrumapea.scheduler.presentation.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.presentation.scheduler.AccessibilityNudge
import kotlin.time.Instant

class TaskActions(
    val onSelect: (String?) -> Unit,
    val onEdit: (String) -> Unit,
    val onDuplicate: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onCycleHue: (String) -> Unit,
    val onNudge: (String, AccessibilityNudge) -> Unit,
    val onStartBarDrag: (mode: DragMode, task: Task, downViewportX: Float) -> Unit,
    val onStartDrawOnEmptyGrid: (timeUnderFinger: Instant, rowUnderFinger: Int, downViewportX: Float) -> Unit,
    val onDragBy: (dxPx: Float) -> Unit,
    val onAutoScrolled: (dxPx: Float) -> Unit,
    val onEndDrag: () -> DragOutcome,
    val onCancelDrag: () -> Unit,
)
