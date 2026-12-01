package com.deddyrumapea.scheduler.presentation.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.deddyrumapea.scheduler.domain.model.TaskHue

/** Tint (rest), foreground (text on tint) and solid (selected or lifted) for one task hue. */
@Immutable
data class HueColors(val bg: Color, val fg: Color, val solid: Color)

/** The Meridian color tokens. Names follow the design's `tokens.css`. */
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
    fun hue(hue: TaskHue): HueColors = hues.getValue(hue)
}

val LightColors = SchedulerColors(
    bg = Color(0xFFF4F5F7),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFECEEF2),
    line = Color(0xFFDFE2E8),
    lineSoft = Color(0xFFEEF0F4),
    ink = Color(0xFF14171F),
    ink2 = Color(0xFF4A5162),
    ink3 = Color(0xFF636B7D),
    accent = Color(0xFF3B5BDB),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFE7ECFD),
    accentInk = Color(0xFF2B3FA8),
    now = Color(0xFFD9480F),
    onNow = Color(0xFFFFFFFF),
    danger = Color(0xFFC92A2A),
    scrim = Color(0x6B14171F),
    onSolid = Color(0xFFFFFFFF),
    shadow = Color(0xFF14171F),
    hues = mapOf(
        TaskHue.Indigo to HueColors(Color(0xFFE3E8FD), Color(0xFF2B3FA8), Color(0xFF3B5BDB)),
        TaskHue.Teal to HueColors(Color(0xFFD5F2EC), Color(0xFF0B5E53), Color(0xFF0C7A6B)),
        TaskHue.Amber to HueColors(Color(0xFFFCEBC5), Color(0xFF7A4A00), Color(0xFFA15C00)),
        TaskHue.Rose to HueColors(Color(0xFFFCE1E8), Color(0xFF9C1F4A), Color(0xFFC2255C)),
        TaskHue.Violet to HueColors(Color(0xFFEDE4FD), Color(0xFF5B2DA8), Color(0xFF7440D6)),
        TaskHue.Slate to HueColors(Color(0xFFE4E7EC), Color(0xFF3A4252), Color(0xFF4A5162)),
    ),
    isDark = false,
)

val DarkColors = SchedulerColors(
    bg = Color(0xFF0D0F14),
    surface = Color(0xFF151821),
    sunken = Color(0xFF1C202B),
    line = Color(0xFF2A3040),
    lineSoft = Color(0xFF1E222D),
    ink = Color(0xFFF1F3F7),
    ink2 = Color(0xFFB4BACB),
    ink3 = Color(0xFF8E96AA),
    accent = Color(0xFF7C93F5),
    onAccent = Color(0xFF0D0F14),
    accentSoft = Color(0xFF1E2748),
    accentInk = Color(0xFFB4C2FF),
    now = Color(0xFFFF8A4C),
    onNow = Color(0xFF0D0F14),
    danger = Color(0xFFFF8787),
    scrim = Color(0x99000000),
    onSolid = Color(0xFF0D0F14),
    shadow = Color(0xFF000000),
    hues = mapOf(
        TaskHue.Indigo to HueColors(Color(0xFF202B57), Color(0xFFB4C2FF), Color(0xFF7C93F5)),
        TaskHue.Teal to HueColors(Color(0xFF0F3A35), Color(0xFF7FE0CF), Color(0xFF3CC2AD)),
        TaskHue.Amber to HueColors(Color(0xFF40300B), Color(0xFFF5CF7A), Color(0xFFE0A93A)),
        TaskHue.Rose to HueColors(Color(0xFF47182A), Color(0xFFFFA8C2), Color(0xFFF06595)),
        TaskHue.Violet to HueColors(Color(0xFF2E2152), Color(0xFFCDB5FF), Color(0xFFA383F0)),
        TaskHue.Slate to HueColors(Color(0xFF272C38), Color(0xFFC3C9D6), Color(0xFF8E96AA)),
    ),
    isDark = true,
)
