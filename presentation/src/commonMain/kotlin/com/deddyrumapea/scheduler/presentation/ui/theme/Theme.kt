package com.deddyrumapea.scheduler.presentation.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import scheduler.presentation.generated.resources.Res
import scheduler.presentation.generated.resources.inter_medium
import scheduler.presentation.generated.resources.inter_regular
import scheduler.presentation.generated.resources.inter_semibold
import scheduler.presentation.generated.resources.jetbrainsmono_medium
import scheduler.presentation.generated.resources.jetbrainsmono_semibold
import scheduler.presentation.generated.resources.spacegrotesk_semibold

/** Type roles from the design's Typography board. Every time and number is mono so digits never jitter. */
@Immutable
data class SchedulerType(
    val display: TextStyle,
    val title: TextStyle,
    val action: TextStyle,
    val label: TextStyle,
    val labelStrong: TextStyle,
    val section: TextStyle,
    val barTitle: TextStyle,
    val caption: TextStyle,
    val overline: TextStyle,
    val value: TextStyle,
    val valueRegular: TextStyle,
    val time: TextStyle,
    val timeStrong: TextStyle,
)

private val CenteredLine = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

@Composable
private fun rememberSchedulerType(): SchedulerType {
    val inter = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    val grotesk = FontFamily(Font(Res.font.spacegrotesk_semibold, FontWeight.SemiBold))
    val mono = FontFamily(
        Font(Res.font.jetbrainsmono_medium, FontWeight.Medium),
        Font(Res.font.jetbrainsmono_semibold, FontWeight.SemiBold),
    )
    return remember(inter, grotesk, mono) {
        fun style(family: FontFamily, weight: FontWeight, size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
            fontFamily = family,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = line.sp,
            letterSpacing = tracking.em,
            lineHeightStyle = CenteredLine,
        )
        SchedulerType(
            display = style(grotesk, FontWeight.SemiBold, 28, 34, -0.02),
            title = style(grotesk, FontWeight.SemiBold, 20, 28, -0.01),
            action = style(inter, FontWeight.SemiBold, 16, 24),
            label = style(inter, FontWeight.Medium, 14, 20),
            labelStrong = style(inter, FontWeight.SemiBold, 14, 20),
            section = style(inter, FontWeight.SemiBold, 13, 18),
            barTitle = style(inter, FontWeight.SemiBold, 13, 18),
            caption = style(inter, FontWeight.Medium, 12, 16),
            overline = style(inter, FontWeight.SemiBold, 12, 16, 0.06),
            value = style(mono, FontWeight.SemiBold, 13, 18),
            valueRegular = style(mono, FontWeight.Medium, 13, 18),
            time = style(mono, FontWeight.Medium, 11, 14),
            timeStrong = style(mono, FontWeight.SemiBold, 11, 14),
        )
    }
}

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf<SchedulerType> { error("SchedulerTheme not provided") }

object SchedulerTheme {
    val colors: SchedulerColors @Composable get() = LocalColors.current
    val type: SchedulerType @Composable get() = LocalType.current
}

/** Follows the system light or dark setting. Material is only configured for the bits we borrow (sheet). */
@Composable
fun SchedulerTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(primary = colors.accent, surface = colors.surface, background = colors.bg, onSurface = colors.ink)
    } else {
        lightColorScheme(primary = colors.accent, surface = colors.surface, background = colors.bg, onSurface = colors.ink)
    }
    CompositionLocalProvider(LocalColors provides colors, LocalType provides rememberSchedulerType()) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** The three elevations of the design. Kept as named steps so nothing invents a fourth. */
enum class Elevation(val blur: Dp) { Low(1.5.dp), Floating(8.dp), Drag(18.dp) }

@Composable
fun Modifier.elevation(level: Elevation, shape: Shape = RoundedCornerShape(8.dp)): Modifier {
    val shadowColor = SchedulerTheme.colors.shadow
    return shadow(level.blur, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
}

object Radius {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 28.dp
}
