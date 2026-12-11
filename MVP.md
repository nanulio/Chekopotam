# MVP brief: Habit Tracker for Android

## Purpose

Help one person keep track of self-chosen habits and one-time tasks. The user may share the app with acquaintances, but each installation keeps its own data. It is not limited to language learning.

## First-version scope

1. Add and edit a habit or a one-time task. Archive records instead of deleting them; history stays available and archived entries can be restored.
2. A habit can be scheduled every day or on selected weekdays. Schedule edits take effect tomorrow so past expectations and streaks are not rewritten.
3. A one-time task can optionally have a due date selected with an in-app calendar.
4. Show items due today, keep future-dated tasks in a separate upcoming section, and let the user open a task calendar to view its dates.
5. Show history in a month calendar and allow completion marks from past dates to be corrected. A one-time task has one completion date; a habit can have a completion record for each scheduled date. A habit calendar supports individual dates and marking a selected range, including a quick shortcut for the previous seven days.
6. Show a current streak for each habit. A scheduled day without completion breaks the streak after that day ends; a day when the habit is not scheduled does not count. One-time tasks have no streak.
7. Allow optional local reminders. Habit reminders run on scheduled days until marked complete; a task reminder runs once at its chosen date/time. Delivery may be approximate because Android can defer ordinary alarms; exact-time reminders would need a separate product decision.
8. Store entries, schedules, completion history, archive status, and theme preference on the device. No account, server, or synchronization in the first version.
9. Offer both light and dark themes. Default to the device theme and allow a manual switch that is remembered.
10. Let the user choose either the default type color or a color from a named preset palette. Habits and one-time tasks can each have a selectable pictogram, including study, daily-life, and work options.

## Screens

- **Today:** habits scheduled today, tasks due today or without a date, and a separate upcoming-tasks section. Tapping a record opens its calendar.
- **Calendar:** month navigation, date-specific editable marks, and future task visibility without allowing future completion.
- **Habit calendar:** individual past-day edits and bulk marking for a selected period.
- **Statistics:** current streak per habit, a compact completion summary, and a shortcut to the calendar.
- **Add/edit form:** title, item type, schedule or optional due date, a past start date for existing habits, optional palette color, and an optional pictogram for either type.
- **Theme:** light and dark palettes that follow the device setting by default, with a manual toggle.

## Deliberately deferred

Cloud sync, accounts, social sharing, widgets, complex analytics, categories, and exact-to-the-minute reminders.

## Open details

- Whether a due task remains visible after its due date (proposal: keep it visible until completed or deleted).
- Archived items remain visible in history and can be restored starting the next day.
- Habit schedule changes begin the next day; past schedule versions and completion marks remain intact.

## Build sequence

1. Screen and interaction prototype (created).
2. Local Room storage for entries, schedule versions, completion marks, archive state, colors, and pictograms; DataStore for theme preference (implemented; Room migration verified on the emulator).
3. Month calendars, individual habit calendars, period marking, future task visibility, and streak calculation (implemented in the runnable prototype; hands-on product review is ongoing).
4. Optional Android notifications and permission flow.
5. Build, install, and run a debug version for hands-on review (completed; continue iterating from user feedback).
