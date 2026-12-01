package com.deddyrumapea.scheduler.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class TimeScaleTest {

    @Test
    fun eachScaleOffersItsOwnSnapStepsEndingWithOff() {
        assertEquals(
            expected = listOf(5.minutes, 15.minutes, 30.minutes, 1.hours, null),
            actual = TimeScale.Hour.snapOptions,
        )
        assertEquals(
            expected = listOf(1.hours, 6.hours, 12.hours, 1.days, null),
            actual = TimeScale.Day.snapOptions,
        )
        assertEquals(
            expected = listOf(1.days, 7.days, null),
            actual = TimeScale.Week.snapOptions,
        )
    }

    @Test
    fun theDefaultSnapIsOneOfTheScaleOptions() {
        TimeScale.entries.forEach { scale ->
            assertTrue(
                actual = scale.defaultSnap in scale.snapOptions,
                message = "${scale.label} default snap ${scale.defaultSnap} is offered",
            )
        }
    }

    @Test
    fun everySnapStepFitsWholeInOneUnit() {
        TimeScale.entries.forEach { scale ->
            scale.snapOptions.filterNotNull().forEach { step ->
                assertTrue(
                    actual = step <= scale.unit && scale.unit.inWholeMinutes % step.inWholeMinutes == 0L,
                    message = "${scale.label} snap $step divides ${scale.unit}",
                )
            }
        }
    }

    @Test
    fun defaultZoomIsInsideTheAllowedWidths() {
        TimeScale.entries.forEach { scale ->
            assertTrue(
                actual = scale.defaultUnitWidthDp in TimelineConfig.MinUnitWidthDp..TimelineConfig.MaxUnitWidthDp,
                message = "${scale.label} default zoom ${scale.defaultUnitWidthDp}",
            )
        }
    }

    @Test
    fun unitsAndMinorTicksMatchTheCalendar() {
        assertEquals(
            expected = listOf(1.hours, 1.days, 7.days),
            actual = TimeScale.entries.map { it.unit },
        )
        assertEquals(
            expected = listOf(4, 4, 7),
            actual = TimeScale.entries.map { it.minorTicks },
        )
    }
}
