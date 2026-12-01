# Timeline Scheduler

A horizontally scrollable timeline (Gantt-style) scheduler built with Compose Multiplatform. The core view uses Compose foundation APIs only: layout, Canvas drawing and pointer input. It does not use a charting or Gantt library. The same code runs on Android and iOS from the common source sets of three layer modules: `domain`, `data` and `presentation`.

## Running

- Android: `./gradlew :androidApp:installDebug`, or use the IDE run configuration.
- iOS: open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme on a simulator.
- Unit tests on the JVM: `./gradlew :domain:testAndroidHostTest :presentation:testAndroidHostTest`.
- Unit tests on iOS, including Room with a real database: `./gradlew :domain:iosSimulatorArm64Test :presentation:iosSimulatorArm64Test :data:iosSimulatorArm64Test`.
- UI tests (one shared suite in `presentation/src/uiTest`, TC-01 to TC-26, run on both platforms):
  - Android emulator: `./gradlew :presentation:connectedAndroidDeviceTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true`, then `adb pull /sdcard/Android/data/com.deddyrumapea.scheduler.presentation.test/files/test-evidence/. docs/test-evidence/android/`.
  - iOS simulator: `./gradlew :presentation:iosSimulatorArm64Test`. Screenshots land in `presentation/build/test-evidence/ios`.
  - Persistence with the real Room database (TC-20, Android): `./gradlew :androidApp:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true`, then pull `/sdcard/Android/data/com.deddyrumapea.scheduler/files/test-evidence/`.
  - Evidence from the last run is in `docs/test-evidence`, and demo GIFs are in `docs/gifs`.

Last full run: 55 domain, 137 presentation and 14 data unit tests, plus the 26 UI test cases, all passing on the Android emulator and the iOS simulator.

## Using it

| Gesture | Result |
| --- | --- |
| Drag the grid | Scrolls through time with fling. The header and rows move together. |
| Pinch | Zooms (24 to 240 dp per unit) around the point between your fingers. |
| Tap a bar | Selects it: the bar turns solid, both resize grips appear, and a toolbar above it offers Edit, Duplicate, Delete and a color dot. Tap empty grid to deselect. |
| + button | Places a dashed draft at the center of the view and opens the task sheet with the title focused. |
| Long press empty grid, then drag | Draws a new task in snapped steps, in either direction. Releasing opens the task sheet with those times; the new row goes right below the row you drew in. |
| Long press a bar (300 ms) | Lifts it for a move. The start snaps and the duration stays the same. |
| Drag a grip | Resizes the start or the end. A task can't get shorter than one snap step. |
| Drag near a screen edge | While moving or resizing, the timeline auto-scrolls. Speed increases the closer you are to the edge. |
| Cancel (app bar) | Puts the bar back where it started. |
| Tap the docked now pill | When the current time is off screen, the orange now pill docks to that edge with a chevron. Tapping it springs the timeline back to now. |

The toolbar switches the time scale (Hour, Day, Week). The snap chip cycles through snap steps on tap; a long press opens the settings sheet. The sheet holds every configurable parameter.

## Creating, editing and deleting tasks

