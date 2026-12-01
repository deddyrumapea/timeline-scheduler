package com.deddyrumapea.scheduler.presentation.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.deddyrumapea.scheduler.domain.model.TaskHue

@Immutable
data class SchedulerColors(
    val bg: Color,
    val surface: Color,
    val sunken: Color,
    val line: Color,
    val lineSoft: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentInk: Color,
    val now: Color,
    val onNow: Color,
    val danger: Color,
    val scrim: Color,
    val onSolid: Color,
    val shadow: Color,
    private val hues: Map<TaskHue, HueColors>,
    val isDark: Boolean,
) {
    fun hue(hue: TaskHue): HueColors = hues.getValue(key = hue)
}
