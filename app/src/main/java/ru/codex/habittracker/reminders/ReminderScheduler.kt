package ru.codex.habittracker.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    private const val CHANNEL_ID = "entry_reminders"
    private const val ACTION_REMIND = "ru.codex.habittracker.REMIND"
    private const val EXTRA_DATE = "date"
    private const val EXTRA_ENTRY_ID = "entry_id"

    fun hasPermission(context: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun scheduleAll(context: Context, entries: List<TrackerEntry>) {
        entries.forEach { schedule(context, it) }
    }

    fun schedule(context: Context, entry: TrackerEntry) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context, entry.id)
        alarms.cancel(pending)
        val minute = entry.reminderMinuteOfDay ?: return
        if (!hasPermission(context)) return
        val now = java.time.Instant.now()
        val today = LocalDate.now()
        val dates = when (entry.kind) {
            EntryKind.TASK -> listOfNotNull(entry.dueDate)
            EntryKind.HABIT -> {
                val first = maxOf(today, entry.createdOn)
                val nextRestore = entry.statuses.firstOrNull { !it.archived && it.effectiveFrom.isAfter(first) }?.effectiveFrom
                val start = if (entry.isArchivedOn(first)) nextRestore ?: return else first
                (0L..7L).map { start.plusDays(it) }
            }
        }
        for (date in dates) {
            val due = when (entry.kind) {
                EntryKind.HABIT -> entry.isScheduledOn(date) && date !in entry.completedDates
                EntryKind.TASK -> entry.dueDate == date && entry.taskCompletedOn == null && !entry.isArchivedOn(date)
            }
            if (!due) continue
            val instant = LocalDateTime.of(date, java.time.LocalTime.of(minute / 60, minute % 60))
                .atZone(ZoneId.systemDefault()).toInstant()
            if (instant <= now) continue
            val datedPending = alarmIntent(context, entry.id, date.toEpochDay())
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, instant.toEpochMilli(), datedPending)
            break
        }
    }

    private fun alarmIntent(context: Context, id: Long, date: Long? = null): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            data = Uri.parse("habittracker://reminder/$id")
            putExtra(EXTRA_ENTRY_ID, id)
            date?.let { putExtra(EXTRA_DATE, it) }
        }
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal suspend fun rescheduleFromDatabase(context: Context) {
        val entries = TrackerRepository(TrackerDatabase.get(context)).observeEntries().first()
        scheduleAll(context, entries)
    }

    internal suspend fun handleAlarm(context: Context, entryId: Long, dateEpoch: Long) {
        val entry = TrackerRepository(TrackerDatabase.get(context)).observeEntries().first().firstOrNull { it.id == entryId } ?: return
        val date = LocalDate.ofEpochDay(dateEpoch)
        val shouldNotify = date == LocalDate.now() && hasPermission(context) && when (entry.kind) {
            EntryKind.HABIT -> entry.isScheduledOn(date) && date !in entry.completedDates
            EntryKind.TASK -> entry.dueDate == date && entry.taskCompletedOn == null && !entry.isArchivedOn(date)
        }
        if (shouldNotify) {
            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    data = Uri.parse("habittracker://entry/${entry.id}")
                    putExtra("open_entry_id", entry.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val message = if (entry.kind == EntryKind.HABIT) "Сегодня по плану" else "Сегодня срок выполнения"
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    NotificationManagerCompat.from(context).notify(
                        entry.id.hashCode(),
                        NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(R.drawable.ic_notification)
                            .setContentTitle(entry.title)
                            .setContentText(message)
                            .setContentIntent(open)
                            .setAutoCancel(true)
                            .build(),
                    )
                } catch (error: SecurityException) {
                    Log.w("ReminderScheduler", "Notification permission changed before delivery", error)
                }
            }
        }
        schedule(context, entry)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("entry_id", -1)
        val date = intent.getLongExtra("date", Long.MIN_VALUE)
        if (id < 0 || date == Long.MIN_VALUE) return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { ReminderScheduler.handleAlarm(context.applicationContext, id, date) }
            finally { result.finish() }
        }
    }
}

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { ReminderScheduler.rescheduleFromDatabase(context.applicationContext) }
            finally { result.finish() }
        }
    }
}
