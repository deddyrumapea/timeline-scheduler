package com.deddyrumapea.scheduler.presentation.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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

@Composable
internal fun rememberSchedulerType(): SchedulerType {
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

private val CenteredLine = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)
