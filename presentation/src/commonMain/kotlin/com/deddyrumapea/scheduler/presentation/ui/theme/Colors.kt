package com.deddyrumapea.scheduler.presentation.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.deddyrumapea.scheduler.domain.model.TaskHue

/** Tint (rest), foreground (text on tint) and solid (selected or lifted) for one task hue. */
@Immutable
data class HueColors(
    val bg: Color,
    val fg: Color,
    val solid: Color,
)

/** Names follow the design's `tokens.css`. */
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

val LightColors = SchedulerColors(
    bg = Color(color = 0xFFF4F5F7),
    surface = Color(color = 0xFFFFFFFF),
    sunken = Color(color = 0xFFECEEF2),
    line = Color(color = 0xFFDFE2E8),
    lineSoft = Color(color = 0xFFEEF0F4),
    ink = Color(color = 0xFF14171F),
    ink2 = Color(color = 0xFF4A5162),
    ink3 = Color(color = 0xFF636B7D),
    accent = Color(color = 0xFF3B5BDB),
    onAccent = Color(color = 0xFFFFFFFF),
    accentSoft = Color(color = 0xFFE7ECFD),
    accentInk = Color(color = 0xFF2B3FA8),
    now = Color(color = 0xFFD9480F),
    onNow = Color(color = 0xFFFFFFFF),
    danger = Color(color = 0xFFC92A2A),
    scrim = Color(color = 0x6B14171F),
    onSolid = Color(color = 0xFFFFFFFF),
    shadow = Color(color = 0xFF14171F),
    hues = mapOf(
        TaskHue.Indigo to HueColors(
            bg = Color(color = 0xFFE3E8FD),
            fg = Color(color = 0xFF2B3FA8),
            solid = Color(color = 0xFF3B5BDB),
        ),
        TaskHue.Teal to HueColors(
            bg = Color(color = 0xFFD5F2EC),
            fg = Color(color = 0xFF0B5E53),
            solid = Color(color = 0xFF0C7A6B),
        ),
        TaskHue.Amber to HueColors(
            bg = Color(color = 0xFFFCEBC5),
            fg = Color(color = 0xFF7A4A00),
            solid = Color(color = 0xFFA15C00),
        ),
        TaskHue.Rose to HueColors(
            bg = Color(color = 0xFFFCE1E8),
            fg = Color(color = 0xFF9C1F4A),
            solid = Color(color = 0xFFC2255C),
        ),
        TaskHue.Violet to HueColors(
            bg = Color(color = 0xFFEDE4FD),
            fg = Color(color = 0xFF5B2DA8),
            solid = Color(color = 0xFF7440D6),
        ),
        TaskHue.Slate to HueColors(
            bg = Color(color = 0xFFE4E7EC),
            fg = Color(color = 0xFF3A4252),
            solid = Color(color = 0xFF4A5162),
        ),
    ),
    isDark = false,
)

val DarkColors = SchedulerColors(
    bg = Color(color = 0xFF0D0F14),
    surface = Color(color = 0xFF151821),
    sunken = Color(color = 0xFF1C202B),
    line = Color(color = 0xFF2A3040),
    lineSoft = Color(color = 0xFF1E222D),
    ink = Color(color = 0xFFF1F3F7),
    ink2 = Color(color = 0xFFB4BACB),
    ink3 = Color(color = 0xFF8E96AA),
    accent = Color(color = 0xFF7C93F5),
    onAccent = Color(color = 0xFF0D0F14),
    accentSoft = Color(color = 0xFF1E2748),
    accentInk = Color(color = 0xFFB4C2FF),
    now = Color(color = 0xFFFF8A4C),
    onNow = Color(color = 0xFF0D0F14),
    danger = Color(color = 0xFFFF8787),
    scrim = Color(color = 0x99000000),
    onSolid = Color(color = 0xFF0D0F14),
    shadow = Color(color = 0xFF000000),
    hues = mapOf(
        TaskHue.Indigo to HueColors(
            bg = Color(color = 0xFF202B57),
            fg = Color(color = 0xFFB4C2FF),
            solid = Color(color = 0xFF7C93F5),
        ),
        TaskHue.Teal to HueColors(
            bg = Color(color = 0xFF0F3A35),
            fg = Color(color = 0xFF7FE0CF),
            solid = Color(color = 0xFF3CC2AD),
        ),
        TaskHue.Amber to HueColors(
            bg = Color(color = 0xFF40300B),
            fg = Color(color = 0xFFF5CF7A),
            solid = Color(color = 0xFFE0A93A),
        ),
        TaskHue.Rose to HueColors(
            bg = Color(color = 0xFF47182A),
            fg = Color(color = 0xFFFFA8C2),
            solid = Color(color = 0xFFF06595),
        ),
        TaskHue.Violet to HueColors(
            bg = Color(color = 0xFF2E2152),
            fg = Color(color = 0xFFCDB5FF),
            solid = Color(color = 0xFFA383F0),
        ),
        TaskHue.Slate to HueColors(
            bg = Color(color = 0xFF272C38),
            fg = Color(color = 0xFFC3C9D6),
            solid = Color(color = 0xFF8E96AA),
        ),
    ),
    isDark = true,
)
