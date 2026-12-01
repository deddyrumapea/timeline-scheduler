package com.deddyrumapea.scheduler.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class TimelineConfigTest {

    @Test
    fun eachScaleDefaultsToItsOwnZoomAndSnapWithRegularRows() {
        TimeScale.entries.forEach { scale ->
            assertEquals(
                expected = TimelineConfig(
                    timeScale = scale,
                    unitWidthDp = scale.defaultUnitWidthDp,
                    snap = scale.defaultSnap,
                    rowHeightDp = TimelineConfig.RowHeightRegularDp,
                ),
                actual = TimelineConfig.defaultFor(scale = scale),
            )
        }
        assertEquals(
            expected = TimelineConfig.defaultFor(scale = TimeScale.Hour),
            actual = TimelineConfig.Default,
        )
    }

    @Test
    fun switchingScaleResetsZoomAndSnapButKeepsTheRowHeight() {
        val customized = TimelineConfig.Default
            .withUnitWidth(widthDp = 200f)
            .withSnap(step = 5.minutes)
            .withRowHeight(heightDp = TimelineConfig.RowHeightRoomyDp)
        val week = customized.withTimeScale(scale = TimeScale.Week)
        assertEquals(
            expected = TimelineConfig.defaultFor(scale = TimeScale.Week).copy(rowHeightDp = TimelineConfig.RowHeightRoomyDp),
            actual = week,
        )
    }

    @Test
    fun switchingToTheSameScaleKeepsEverything() {
        val customized = TimelineConfig.Default
            .withUnitWidth(widthDp = 200f)
            .withSnap(step = 5.minutes)
        assertSame(
            expected = customized,
            actual = customized.withTimeScale(scale = TimeScale.Hour),
        )
    }

    @Test
    fun zoomIsClampedToTheAllowedWidths() {
        val config = TimelineConfig.Default
        assertEquals(
            expected = TimelineConfig.MinUnitWidthDp,
            actual = config.withUnitWidth(widthDp = 1f).unitWidthDp,
        )
        assertEquals(
            expected = TimelineConfig.MinUnitWidthDp,
            actual = config.withUnitWidth(widthDp = -50f).unitWidthDp,
        )
        assertEquals(
            expected = TimelineConfig.MaxUnitWidthDp,
            actual = config.withUnitWidth(widthDp = 10_000f).unitWidthDp,
        )
        assertEquals(
            expected = 100f,
            actual = config.withUnitWidth(widthDp = 100f).unitWidthDp,
        )
    }

    @Test
    fun rowHeightIsClampedBetweenCompactAndRoomy() {
        val config = TimelineConfig.Default
        assertEquals(
            expected = TimelineConfig.RowHeightCompactDp,
            actual = config.withRowHeight(heightDp = 10f).rowHeightDp,
        )
        assertEquals(
            expected = TimelineConfig.RowHeightRoomyDp,
            actual = config.withRowHeight(heightDp = 500f).rowHeightDp,
        )
        assertEquals(
            expected = 64f,
            actual = config.withRowHeight(heightDp = 64f).rowHeightDp,
        )
    }

    @Test
    fun nextSnapWalksTheScaleOptionsAndWrapsFromOffToTheFirst() {
        var config = TimelineConfig.defaultFor(scale = TimeScale.Day).withSnap(step = 1.hours)
        val visited = buildList {
            repeat(TimeScale.Day.snapOptions.size) {
                val next = config.nextSnap()
                add(next)
                config = config.withSnap(step = next)
            }
        }
        assertEquals(
            expected = listOf(6.hours, 12.hours, 1.days, null, 1.hours),
            actual = visited,
        )
    }

    @Test
    fun nextSnapFromAStepTheScaleDoesNotOfferStartsAtTheFirstOption() {
        val config = TimelineConfig.defaultFor(scale = TimeScale.Week).withSnap(step = 15.minutes)
        assertEquals(
            expected = 1.days,
            actual = config.nextSnap(),
        )
    }

    @Test
    fun zoomPercentIsRelativeToTheScaleDefaultAndRoundsToNearest() {
        assertEquals(
            expected = 100,
            actual = TimelineConfig.defaultFor(scale = TimeScale.Week).zoomPercent,
        )
        assertEquals(
            expected = 200,
            actual = TimelineConfig.defaultFor(scale = TimeScale.Day).withUnitWidth(widthDp = 192f).zoomPercent,
        )
        assertEquals(
            expected = 33,
            actual = TimelineConfig.Default.withUnitWidth(widthDp = TimelineConfig.MinUnitWidthDp).zoomPercent,
        )
        assertEquals(
            expected = 139,
            actual = TimelineConfig.Default.withUnitWidth(widthDp = 100f).zoomPercent,
        )
    }
}
