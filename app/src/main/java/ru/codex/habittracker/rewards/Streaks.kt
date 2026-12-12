package ru.codex.habittracker.rewards

import ru.codex.habittracker.data.EntryKind
import ru.codex.habittracker.data.TrackerEntry
import java.time.LocalDate

fun currentStreak(entry: TrackerEntry, today: LocalDate): Int {
    if (entry.kind != EntryKind.HABIT || entry.schedules.isEmpty()) return 0
    var cursor = today
    if (entry.isArchivedOn(today)) {
        val lastArchive = entry.statuses.lastOrNull { it.archived && !it.effectiveFrom.isAfter(today) }
        if (lastArchive != null) cursor = lastArchive.effectiveFrom.minusDays(1)
    } else if (entry.isScheduledOn(cursor) && cursor !in entry.completedDates) {
        cursor = cursor.minusDays(1)
    }
    var count = 0
    var scanned = 0
    while (!cursor.isBefore(entry.createdOn) && scanned < 740) {
        if (entry.isScheduledOn(cursor)) {
            if (cursor !in entry.completedDates) break
            count++
        }
        cursor = cursor.minusDays(1)
        scanned++
    }
    return count
}
