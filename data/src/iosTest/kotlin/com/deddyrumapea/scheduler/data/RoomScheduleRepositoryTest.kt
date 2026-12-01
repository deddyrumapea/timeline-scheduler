package com.deddyrumapea.scheduler.data

import androidx.room.Room
import com.deddyrumapea.scheduler.data.db.SchedulerDatabase
import com.deddyrumapea.scheduler.data.db.SettingsEntity
import com.deddyrumapea.scheduler.data.db.TaskEntity
import com.deddyrumapea.scheduler.data.db.buildWithBundledDriver
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class RoomScheduleRepositoryTest {

    private val fridayMorning = Instant.parse(input = "2026-11-27T10:40:00Z")
    private lateinit var database: SchedulerDatabase

    private class FixedClock(private val instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    @BeforeTest
    fun openEmptyDatabase() {
        database = Room.inMemoryDatabaseBuilder<SchedulerDatabase>().buildWithBundledDriver()
    }

    @AfterTest
    fun closeDatabase() = database.close()

    private fun repositoryAt(now: Instant) = RoomScheduleRepository(
        database = database,
        clock = FixedClock(instant = now),
        timeZone = TimeZone.UTC,
    )

    private fun task(
        id: String,
        startHour: Int,
        hue: TaskHue,
    ) = Task(
        id = id,
        title = "Task $id",
        start = fridayMorning + startHour.hours,
        end = fridayMorning + startHour.hours + 45.minutes,
        hue = hue,
    )

    private fun settings(
        timeScale: String,
        unitWidthDp: Float,
        snapMinutes: Long?,
        rowHeightDp: Float,
    ) = SettingsEntity(
        id = SettingsEntity.SINGLE_ROW_ID,
        timeScale = timeScale,
        unitWidthDp = unitWidthDp,
        snapMinutes = snapMinutes,
        rowHeightDp = rowHeightDp,
    )

    @Test
    fun theFirstLaunchSeedsTheSampleScheduleAndSavesIt() = runTest {
        val seeded = repositoryAt(now = fridayMorning).loadOrSeed()
        assertEquals(
            expected = FirstLaunchSampleData.tasksSurroundingNow(
                now = fridayMorning,
                zone = TimeZone.UTC,
            ),
            actual = seeded.tasks,
        )
        assertEquals(
            expected = TimelineConfig.Default,
            actual = seeded.config,
        )
        val dao = database.scheduleDao()
        assertNotNull(dao.settingsIfSavedBefore())
        assertEquals(
            expected = seeded.tasks.map { it.id },
            actual = dao.tasksInRowOrder().map { it.id },
        )
    }

    @Test
    fun aLaterLaunchLoadsTheSavedScheduleInsteadOfSeedingAgain() = runTest {
        val seeded = repositoryAt(now = fridayMorning).loadOrSeed()
        val nextWeek = repositoryAt(now = fridayMorning + 7.days).loadOrSeed()
        assertEquals(
            expected = seeded,
            actual = nextWeek,
        )
    }

    @Test
    fun anEmptiedScheduleStaysEmpty() = runTest {
        val repository = repositoryAt(now = fridayMorning)
        repository.loadOrSeed()
        repository.save(
            schedule = Schedule(
                tasks = emptyList(),
                config = TimelineConfig.Default,
            ),
        )
        assertTrue(repository.loadOrSeed().tasks.isEmpty())
    }

    @Test
    fun aSavedScheduleLoadsBackWithRowOrderHuesAndTimes() = runTest {
        val tasksInRowOrder = listOf(
            task(
                id = "z",
                startHour = 5,
                hue = TaskHue.Rose,
            ),
            task(
                id = "a",
                startHour = -30,
                hue = TaskHue.Slate,
            ),
            task(
                id = "m",
                startHour = 2,
                hue = TaskHue.Teal,
            ),
        ) + TaskHue.entries.mapIndexed { i, hue ->
            task(
                id = "hue$i",
                startHour = 10 - i,
                hue = hue,
            )
        }
        val config = TimelineConfig.defaultFor(scale = TimeScale.Day)
            .withUnitWidth(widthDp = 130.5f)
            .withSnap(step = 6.hours)
            .withRowHeight(heightDp = 64f)
        val schedule = Schedule(
            tasks = tasksInRowOrder,
            config = config,
        )
        val repository = repositoryAt(now = fridayMorning)
        repository.save(schedule = schedule)
        assertEquals(
            expected = schedule,
            actual = repository.loadOrSeed(),
        )
    }

    @Test
    fun savingAgainReplacesEveryTaskAndKeepsTheNewOrder() = runTest {
        val repository = repositoryAt(now = fridayMorning)
        val first = task(
            id = "first",
            startHour = 1,
            hue = TaskHue.Indigo,
        )
        val second = task(
            id = "second",
            startHour = 2,
            hue = TaskHue.Amber,
        )
        val third = task(
            id = "third",
            startHour = 3,
            hue = TaskHue.Violet,
        )
        repository.save(
            schedule = Schedule(
                tasks = listOf(first, second, third),
                config = TimelineConfig.Default,
            ),
        )
        val reordered = listOf(third, first.copy(title = "Renamed"))
        repository.save(
            schedule = Schedule(
                tasks = reordered,
                config = TimelineConfig.Default,
            ),
        )
        assertEquals(
            expected = reordered,
            actual = repository.loadOrSeed().tasks,
        )
    }

    @Test
    fun snapOffIsStoredAsNullAndLoadsBackAsOff() = runTest {
        val repository = repositoryAt(now = fridayMorning)
        val config = TimelineConfig.defaultFor(scale = TimeScale.Week).withSnap(step = null)
        repository.save(
            schedule = Schedule(
                tasks = emptyList(),
                config = config,
            ),
        )
        assertNull(database.scheduleDao().settingsIfSavedBefore()!!.snapMinutes)
        assertEquals(
            expected = config,
            actual = repository.loadOrSeed().config,
        )
    }

    @Test
    fun aWeekSnapIsStoredInMinutesAndLoadsBack() = runTest {
        val repository = repositoryAt(now = fridayMorning)
        val config = TimelineConfig.defaultFor(scale = TimeScale.Week).withSnap(step = 7.days)
        repository.save(
            schedule = Schedule(
                tasks = emptyList(),
                config = config,
            ),
        )
        assertEquals(
            expected = 7L * 24 * 60,
            actual = database.scheduleDao().settingsIfSavedBefore()!!.snapMinutes,
        )
        assertEquals(
            expected = config,
            actual = repository.loadOrSeed().config,
        )
    }

    @Test
    fun storedSizesOutsideTheAllowedRangeAreClampedOnLoad() = runTest {
        database.scheduleDao().upsertSettings(
            settings = settings(
                timeScale = TimeScale.Hour.name,
                unitWidthDp = 9_999f,
                snapMinutes = 15,
                rowHeightDp = 5f,
            ),
        )
        val config = repositoryAt(now = fridayMorning).loadOrSeed().config
        assertEquals(
            expected = TimelineConfig.MaxUnitWidthDp,
            actual = config.unitWidthDp,
        )
        assertEquals(
            expected = TimelineConfig.RowHeightCompactDp,
            actual = config.rowHeightDp,
        )
        assertEquals(
            expected = 15.minutes,
            actual = config.snap,
        )

        database.scheduleDao().upsertSettings(
            settings = settings(
                timeScale = TimeScale.Day.name,
                unitWidthDp = 1f,
                snapMinutes = 60,
                rowHeightDp = 500f,
            ),
        )
        val other = repositoryAt(now = fridayMorning).loadOrSeed().config
        assertEquals(
            expected = TimelineConfig.MinUnitWidthDp,
            actual = other.unitWidthDp,
        )
        assertEquals(
            expected = TimelineConfig.RowHeightRoomyDp,
            actual = other.rowHeightDp,
        )
    }

    @Test
    fun aStoredSnapTheScaleDoesNotOfferFallsBackToTheScaleDefault() = runTest {
        database.scheduleDao().upsertSettings(
            settings = settings(
                timeScale = TimeScale.Week.name,
                unitWidthDp = 168f,
                snapMinutes = 15,
                rowHeightDp = 56f,
            ),
        )
        assertEquals(
            expected = TimeScale.Week.defaultSnap,
            actual = repositoryAt(now = fridayMorning).loadOrSeed().config.snap,
        )
    }

    @Test
    fun anUnknownStoredScaleOrHueFallsBackToTheDefaults() = runTest {
        val dao = database.scheduleDao()
        dao.replaceEverything(
            tasks = listOf(
                TaskEntity(
                    id = "old",
                    title = "From an older build",
                    startMillis = fridayMorning.toEpochMilliseconds(),
                    endMillis = (fridayMorning + 1.hours).toEpochMilliseconds(),
                    hue = "Chartreuse",
                    position = 0,
                ),
            ),
            settings = settings(
                timeScale = "Month",
                unitWidthDp = 100f,
                snapMinutes = 30,
                rowHeightDp = 56f,
            ),
        )
        val loaded = repositoryAt(now = fridayMorning).loadOrSeed()
        assertEquals(
            expected = TaskHue.Indigo,
            actual = loaded.tasks.single().hue,
        )
        assertEquals(
            expected = TimelineConfig.Default
                .withUnitWidth(widthDp = 100f)
                .withSnap(step = 30.minutes),
            actual = loaded.config,
        )
    }
}