- **One sheet for create and edit.** Title, start and end (each opens a day row with a month calendar and a wheel of that day's times at the snap interval; on a day or week grid the calendar alone. Moving the start keeps the length, moving the end resizes, and the timeline follows the draft to another day), color, and Add or Save. Every change previews live on the bar, the app bar and the axis. The sheet has no scrim, rides above the keyboard, and shrinks to the title and a one-line time summary while you type, so the draft stays visible. Return adds. Add is disabled until there is a title. Cancel, system back, or swiping the sheet down leaves nothing behind (a new draft disappears, an edit is restored).
- **Toolbar on the selected bar.** Same ink surface as the drag readout, 16 dp above the bar (below it in the first row), clamped to the screen. Duplicate puts a copy in the row below; the color dot cycles hues in place.
- **Delete with undo, no confirm dialog.** The bar shrinks to its center and fades while the rows below spring up. An undo bar shows for 5 seconds with a countdown line; Undo puts the task back in its row.
- **Accessibility.** Bars expose Edit, Duplicate and Delete as custom actions next to the move and resize ones. The undo bar is a polite live region.

## Configuration

Everything configurable lives in one immutable value, `TimelineConfig`:

| Parameter | Default | Range |
| --- | --- | --- |
| `timeScale` | Hour | Hour, Day, Week |
| `unitWidth` (zoom) | 72 / 96 / 168 dp per scale | 24 to 240 dp |
| `snap` | 15 min / 1 h / 1 day per scale | the scale's options, or `null` for off |
| `rowHeight` | 56 dp | 40 to 72 dp (Compact, Regular, Roomy) |

`TimeScale` holds everything that depends on the unit: minor tick count, default zoom and which snap steps make sense. Switching scale therefore resets zoom and snap together, since a 15 minute grid is meaningless on a week axis. The snap step also sets the minimum task length. With snapping off, edits still land on whole minutes.

## Architecture

Three layer modules, with the dependency rule `data -> domain <- presentation`:

```
domain/            Pure Kotlin. No Compose, no Room.
  model/           Task, TaskHue, TimeSpan, TimeScale, TimelineConfig (sizes as plain dp numbers)
  rules/           TimeMath, SheetTimes, TimelineRange
  repository/      ScheduleRepository, Schedule
data/              Implements the domain's repository. Depends on domain only.
  db/              SchedulerDatabase, ScheduleDao, TaskEntity, SettingsEntity (schema in data/schemas)
                   RoomScheduleRepository, FirstLaunchSampleData
presentation/      Compose UI and the view model. Depends on domain only, never on data.
  scheduler/       SchedulerViewModel, SchedulerUiState, ScreenMode, SchedulerScreen and its parts
  timeline/        Timeline, TimelineState, TaskBar, NowPill, TimeAxisHeader, DragSession, DragRules
  tasksheet/       TaskSheet, TimeWheel, MonthCalendar, TaskEditor, TaskEditorRules, PickerRules
  undo/            UndoBar, DeletedTask, UndoRules
  settings/        SettingsSheet
  designsystem/    theme, icons and shared components (SegmentedControl, ZoomPill, PrimaryButton, ...)
  common/          TimeFormat, ConfigSizes, rememberUntilExitFinishes

androidApp/        Composition root on Android: builds RoomScheduleRepository, calls App(repository)
shared/            Composition root on iOS, and the "Shared" framework the Xcode project links
```

Code is grouped by feature, one main declaration per file, named after it. Diagrams are in `docs/diagrams`.

The main choices, and why:

- **The timeline owns its horizontal offset.** I did not use `horizontalScroll`. The content spans about four months (four weeks back to thirteen ahead, widened to cover any saved task), which is about 200,000 dp at the default hour zoom and 700,000 dp fully zoomed in. `TimelineState` holds one `scrollX`. The header Canvas, the grid and every bar read that single value, so they can't drift apart. It is only read inside layout and draw lambdas, so scrolling relayouts and redraws without recomposing. Owning the offset also keeps two features simple. Focal-point zoom keeps the time under your fingers in place by adjusting `scrollX` as the scale changes, and edge auto-scroll just calls `scrollByReturningConsumed`. Fling comes from `Modifier.scrollable` with a custom `ScrollableState`.
- **Drawing and virtualization.** The axis and grid are drawn on Canvas, and only for the visible units. Bars are composed only when they fall within one viewport width of the screen. That window moves in viewport-sized chunks (`derivedStateOf`), so plain scrolling recomposes the bar list about once per screen width instead of every frame.
- **Rules are pure.** Snapping (`round(raw / step) * step`, measured from a local Monday midnight so day and week steps line up with the calendar), and moving and resizing with a minimum length are functions in the domain's `TimeMath`, with unit tests. Tick density and visible units are pixel geometry, so they live in the presentation layer's `AxisMath`. The UI only converts pixels to durations.
- **The view model owns the state; composables render it.** `SchedulerViewModel` holds everything that describes what the user is doing: the sealed `ScreenMode` (`Idle`, `Selected`, `Dragging`, `Editing`), the drag session with its snapped preview, the task sheet's open picker, calendar month and typing phase, the settings sheet, the undo offer and its timer, the clock, and requests to scroll a new row into view. Every rule that decides an outcome (snapping, minimum length, where a draft row goes, what a pick does) is a pure function in its feature package (`DragRules`, `TaskEditorRules`, `UndoRules`, `SelectionRules`) or in the domain, and is unit tested. The view model only orchestrates: it calls a rule, stores the result, and runs saves, the undo timer and the clock. Composables keep only frame-level UI state: animations, scroll and zoom position (`TimelineState`, like a `LazyListState`), focus requesters, measured sizes, press highlights, and keeping the last value on screen while something animates out.
- **One mode, not a pile of flags.** The app bar, the toolbar, the floating buttons, Cancel and system back all switch on `ScreenMode`. A drag can only start while browsing, so a drag and an open sheet can't overlap.
- **The editor is a draft in the view model.** `TaskEditor` holds the draft, the original (null for a new task) and its row. `tasksWithLiveDraft` merges the draft into the list, so the timeline renders it like any other bar and the committed list only changes on Add or Save. Cancel is just dropping the editor.
- **A drag previews; a drop commits.** The in-flight `DragSession` is an immutable value in the view model: the finger delta, the auto-scroll delta and the snapped preview. The UI sends pixel deltas with the current zoom, and the view model turns them into time. Header pills, guides, readout and toast all read the preview, and nothing is saved until the drop. Cancelling discards the session, and the bar springs back because its animation target is the stored task again.
- **View model state is snapshot state, not a StateFlow.** On drop, the new task is written and the session is cleared in one write. With a `StateFlow` collected by `collectAsState`, the bar could show its old position for one frame between those two writes, and the drop spring would twitch.
- **Saved with Room, behind a domain interface.** The presentation layer only sees `ScheduleRepository`. In the data layer, `SchedulerDatabase` (Room KMP with the bundled SQLite driver, on Android and iOS) holds a `tasks` table, with a `position` column for row order, and a one-row `settings` table for scale, zoom, snap and row height. The view model reads it before the screen shows anything and writes the whole schedule back after each committed change, conflated so a burst of changes writes once. Drafts are not saved until Add or Save. The first launch, the one with no settings row, gets the sample data from the repository. If loading fails, the app starts empty, says so under the app bar, and does not save, so a bad read can't overwrite what is stored.
- **System back steps out one layer at a time.** It follows `ScreenMode`: a drag in flight is dropped where it started, then the task sheet is cancelled, then the selection is cleared. Only with nothing open does back leave the app. This uses the multiplatform `NavigationBackHandler`.
- **Bars animate in minutes, not pixels.** Each edge animates as minutes from the range start, with the design's snap spring (damping 0.8, stiffness 600). Zoom changes therefore never animate, and floats stay precise.

Smaller decisions the code relies on:

- A task stores its start and end, not start and length, so the bar's two edges map directly to the two things you can drag. Switching the time scale resets zoom and snap, since a 15 minute grid means nothing on a week axis.
- Saved settings go back through `TimelineConfig`'s own setters, so values from an older build are clamped. On Android there is one database per process, so a recreated activity reuses the open connection.
- Gestures by layer: one finger pans with fling and two fingers pinch around the focal point (the pinch detector listens in the Initial pass and consumes only with two fingers down). On empty grid, a tap clears the selection and a long press then drag draws a task; that detector only reacts to a touch nothing else consumed, so pressing a bar never starts a draw. On a bar, a tap selects and a long press lifts it. Grips on a selected bar resize. While the sheet is open, the timeline still scrolls and zooms but bars and grid ignore touches.
- Anything that follows scrolling reads `scrollX` in layout or draw only: the bar label pinned to the visible edge, the toolbar and bubbles above a bar, and the now pill. Which side of the screen "now" is on is derived state, so scrolling recomposes only when now crosses an edge. Axis labels are cached per unit because formatting allocates.
- Edge auto-scroll is keyed on whether a drag is running, not on the session value that changes every move, and the scrolled distance is fed back into the drag so the bar stays under the finger.
- The task sheet goes compact while the title is focused, from its first frame, so a new task never flashes the full sheet before the keyboard arrives. The full content has no exit animation, because it collapses while the keyboard rises and a fading copy would show under the compact sheet.
- `rememberUntilExitFinishes` keeps the last value on screen while something animates out. Its holder is deliberately not snapshot state: it is written during composition, and every caller already recomposes when the value changes.
- Theme tokens follow the design's `tokens.css`. Times and numbers use the mono face so digits never jitter. There are exactly three elevations, and at most one primary button per surface.

## Beyond the brief

- Full design system from the "Meridian" design: light and dark themes, bundled Inter, Space Grotesk and JetBrains Mono fonts (OFL), and mono digits so times don't jitter while dragging.
- Pinch to zoom around the focal point. Tick density adapts at narrow zoom: minor ticks halve and labels show every second unit.
- Edge auto-scroll while dragging (48 dp zones, up to 900 dp/s).
- Drag feedback: lifted bar (scale and shadow), a dashed ghost at the origin, a highlighted row, dashed snap guides, accent time pills on the axis (an outlined pill marks the anchored edge during a resize), a readout bubble ("-1h 15m | 2h 30m long", "3h 15m | 45m longer") and a toast ("Snapping to 15 min", "Minimum length 15 min").
- Haptics: a long-press tick on lift, a tick for every snap step crossed, and a confirm on drop.
- A live "now" line and pill, and past tasks shown in slate.
- Docked now pill instead of a separate "jump to now" button. When now scrolls off screen, the pill on the axis clamps to that edge, grows to 28 dp with a chevron and a shadow, and becomes the way back; a faint now line rests on the grid edge on that side. Tapping it returns with a critically damped spring, and from more than three screens away it first skips to one screen short so weeks never blur past. Screen readers hear "Jump to now, 17:48, about 3 hours ahead". The pill's position is computed in layout, and the composition only reacts when now crosses an edge.
- Bar label states: narrow bars put their label outside the bar, and when a bar's start scrolls off-screen its label pins to the visible edge.
- Selected-state grips with 44 dp touch targets that extend past the bar edge, so even very short tasks can be resized.
- Task create, edit and delete flow (see the section above), including draw to create.
- Accessibility: each bar announces its title and time range, and offers custom actions (Move earlier, Move later, Extend, Shorten), so the timeline is usable without drag gestures. Controls use real roles and expose selection state. The zoom slider exposes slider semantics. At 130% font scale and above, bars drop the time range line instead of cutting off the title.
- Sample data is anchored around the current time, so the first launch always shows past, current and upcoming tasks.

## Known limits

- One task per row. Rows are not reordered by dragging vertically.
- The pickers stay inside the timeline's range (about four months around today).
- There are no database migrations yet; the schema is version 1 and exported to `data/schemas`.
- The grid assumes fixed-length hours and days. Across a DST change, labels show the real local time, but the grid does not stretch or shrink.
- Motion does not yet respect the system "remove animations" setting.
