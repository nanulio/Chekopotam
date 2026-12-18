package ru.codex.habittracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.codex.habittracker.MainActivity
import ru.codex.habittracker.R
import ru.codex.habittracker.data.EntryKind
import ru.codex.habittracker.data.TrackerDatabase
import ru.codex.habittracker.data.TrackerEntry
import ru.codex.habittracker.data.TrackerRepository
import ru.codex.habittracker.rewards.FlameTiers
import ru.codex.habittracker.rewards.currentStreak
import ru.codex.habittracker.reminders.ReminderScheduler
import java.time.LocalDate

object TodayWidgetUpdater {
    fun update(context: Context, entries: List<TrackerEntry>) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val today = LocalDate.now()
        val relevant = entries.filter { entry ->
            !entry.isArchivedOn(today) && when (entry.kind) {
                EntryKind.HABIT -> entry.isScheduledOn(today)
                EntryKind.TASK -> entry.taskCompletedOn == today ||
                    (entry.taskCompletedOn == null && (entry.dueDate == null || !entry.dueDate.isAfter(today)))
            }
        }
        val completed = relevant.count { entry ->
            when (entry.kind) {
                EntryKind.HABIT -> today in entry.completedDates
                EntryKind.TASK -> entry.taskCompletedOn == today
            }
        }
        val pending = relevant.filter { entry ->
            when (entry.kind) {
                EntryKind.HABIT -> today !in entry.completedDates
                EntryKind.TASK -> entry.taskCompletedOn == null
            }
        }
        val todayHabits = relevant.filter { it.kind == EntryKind.HABIT }
        val unfinishedHabits = pending.filter { it.kind == EntryKind.HABIT }
        val strongestStreak = unfinishedHabits.maxOfOrNull { currentStreak(it, today) }
        val habitsClosed = todayHabits.isNotEmpty() && unfinishedHabits.isEmpty()
        val flame = strongestStreak?.let(FlameTiers::current)
        val flameColor = flame?.colorArgb ?: 0xFF819183.toInt()
        for (id in ids) {
            val options = manager.getAppWidgetOptions(id)
            val height = options.getInt(if (context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
                AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
            val compact = height < 146 * context.resources.configuration.fontScale
            val views = RemoteViews(context.packageName, R.layout.widget_today).apply {
                val second = if (pending.size > 1) View.VISIBLE else View.GONE
                setViewVisibility(R.id.widget_second_row, second)
                setViewVisibility(R.id.widget_divider, second)
                setViewVisibility(R.id.widget_action, if (compact) View.GONE else View.VISIBLE)
                setViewVisibility(R.id.widget_flame_name, if (compact) View.GONE else View.VISIBLE)
                setTextViewText(R.id.widget_flame_name, when {
                    habitsClosed -> "закрыты"
                    strongestStreak == null -> "сегодня"
                    else -> flame?.name ?: "Разгон"
                })
                setTextViewText(R.id.widget_streak_count, strongestStreak?.toString()
                    ?: if (habitsClosed) "${todayHabits.size}/${todayHabits.size}" else "—")
                setTextViewText(R.id.widget_streak_caption, when {
                    habitsClosed -> "привычки"
                    strongestStreak == null -> "нет привычек"
                    else -> "дней серии"
                })
                setImageViewIcon(R.id.widget_flame, Icon.createWithResource(context,
                    if (habitsClosed) R.drawable.ic_widget_done else R.drawable.ic_widget_flame,
                ).setTint(flameColor))
                setTextViewText(R.id.widget_today_count, "$completed из ${relevant.size}")
                setTextViewText(R.id.widget_first, pending.getOrNull(0)?.let { if (it.goal > 1) "${it.countOn(today)}/${it.goal} ${it.title}" else it.title }
                    ?: if (relevant.isEmpty()) "Добавь первую привычку" else "✓  Всё готово сегодня")
                setTextViewText(R.id.widget_second, pending.getOrNull(1)?.let { if (it.goal > 1) "${it.countOn(today)}/${it.goal} ${it.title}" else it.title }
                    ?: if (pending.isEmpty() && relevant.isNotEmpty()) "Так держать!" else "")
                setViewVisibility(R.id.widget_first_check, if (pending.isNotEmpty()) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.widget_second_check, if (pending.size > 1) View.VISIBLE else View.GONE)
                setOnClickPendingIntent(R.id.widget_root, openIntent(context, null))
                pending.getOrNull(0)?.let {
                    setOnClickPendingIntent(R.id.widget_first_check, completeIntent(context, it.id, today))
                    setOnClickPendingIntent(R.id.widget_first, openIntent(context, it.id))
                }
                pending.getOrNull(1)?.let {
                    setOnClickPendingIntent(R.id.widget_second_check, completeIntent(context, it.id, today))
                    setOnClickPendingIntent(R.id.widget_second, openIntent(context, it.id))
                }
            }
            manager.updateAppWidget(id, views)
        }
    }

    private fun openIntent(context: Context, entryId: Long?): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            if (entryId != null) {
                data = Uri.parse("habittracker://widget/$entryId")
                putExtra("open_entry_id", entryId)
            }
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun completeIntent(context: Context, entryId: Long, today: LocalDate): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, WidgetCompleteReceiver::class.java).apply {
            action = WidgetCompleteReceiver.ACTION_COMPLETE
            data = Uri.parse("habittracker://widget/complete/$entryId/${today.toEpochDay()}")
            putExtra(WidgetCompleteReceiver.EXTRA_ENTRY_ID, entryId)
            putExtra(WidgetCompleteReceiver.EXTRA_DATE, today.toEpochDay())
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    suspend fun updateFromDatabase(context: Context) {
        update(context, TrackerRepository(TrackerDatabase.get(context)).observeEntries().first())
    }
}

class WidgetCompleteReceiver : android.content.BroadcastReceiver() {
    companion object {
        const val ACTION_COMPLETE = "ru.codex.habittracker.widget.COMPLETE"
        const val EXTRA_ENTRY_ID = "entry_id"
        const val EXTRA_DATE = "date"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_COMPLETE) return
        val entryId = intent.getLongExtra(EXTRA_ENTRY_ID, -1L)
        val epochDay = intent.getLongExtra(EXTRA_DATE, Long.MIN_VALUE)
        if (entryId < 0 || epochDay != LocalDate.now().toEpochDay()) {
            val result = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try { TodayWidgetUpdater.updateFromDatabase(context.applicationContext) }
                finally { result.finish() }
            }
            return
        }
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val repository = TrackerRepository(TrackerDatabase.get(appContext))
                val entry = repository.observeEntries().first().firstOrNull { it.id == entryId }
                val today = LocalDate.now()
                if (entry != null && !entry.isArchivedOn(today)) {
                    val eligible = when (entry.kind) {
                        EntryKind.HABIT -> entry.isScheduledOn(today) && today !in entry.completedDates
                        EntryKind.TASK -> entry.taskCompletedOn == null &&
                            (entry.dueDate == null || !entry.dueDate.isAfter(today))
                    }
                    if (eligible && entry.goal > 1) repository.adjust(entry, today, 1)
                    else if (eligible) repository.setCompletion(entry, today, true)
                }
                val updated = repository.observeEntries().first()
                TodayWidgetUpdater.update(appContext, updated)
                updated.firstOrNull { it.id == entryId }?.let { ReminderScheduler.schedule(appContext, it) }
            } finally { result.finish() }
        }
    }
}

class TodayWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != AppWidgetManager.ACTION_APPWIDGET_UPDATE && intent.action != AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED && intent.action != AppWidgetManager.ACTION_APPWIDGET_ENABLED) return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { TodayWidgetUpdater.updateFromDatabase(context.applicationContext) }
            finally { result.finish() }
        }
    }
}
