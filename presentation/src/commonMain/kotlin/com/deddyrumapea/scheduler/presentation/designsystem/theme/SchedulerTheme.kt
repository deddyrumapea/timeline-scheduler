package com.deddyrumapea.scheduler.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

object SchedulerTheme {
    val colors: SchedulerColors @Composable get() = LocalColors.current
    val type: SchedulerType @Composable get() = LocalType.current
}

@Composable
fun SchedulerTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalType provides rememberSchedulerType(),
    ) {
        MaterialTheme(
            colorScheme = materialSchemeForBorrowedBottomSheet(
                colors = colors,
                dark = dark,
            ),
            content = content,
        )
    }
}

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf<SchedulerType> { error("SchedulerTheme not provided") }

private fun materialSchemeForBorrowedBottomSheet(
    colors: SchedulerColors,
    dark: Boolean,
): ColorScheme =
    if (dark) {
        darkColorScheme(
            primary = colors.accent,
            surface = colors.surface,
            background = colors.bg,
            onSurface = colors.ink,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            surface = colors.surface,
            background = colors.bg,
            onSurface = colors.ink,
        )
    }
