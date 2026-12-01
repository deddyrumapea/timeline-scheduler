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

private val CenteredLine = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

@Composable
private fun rememberSchedulerType(): SchedulerType {
    val inter = FontFamily(
        Font(
            resource = Res.font.inter_regular,
            weight = FontWeight.Normal,
        ),
        Font(
            resource = Res.font.inter_medium,
            weight = FontWeight.Medium,
        ),
        Font(
            resource = Res.font.inter_semibold,
            weight = FontWeight.SemiBold,
        ),
    )
    val grotesk = FontFamily(
        Font(
            resource = Res.font.spacegrotesk_semibold,
            weight = FontWeight.SemiBold,
        ),
    )
    val mono = FontFamily(
        Font(
            resource = Res.font.jetbrainsmono_medium,
            weight = FontWeight.Medium,
        ),
        Font(
            resource = Res.font.jetbrainsmono_semibold,
            weight = FontWeight.SemiBold,
        ),
    )
    return remember(
        key1 = inter,
        key2 = grotesk,
        key3 = mono,
    ) {
        fun style(
            family: FontFamily,
            weight: FontWeight,
            fontSizeSp: Int,
            lineHeightSp: Int,
            letterSpacingEm: Double,
        ) = TextStyle(
            fontFamily = family,
            fontWeight = weight,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp,
            letterSpacing = letterSpacingEm.em,
            lineHeightStyle = CenteredLine,
        )
        SchedulerType(
            display = style(
                family = grotesk,
                weight = FontWeight.SemiBold,
                fontSizeSp = 28,
                lineHeightSp = 34,
                letterSpacingEm = -0.02,
            ),
            title = style(
                family = grotesk,
                weight = FontWeight.SemiBold,
                fontSizeSp = 20,
                lineHeightSp = 28,
                letterSpacingEm = -0.01,
            ),
            action = style(
                family = inter,
                weight = FontWeight.SemiBold,
                fontSizeSp = 16,
                lineHeightSp = 24,
                letterSpacingEm = 0.0,
            ),
            label = style(
                family = inter,
                weight = FontWeight.Medium,
                fontSizeSp = 14,
                lineHeightSp = 20,
                letterSpacingEm = 0.0,
            ),
            labelStrong = style(
                family = inter,
                weight = FontWeight.SemiBold,
                fontSizeSp = 14,
                lineHeightSp = 20,
                letterSpacingEm = 0.0,
            ),
            section = style(
                family = inter,
                weight = FontWeight.SemiBold,
                fontSizeSp = 13,
                lineHeightSp = 18,
                letterSpacingEm = 0.0,
            ),
            barTitle = style(
                family = inter,
                weight = FontWeight.SemiBold,
                fontSizeSp = 13,
                lineHeightSp = 18,
                letterSpacingEm = 0.0,
            ),
            caption = style(
                family = inter,
                weight = FontWeight.Medium,
                fontSizeSp = 12,
                lineHeightSp = 16,
                letterSpacingEm = 0.0,
            ),
            overline = style(
                family = inter,
                weight = FontWeight.SemiBold,
                fontSizeSp = 12,
                lineHeightSp = 16,
                letterSpacingEm = 0.06,
            ),
            value = style(
                family = mono,
                weight = FontWeight.SemiBold,
                fontSizeSp = 13,
                lineHeightSp = 18,
                letterSpacingEm = 0.0,
            ),
            valueRegular = style(
                family = mono,
                weight = FontWeight.Medium,
                fontSizeSp = 13,
                lineHeightSp = 18,
                letterSpacingEm = 0.0,
            ),
            time = style(
                family = mono,
                weight = FontWeight.Medium,
                fontSizeSp = 11,
                lineHeightSp = 14,
                letterSpacingEm = 0.0,
            ),
            timeStrong = style(
                family = mono,
                weight = FontWeight.SemiBold,
                fontSizeSp = 11,
                lineHeightSp = 14,
                letterSpacingEm = 0.0,
            ),
        )
    }
}

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf<SchedulerType> { error("SchedulerTheme not provided") }

object SchedulerTheme {
    val colors: SchedulerColors @Composable get() = LocalColors.current
    val type: SchedulerType @Composable get() = LocalType.current
}

/** Material is only configured for the bits we borrow (sheet). */
@Composable
fun SchedulerTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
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
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalType provides rememberSchedulerType(),
    ) {
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
    }
}

/** The three elevations of the design. Kept as named steps so nothing invents a fourth. */
enum class Elevation(val blur: Dp) {
    Low(blur = 1.5.dp),
    Floating(blur = 8.dp),
    Drag(blur = 18.dp),
}

@Composable
fun Modifier.elevation(
    level: Elevation,
    shape: Shape,
): Modifier {
    val shadowColor = SchedulerTheme.colors.shadow
    return shadow(
        elevation = level.blur,
        shape = shape,
        clip = false,
        ambientColor = shadowColor,
        spotColor = shadowColor,
    )
}

object Radius {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 28.dp
}
