package ru.codex.habittracker

import android.os.Bundle
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import ru.codex.habittracker.data.EntryKind
import ru.codex.habittracker.data.BackupManager
import ru.codex.habittracker.data.ThemeMode
import ru.codex.habittracker.data.ThemePreferences
import ru.codex.habittracker.data.TrackerDatabase
import ru.codex.habittracker.data.TrackerEntry
import ru.codex.habittracker.data.TrackerRepository
import ru.codex.habittracker.reminders.ReminderScheduler
import ru.codex.habittracker.rewards.FlameTiers
import ru.codex.habittracker.rewards.currentStreak
import ru.codex.habittracker.widget.TodayWidgetUpdater

private val Forest = Color(0xFF49634C)
private val Sage = Color(0xFFE5EBDD)
private val Ink = Color(0xFF202820)
private val Muted = Color(0xFF737A70)
private data class EntryIconOption(val symbol: String, val name: String)
private val entryIconOptions = listOf(
    EntryIconOption("📚", "Учёба"), EntryIconOption("📖", "Чтение"), EntryIconOption("📝", "Конспект"),
    EntryIconOption("✍️", "Письмо"), EntryIconOption("🔢", "Математика"), EntryIconOption("🌍", "Языки"),
    EntryIconOption("🗣️", "Разговор"), EntryIconOption("🎧", "Аудирование"), EntryIconOption("💻", "Кодинг"),
    EntryIconOption("🎓", "Курс"), EntryIconOption("🧪", "Наука"), EntryIconOption("🧩", "Задачи"),
    EntryIconOption("🌱", "Рост"), EntryIconOption("🏃", "Бег"), EntryIconOption("💪", "Тренировка"),
    EntryIconOption("🧘", "Медитация"), EntryIconOption("💧", "Вода"), EntryIconOption("😴", "Сон"),
    EntryIconOption("🥗", "Питание"), EntryIconOption("💊", "Лекарства"), EntryIconOption("❤️", "Здоровье"),
    EntryIconOption("🧹", "Уборка"), EntryIconOption("🛒", "Покупки"), EntryIconOption("💼", "Работа"),
    EntryIconOption("📞", "Звонок"), EntryIconOption("📦", "Посылка"), EntryIconOption("🚗", "Поездка"),
    EntryIconOption("🎨", "Творчество"), EntryIconOption("🎸", "Музыка"), EntryIconOption("🐕", "Питомец"),
    EntryIconOption("🧠", "Развитие"), EntryIconOption("✅", "Другое"),
)
private data class EntryColorOption(val name: String, val argb: Int)
private val entryColorOptions = listOf(
    EntryColorOption("Голубой", 0xFF4C9BCB.toInt()), EntryColorOption("Синий", 0xFF6088C7.toInt()),
    EntryColorOption("Фиолетовый", 0xFF8B72C7.toInt()), EntryColorOption("Розовый", 0xFFD16F9B.toInt()),
    EntryColorOption("Красный", 0xFFD45F58.toInt()), EntryColorOption("Оранжевый", 0xFFDC8A45.toInt()),
    EntryColorOption("Жёлтый", 0xFFD2B94F.toInt()), EntryColorOption("Серый", 0xFF858B8D.toInt()),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val openEntryId = intent.getLongExtra("open_entry_id", -1L).takeIf { it >= 0 }
        setContent { HabitTrackerApp(window, openEntryId) }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { ReminderScheduler.rescheduleFromDatabase(applicationContext) }
    }
}

private enum class AppPage { TODAY, HISTORY, STATS, ENTRY_CALENDAR }
private enum class EntryDatePickerTarget { DUE_DATE, START_DATE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitTrackerApp(window: Window, openEntryId: Long?) {
    AutoExchange()
    val context = LocalContext.current.applicationContext
    val repository = remember { TrackerRepository(TrackerDatabase.get(context)) }
    val themePreferences = remember { ThemePreferences(context) }
    val backupManager = remember { BackupManager(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val entries by repository.observeEntries().collectAsState(initial = emptyList())
    val themeMode by themePreferences.mode.collectAsState(initial = ThemeMode.SYSTEM)
    val coroutineScope = rememberCoroutineScope()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        coroutineScope.launch { ReminderScheduler.scheduleAll(context, entries) }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) coroutineScope.launch {
            try {
                val count = backupManager.exportTo(uri)
                snackbarHostState.showSnackbar("Сохранено записей: $count")
            } catch (error: Exception) {
                snackbarHostState.showSnackbar(error.message ?: "Не удалось сохранить копию")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) coroutineScope.launch {
            try {
                val count = backupManager.importFrom(uri)
                snackbarHostState.showSnackbar("Восстановлено записей: $count")
            } catch (error: Exception) {
                snackbarHostState.showSnackbar(error.message ?: "Не удалось восстановить данные")
            }
        }
    }
    LaunchedEffect(entries) {
        ReminderScheduler.scheduleAll(context, entries)
        TodayWidgetUpdater.update(context, entries)
    }
    var page by remember { mutableStateOf(if (openEntryId == null) AppPage.TODAY else AppPage.ENTRY_CALENDAR) }
    var editingEntry by remember { mutableStateOf<TrackerEntry?>(null) }
    var selectedEntryId by remember { mutableStateOf(openEntryId) }
    var historyMonth by remember { mutableStateOf(YearMonth.now()) }
    var historyDate by remember { mutableStateOf(LocalDate.now()) }
    var showEntryForm by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.GRAPHITE, ThemeMode.COFFEE, ThemeMode.AMOLED -> true
    }
    val today = LocalDate.now()
    val palette = if (themeMode in setOf(ThemeMode.GRAPHITE, ThemeMode.COFFEE, ThemeMode.AMOLED)) extraColors(themeMode) else if (isDarkTheme) {
        darkColorScheme(
            primary = Color(0xFFA8C9AA),
            onPrimary = Color(0xFF19331D),
            secondary = Color(0xFF344837),
            onSecondary = Color(0xFFE0E9DD),
            secondaryContainer = Color(0xFF29382B),
            onSecondaryContainer = Color(0xFFE0E9DD),
            background = Color(0xFF111711),
            surface = Color(0xFF1B221C),
            onSurface = Color(0xFFE5EBE2),
            onSurfaceVariant = Color(0xFFBAC5BA),
            outline = Color(0xFF667166),
        )
    } else {
        lightColorScheme(
            primary = Forest,
            onPrimary = Color.White,
            secondary = Sage,
            onSecondary = Ink,
            secondaryContainer = Sage,
            onSecondaryContainer = Ink,
            background = Color(0xFFF7F6F1),
            surface = Color.White,
            onSurface = Ink,
            onSurfaceVariant = Muted,
            onBackground = Ink,
            outline = Color(0xFFD5D9D0),
        )
    }

    MaterialTheme(
        colorScheme = palette,
    ) {
        val colors = MaterialTheme.colorScheme
        SideEffect {
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !isDarkTheme
                isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
        Scaffold(
            containerColor = colors.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (page == AppPage.ENTRY_CALENDAR) {
                            IconButton(onClick = { page = AppPage.TODAY; selectedEntryId = null }) {
                                Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад")
                            }
                        }
                    },
                    title = {
                        Column {
                            val openedEntry = entries.firstOrNull { it.id == selectedEntryId }
                            Text(
                                if (page == AppPage.ENTRY_CALENDAR && openedEntry != null) openedEntry.title else "Чекопотам",
                                fontWeight = FontWeight.Bold,
                            )
                            if (page == AppPage.TODAY) {
                                Text(
                                    text = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
                                        .replaceFirstChar { it.titlecase(Locale("ru")) },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showThemePicker = true }) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Выбрать тему оформления",
                            )
                        }
                    },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                    ),
                )
            },
            bottomBar = {
                NavigationBar(containerColor = colors.surface) {
                    NavigationBarItem(
                        selected = page == AppPage.TODAY,
                        onClick = { page = AppPage.TODAY },
                        icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                        label = { Text("Сегодня") },
                    )
                    NavigationBarItem(
                        selected = page == AppPage.HISTORY || page == AppPage.ENTRY_CALENDAR,
                        onClick = { page = AppPage.HISTORY },
                        icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                        label = { Text("Календарь") },
                    )
                    NavigationBarItem(
                        selected = page == AppPage.STATS,
                        onClick = { page = AppPage.STATS },
                        icon = { Icon(Icons.Outlined.BarChart, contentDescription = null) },
                        label = { Text("Статистика") },
                    )
                }
            },
            floatingActionButton = {
                if (page == AppPage.TODAY) {
                    FloatingActionButton(
                        onClick = {
                            editingEntry = null
                            showEntryForm = true
                        },
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Добавить")
                    }
                }
            },
        ) { padding ->
            when (page) {
                AppPage.TODAY -> TodayPage(
                    entries = entries,
                    today = today,
                    modifier = Modifier.padding(padding),
                    onOpen = { entry -> selectedEntryId = entry.id; page = AppPage.ENTRY_CALENDAR },
                    onEdit = { entry -> editingEntry = entry; showEntryForm = true },
                    onAdjust = { entry, delta -> coroutineScope.launch { repository.adjust(entry, today, delta) } },
                    onOrder = { ids -> coroutineScope.launch { repository.reorder(ids) } },
                    onArchive = { entry -> coroutineScope.launch { repository.archive(entry) } },
                    onRestore = { entry -> coroutineScope.launch { repository.restore(entry) } },
                )
                AppPage.HISTORY -> HistoryPage(
                    entries = entries,
                    today = today,
                    month = historyMonth,
                    selectedDate = historyDate,
                    modifier = Modifier.padding(padding),
                    onMonthChange = { historyMonth = it },
                    onDateSelect = { historyDate = it },
                    onToggle = { entry, date, checked -> coroutineScope.launch { repository.setCompletion(entry, date, checked) } },
                    onRestore = { entry -> coroutineScope.launch { repository.restore(entry) } },
                )
                AppPage.STATS -> StatsPage(
                    entries = entries,
                    today = today,
                    modifier = Modifier.padding(padding),
                    onOpenCalendar = { page = AppPage.HISTORY },
                    onExport = { exportLauncher.launch("chekopotam-backup-${LocalDate.now()}.json") },
                    onImport = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                )
                AppPage.ENTRY_CALENDAR -> {
                    val selectedEntry = entries.firstOrNull { it.id == selectedEntryId }
                    if (selectedEntry != null) {
                        EntryCalendarPage(
                            entry = selectedEntry,
                            today = today,
                            modifier = Modifier.padding(padding),
                            onToggle = { date, checked -> coroutineScope.launch { repository.setCompletion(selectedEntry, date, checked) } },
                            onMarkRange = { start, end -> coroutineScope.launch { repository.setHabitCompletionRange(selectedEntry, start, end) } },
                        )
                    } else {
                        EmptyCard("Запись не найдена", "Вернись к списку и открой её снова.")
                    }
                }
            }
        }
        if (showEntryForm) {
            EntryFormDialog(
                initial = editingEntry,
                onDismiss = { showEntryForm = false },
                onSave = { title, kind, days, dueDate, startDate, colorArgb, iconKey, reminderMinuteOfDay, goal, unit, category ->
                    coroutineScope.launch {
                        val previous = editingEntry
                        if (previous == null) repository.create(title, kind, days, dueDate, startDate, colorArgb, iconKey, reminderMinuteOfDay, goal, unit, category)
                        else repository.update(previous, title, kind, days, dueDate, colorArgb, iconKey, reminderMinuteOfDay, goal, unit, category)
                        showEntryForm = false
                        if (reminderMinuteOfDay != null && Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            )
        }
        if (showThemePicker) {
            ThemePickerDialog(
                selected = themeMode,
                onSelect = { mode -> coroutineScope.launch { themePreferences.setMode(mode) }; showThemePicker = false },
                onDismiss = { showThemePicker = false },
            )
        }
    }
}

@Composable
private fun TodayPage(
    entries: List<TrackerEntry>,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onOpen: (TrackerEntry) -> Unit,
    onEdit: (TrackerEntry) -> Unit,
    onAdjust: (TrackerEntry, Int) -> Unit,
    onOrder: (List<Long>) -> Unit,
    onArchive: (TrackerEntry) -> Unit,
    onRestore: (TrackerEntry) -> Unit,
) {
    val habits = entries.filter { it.kind == EntryKind.HABIT && !it.isArchivedOn(today) && it.isScheduledOn(today) }
    val categories = entries.filter { it.kind == EntryKind.TASK && !it.isArchivedOn(today) }.map { it.category }.filter { it.isNotBlank() }.distinct()
    var chosen by remember(categories) { mutableStateOf<String?>(null) }
    val filtered = entries.filter { chosen == null || it.category == chosen }
    val tasks = filtered.filter {
        it.kind == EntryKind.TASK && !it.isArchivedOn(today) && it.taskCompletedOn == null &&
            (it.dueDate == null || !it.dueDate.isAfter(today))
    }
    val futureTasks = filtered.filter {
        it.kind == EntryKind.TASK && !it.isArchivedOn(today) && it.taskCompletedOn == null && it.dueDate?.isAfter(today) == true
    }.sortedWith(compareBy({ it.order }, { it.dueDate }))
    val tasksDoneToday = filtered.filter { it.kind == EntryKind.TASK && !it.isArchivedOn(today) && it.taskCompletedOn == today }
    val archivedEntries = entries.filter { it.isArchivedOn(today) }

    val list = rememberLazyListState()
    fun move(entry: TrackerEntry, group: List<TrackerEntry>, dy: Float) {
        val visible = list.layoutInfo.visibleItemsInfo
        val from = visible.firstOrNull { it.key == entry.id } ?: return
        val center = from.offset + from.size/2 + dy
        val target = visible.filter { item -> group.any { it.id == item.key } }
            .minByOrNull { kotlin.math.abs(it.offset + it.size/2 - center) } ?: return
        if (target.key == entry.id) return
        val ordered = group.map { it.id }.toMutableList()
        val index = ordered.indexOf(target.key as Long)
        ordered.remove(entry.id)
        ordered.add(index,entry.id)
        val iterator = ordered.iterator()
        onOrder(entries.map { if (it.id in ordered) iterator.next() else it.id })
    }
    LazyColumn(
        state = list,
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { DayHero(entries, today) }
        item { SectionTitle("Привычки на сегодня", "${habits.count { isCompleteOn(it, today) }} из ${habits.size}") }
        if (habits.isEmpty()) {
            item { EmptyCard("Пока нет привычек", "Добавь первую — она появится здесь в запланированные дни.") }
        } else {
            items(habits, key = { it.id }) { entry ->
                EntryCard(
                    onDrop = { move(entry, habits, it) },
                    onAdjust = { onAdjust(entry, it) },
                    entry = entry,
                    subtitle = "Привычка · серия ${currentStreak(entry, today)} дн.",
                    streak = currentStreak(entry, today),
                    completedToday = isCompleteOn(entry, today),
                    onOpen = { onOpen(entry) },
                    onEdit = { onEdit(entry) },
                    onArchive = { onArchive(entry) },
                )
            }
        }

        item { Spacer(Modifier.height(4.dp)); SectionTitle("Разовые дела", if (tasks.isEmpty()) "" else "${tasks.size}") }
        if (categories.isNotEmpty()) item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = chosen == null, onClick = { chosen = null }, label = { Text("Все") })
                categories.forEach { label ->
                    FilterChip(selected = chosen == label, onClick = { chosen = label }, label = { Text(label) })
                }
            }
        }
        if (tasks.isEmpty()) {
            item { EmptyCard("Дел пока нет", "Добавь задачу — срок можно указать или оставить пустым.") }
        } else {
            items(tasks, key = { it.id }) { entry ->
                val subtitle = when {
                    entry.dueDate == null -> "Без срока"
                    entry.dueDate.isBefore(today) -> "Разовое дело · срок ${formatDate(entry.dueDate)} · просрочено"
                    else -> "Разовое дело · срок ${formatDate(entry.dueDate)}"
                }
                EntryCard(
                    onDrop = { move(entry, tasks, it) },
                    onAdjust = { onAdjust(entry, it) },
                    entry = entry,
                    subtitle = if (entry.dueDate == null) "Разовое дело · без срока" else subtitle,
                    onOpen = { onOpen(entry) },
                    onEdit = { onEdit(entry) },
                    onArchive = { onArchive(entry) },
                )
            }
        }

        if (futureTasks.isNotEmpty()) {
            item { Spacer(Modifier.height(4.dp)); SectionTitle("Предстоящие дела", "${futureTasks.size}") }
            items(futureTasks, key = { it.id }) { entry ->
                EntryCard(
                    onDrop = { move(entry, futureTasks, it) },
                    onAdjust = { onAdjust(entry, it) },
                    entry = entry,
                    subtitle = "Разовое дело · срок ${entry.dueDate?.let(::formatDate)}",
                    onOpen = { onOpen(entry) },
                    onEdit = { onEdit(entry) },
                    onArchive = { onArchive(entry) },
                )
            }
        }

        if (tasksDoneToday.isNotEmpty()) {
            item { SectionTitle("Выполнено сегодня", "${tasksDoneToday.size}") }
            items(tasksDoneToday, key = { it.id }) { entry ->
                EntryCard(
                    onDrop = { move(entry, tasksDoneToday, it) },
                    onAdjust = { onAdjust(entry, it) },
                    entry = entry,
                    subtitle = "Разовое дело",
                    completedToday = true,
                    onOpen = { onOpen(entry) },
                    onEdit = { onEdit(entry) },
                    onArchive = { onArchive(entry) },
                )
            }
        }
        item { Spacer(Modifier.height(4.dp)); SectionTitle("Архив", "${archivedEntries.size}") }
        if (archivedEntries.isEmpty()) {
            item { EmptyCard("Архив пуст", "Здесь появятся убранные привычки и дела.") }
        } else {
            items(archivedEntries, key = { "archived-${it.id}" }) { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${entry.iconKey ?: defaultIconKey(entry.kind)}  ${entry.title}", modifier = Modifier.weight(1f))
                    TextButton(onClick = { onRestore(entry) }) { Text("Вернуть") }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HistoryPage(
    entries: List<TrackerEntry>,
    today: LocalDate,
    month: YearMonth,
    selectedDate: LocalDate,
    modifier: Modifier = Modifier,
    onMonthChange: (YearMonth) -> Unit,
    onDateSelect: (LocalDate) -> Unit,
    onToggle: (TrackerEntry, LocalDate, Boolean) -> Unit,
    onRestore: (TrackerEntry) -> Unit,
) {
    val markedDates = entries.flatMap { entry ->
        when (entry.kind) {
            EntryKind.HABIT -> entry.completedDates
            EntryKind.TASK -> listOfNotNull(entry.taskCompletedOn).toSet()
        }
    }.toSet()
    val entriesForDate = entries.filter { entry ->
        !selectedDate.isBefore(entry.createdOn) && when (entry.kind) {
            EntryKind.HABIT -> (selectedDate == today && entry.isArchivedOn(today)) || entry.isScheduledOn(selectedDate) || (entry.isArchivedOn(selectedDate) && selectedDate in entry.completedDates)
            EntryKind.TASK -> (selectedDate == today && entry.isArchivedOn(today)) || entry.taskCompletedOn == selectedDate || (
                entry.taskCompletedOn == null && (
                    entry.dueDate == selectedDate ||
                        !selectedDate.isAfter(today) && entry.dueDate?.isBefore(selectedDate) == true ||
                        entry.dueDate == null && selectedDate == today
                    )
                )
        }
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle("Календарь", "История отметок")
        MonthCalendar(
            month = month,
            selectedDate = selectedDate,
            markedDates = markedDates,
            today = today,
            allowFuture = true,
            onMonthChange = onMonthChange,
            onDateSelect = onDateSelect,
        )
        Text(formatDate(selectedDate), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (entriesForDate.isEmpty()) {
            EmptyCard("На этот день записей нет", "Выбери другой день или добавь привычку.")
        } else {
            entriesForDate.forEach { entry ->
                val archived = entry.isArchivedOn(selectedDate)
                CompletionRow(
                    title = "${entry.iconKey ?: defaultIconKey(entry.kind)}  ${entry.title}",
                    subtitle = if (archived) "В архиве на выбранную дату" else if (entry.kind == EntryKind.HABIT) "Привычка" else "Разовое дело",
                    checked = isCompleteOn(entry, selectedDate),
                    enabled = !selectedDate.isAfter(today) && !archived,
                    containerColor = entrySurfaceColor(entry),
                    onToggle = { checked -> onToggle(entry, selectedDate, checked) },
                )
                if (entry.isArchivedOn(today) && selectedDate == today && !entry.willRestoreAfter(today)) {
                    TextButton(onClick = { onRestore(entry) }) { Text("Вернуть сегодня") }
                }
            }
        }
    }
}

@Composable
private fun EntryCalendarPage(
    entry: TrackerEntry,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onToggle: (LocalDate, Boolean) -> Unit,
    onMarkRange: (LocalDate, LocalDate) -> Unit,
) {
    var month by remember(entry.id) { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember(entry.id) { mutableStateOf(today) }
    var choosingRange by remember(entry.id) { mutableStateOf(false) }
    var rangeStart by remember(entry.id) { mutableStateOf<LocalDate?>(null) }
    var rangeEnd by remember(entry.id) { mutableStateOf<LocalDate?>(null) }
    val markedDates = if (entry.kind == EntryKind.HABIT) entry.completedDates else setOfNotNull(entry.taskCompletedOn)
    val scheduledCount = if (rangeStart != null && rangeEnd != null && entry.kind == EntryKind.HABIT) {
        val first = minOf(rangeStart!!, rangeEnd!!)
        val last = minOf(maxOf(rangeStart!!, rangeEnd!!), today)
        if (last.isBefore(first)) 0 else generateSequence(first) { date -> if (date < last) date.plusDays(1) else null }
            .count { entry.isScheduledOn(it) }
    } else 0

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "${entry.iconKey ?: defaultIconKey(entry.kind)}  ${if (entry.kind == EntryKind.HABIT) "Привычка" else "Разовое дело"}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MonthCalendar(
            month = month,
            selectedDate = selectedDate,
            markedDates = markedDates,
            today = today,
            rangeStart = if (choosingRange) rangeStart else null,
            rangeEnd = if (choosingRange) rangeEnd else null,
            allowFuture = entry.kind == EntryKind.TASK,
            isDateEnabled = { !it.isBefore(entry.createdOn) && (entry.kind == EntryKind.TASK || !it.isAfter(today)) },
            markerColor = entryAccentColor(entry),
            onMonthChange = { month = it },
            onDateSelect = { date ->
                selectedDate = date
                if (choosingRange) {
                    if (rangeStart == null || rangeEnd != null) {
                        rangeStart = date
                        rangeEnd = null
                    } else if (date.isBefore(rangeStart)) {
                        rangeEnd = rangeStart
                        rangeStart = date
                    } else {
                        rangeEnd = date
                    }
                }
            },
        )
        if (entry.kind == EntryKind.HABIT) {
            Text("Расписание: ${entry.daysForEditing().sortedBy { it.value }.joinToString { shortWeekday(it) }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = {
                    choosingRange = !choosingRange
                    rangeStart = null
                    rangeEnd = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (choosingRange) "Отмена выбора периода" else "Выбрать период") }
            if (!choosingRange) {
                TextButton(
                    onClick = {
                        rangeStart = today.minusDays(7)
                        rangeEnd = today.minusDays(1)
                        selectedDate = today.minusDays(1)
                        month = YearMonth.from(selectedDate)
                        choosingRange = true
                    },
                    enabled = !today.minusDays(1).isBefore(entry.createdOn),
                    modifier = Modifier.align(Alignment.End),
                ) { Text("Последние 7 дней") }
            }
            if (choosingRange) {
                val rangeText = when {
                    rangeStart == null -> "Выбери первый день периода"
                    rangeEnd == null -> "Теперь выбери последний день"
                    else -> "${formatDate(minOf(rangeStart!!, rangeEnd!!))} — ${formatDate(maxOf(rangeStart!!, rangeEnd!!))}"
                }
                Text(rangeText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rangeStart != null && rangeEnd != null) {
                    Text("В расписании попадает дней: $scheduledCount")
                    TextButton(
                        onClick = {
                            onMarkRange(rangeStart!!, rangeEnd!!)
                            choosingRange = false
                            rangeStart = null
                            rangeEnd = null
                        },
                        enabled = scheduledCount > 0,
                        modifier = Modifier.align(Alignment.End),
                    ) { Text("Отметить период") }
                }
            } else {
                Text(formatDate(selectedDate), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                CompletionRow(
                    title = "Выполнял(а) в этот день",
                    subtitle = if (entry.isScheduledOn(selectedDate)) "Можно исправить прошлую отметку" else "По расписанию это выходной",
                    checked = selectedDate in entry.completedDates,
                    enabled = entry.isScheduledOn(selectedDate),
                    containerColor = entrySurfaceColor(entry),
                    onToggle = { onToggle(selectedDate, it) },
                )
            }
        } else {
            Text(formatDate(selectedDate), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (entry.dueDate != null) Text("Срок: ${formatDate(entry.dueDate)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            CompletionRow(
                title = "Выполнено",
                subtitle = "Выбери дату выполнения дела",
                checked = entry.taskCompletedOn == selectedDate,
                enabled = !selectedDate.isAfter(today) && !selectedDate.isBefore(entry.createdOn),
                containerColor = entrySurfaceColor(entry),
                onToggle = { onToggle(selectedDate, it) },
            )
        }
    }
}

@Composable
private fun CompletionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    containerColor: Color? = null,
    onToggle: (Boolean) -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = containerColor ?: MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = enabled) { onToggle(!checked) }.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
            Checkbox(checked = checked, onCheckedChange = onToggle, enabled = enabled)
        }
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    selectedDate: LocalDate?,
    markedDates: Set<LocalDate>,
    today: LocalDate,
    rangeStart: LocalDate? = null,
    rangeEnd: LocalDate? = null,
    allowFuture: Boolean = false,
    isDateEnabled: ((LocalDate) -> Boolean)? = null,
    markerColor: Color? = null,
    onMonthChange: (YearMonth) -> Unit,
    onDateSelect: (LocalDate) -> Unit,
) {
    val locale = Locale.forLanguageTag("ru-RU")
    val monthLabel = month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Предыдущий месяц")
            }
            Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }, enabled = allowFuture || month < YearMonth.from(today)) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Следующий месяц")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { label ->
                Text(label, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
        val firstDay = month.atDay(1)
        val offset = firstDay.dayOfWeek.value - 1
        val cells = (0 until 42).map { index -> firstDay.plusDays((index - offset).toLong()) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date.monthValue != month.monthValue) {
                        Box(Modifier.weight(1f).height(44.dp))
                    } else {
                        val enabled = isDateEnabled?.invoke(date) ?: (allowFuture || !date.isAfter(today))
                        val low = rangeStart?.let { minOf(it, rangeEnd ?: it) }
                        val high = rangeStart?.let { maxOf(it, rangeEnd ?: it) }
                        val inRange = low != null && high != null && date >= low && date <= high
                        val isSelected = selectedDate == date
                        val background = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            inRange -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val foreground = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = { onDateSelect(date) },
                                enabled = enabled,
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = background,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text(date.dayOfMonth.toString(), color = if (enabled) foreground else MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
                                    if (date in markedDates) {
                                        Box(Modifier.size(4.dp).background(if (isSelected) MaterialTheme.colorScheme.onPrimary else markerColor ?: MaterialTheme.colorScheme.primary, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsPage(
    entries: List<TrackerEntry>,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val habits = entries.filter { it.kind == EntryKind.HABIT && !it.isArchivedOn(today) }
    val doneToday = entries.count { !it.isArchivedOn(today) && isCompleteOn(it, today) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Insights(entries, today)
        SectionTitle("Небольшой обзор", "Сегодня")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("Отмечено сегодня", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(doneToday.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        OutlinedButton(onClick = onOpenCalendar, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Открыть календарь отметок")
        }
        SectionTitle("Серии привычек", "")
        if (habits.isEmpty()) {
            EmptyCard("Пока нечего считать", "Добавь привычку, чтобы увидеть серию.")
        } else {
            habits.forEach { habit ->
                val streak = currentStreak(habit, today)
                val level = FlameTiers.current(streak)
                val next = FlameTiers.next(streak)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${habit.iconKey ?: "🌱"}  ${habit.title}", fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (level != null) Icon(Icons.Outlined.LocalFireDepartment, contentDescription = "Огонёк: ${level.name}", tint = Color(level.colorArgb))
                                Text("$streak дн.", color = level?.let { Color(it.colorArgb) } ?: MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            when {
                                next != null && level == null -> "До первого огонька: ${next.threshold - streak} дн."
                                next != null -> "${level?.name} · до уровня «${next.name}»: ${next.threshold - streak} дн."
                                else -> "Легендарная серия · максимальный уровень"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text("Уровни: 7 · 14 · 30 · 60 · 100 · 180 дней серии", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SyncPanel()
        SectionTitle("Резервная копия", "")
        Text(
            "При обновлении поверх старой версии записи сохраняются. Перед удалением приложения сохрани копию в файл.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
            Text("Сохранить копию в файл")
        }
        OutlinedButton(onClick = onImport, enabled = entries.isEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("Восстановить из файла")
        }
        Text(
            if (entries.isEmpty()) "Для восстановления выбери ранее сохранённый файл."
            else "Восстановление доступно только в пустом приложении. Файл копии хранится без пароля.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun SectionTitle(title: String, trailing: String) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (trailing.isNotBlank()) Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EntryCard(
    entry: TrackerEntry,
    subtitle: String,
    streak: Int? = null,
    completedToday: Boolean = false,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDrop: (Float) -> Unit,
    onAdjust: (Int) -> Unit,
    onArchive: (() -> Unit)? = null,
) {
    var drag by remember(entry.id) { mutableStateOf(0f) }
    val latestDrop by androidx.compose.runtime.rememberUpdatedState(onDrop)
    val tint by animateColorAsState(if (completedToday) MaterialTheme.colorScheme.secondaryContainer else entrySurfaceColor(entry).copy(alpha = .87f), label = "Карточка")
    val pulse = remember(entry.id) { Animatable(1f) }
    LaunchedEffect(completedToday) {
        if (completedToday) {
            pulse.snapTo(.76f)
            pulse.animateTo(1.15f,tween(180))
            pulse.animateTo(1f,tween(200))
        }
    }
    Card(
        modifier = Modifier.zIndex(if (drag != 0f) 2f else 0f).graphicsLayer { translationY = drag }
            .pointerInput(entry.id) {
                detectDragGesturesAfterLongPress(
                    onDragCancel = { drag = 0f },
                    onDragEnd = { latestDrop(drag); drag = 0f },
                    onDrag = { change, delta -> change.consume(); drag += delta.y }
                )
            }.shadow(if (completedToday) 7.dp else 2.dp, RoundedCornerShape(20.dp), spotColor = MaterialTheme.colorScheme.primary),
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = tint),
        border = if (completedToday) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(entry.iconKey ?: defaultIconKey(entry.kind), modifier = Modifier.padding(end = 12.dp), fontSize = 28.sp)
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(entry.title, fontWeight = FontWeight.SemiBold, textDecoration = if (completedToday) TextDecoration.LineThrough else null)
                if (completedToday) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.size(4.dp))
                        Text("Готово сегодня", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Text(listOf(entry.category, subtitle).filter { it.isNotBlank() }.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
            streak?.let { FlameTiers.current(it) }?.let { level ->
                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = "Огонёк: ${level.name}", tint = Color(level.colorArgb), modifier = Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value })
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Изменить") }
            if (onArchive != null) {
                IconButton(onClick = onArchive) { Icon(Icons.Outlined.Archive, contentDescription = "В архив с сегодняшнего дня") }
            }
        }
        if (entry.kind == EntryKind.HABIT && entry.goal > 1) {
            val amount = entry.countOn(LocalDate.now())
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onAdjust(-1) }, enabled = amount > 0) { Text("−") }
                Text("$amount / ${entry.goal} ${entry.unit}", Modifier.weight(1f), textAlign = TextAlign.Center)
                TextButton(onClick = { onAdjust(1) }, enabled = amount < entry.goal) { Text("+1") }
                if (entry.goal >= 20) {
                    val step = (entry.goal / 10).coerceAtLeast(2)
                    TextButton(onClick = { onAdjust(step) }, enabled = amount < entry.goal) { Text("+$step") }
                }
            }
        }
    }
}

private val reservedCompletionColors = setOf(0xFF689B70.toInt(), 0xFF36A89A.toInt())
private fun entryAccentColor(entry: TrackerEntry): Color = Color(
    entry.colorArgb?.takeUnless { it in reservedCompletionColors } ?: defaultColorArgb(entry.kind)
)

private fun defaultColorArgb(kind: EntryKind): Int = when (kind) {
    EntryKind.HABIT -> 0xFF8B72C7.toInt()
    EntryKind.TASK -> 0xFF6088C7.toInt()
}

private fun defaultIconKey(kind: EntryKind): String = if (kind == EntryKind.HABIT) "🌱" else "✅"

@Composable
private fun entrySurfaceColor(entry: TrackerEntry): Color = androidx.compose.ui.graphics.lerp(
    MaterialTheme.colorScheme.surface,
    entryAccentColor(entry),
    if (MaterialTheme.colorScheme.background == Color(0xFF111711)) 0.24f else 0.14f,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryFormDialog(
    initial: TrackerEntry?,
    onDismiss: () -> Unit,
    onSave: (String, EntryKind, Set<DayOfWeek>, LocalDate?, LocalDate, Int?, String?, Int?, Int, String, String) -> Unit,
) {
    val context = LocalContext.current
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var kind by remember(initial?.id) { mutableStateOf(initial?.kind ?: EntryKind.HABIT) }
    var days by remember(initial?.id) { mutableStateOf(initial?.daysForEditing() ?: DayOfWeek.values().toSet()) }
    var dueDate by remember(initial?.id) { mutableStateOf(initial?.dueDate) }
    var startDate by remember(initial?.id) { mutableStateOf(initial?.createdOn ?: LocalDate.now()) }
    var colorArgb by remember(initial?.id) { mutableStateOf(initial?.colorArgb?.takeUnless { it in reservedCompletionColors }) }
    var selectedIconKey by remember(initial?.id) { mutableStateOf(initial?.iconKey ?: defaultIconKey(initial?.kind ?: EntryKind.HABIT)) }
    var reminderMinuteOfDay by remember(initial?.id) { mutableStateOf(initial?.reminderMinuteOfDay) }
    var colorMenuOpen by remember(initial?.id) { mutableStateOf(false) }
    var iconMenuOpen by remember(initial?.id) { mutableStateOf(false) }
    var datePickerTarget by remember { mutableStateOf<EntryDatePickerTarget?>(null) }
    val dayLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    var goal by remember { mutableStateOf((initial?.goal ?: 1).toString()) }
    var unit by remember { mutableStateOf(initial?.unit.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    val canSave = title.isNotBlank() && (kind == EntryKind.TASK || days.isNotEmpty() && (goal.toIntOrNull() ?: 0) in 1..999999)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новая запись" else "Изменить запись") },
        text = {
            Column(modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название") },
                    singleLine = true,
                )
                if (initial == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = kind == EntryKind.HABIT, onClick = { kind = EntryKind.HABIT; selectedIconKey = "🌱"; colorArgb = null }, label = { Text("Привычка") })
                        FilterChip(selected = kind == EntryKind.TASK, onClick = { kind = EntryKind.TASK; selectedIconKey = "✅"; colorArgb = null }, label = { Text("Разовое дело") })
                    }
                } else {
                    Text(if (kind == EntryKind.HABIT) "Тип: привычка" else "Тип: разовое дело", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (kind == EntryKind.HABIT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(goal, { if (it.length <= 6 && it.all(Char::isDigit)) goal = it },
                            modifier = Modifier.weight(1f), singleLine = true, label = { Text("Цель") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(unit, { unit = it.take(18) }, modifier = Modifier.weight(1.3f),
                            singleLine = true, label = { Text("Единица") }, placeholder = { Text("стр., мл") })
                    }
                } else {
                    OutlinedTextField(category, { category = it.take(40) }, singleLine = true, label = { Text("Категория") }, placeholder = { Text("Учёба, дом…") })
                }
                Box {
                    OutlinedButton(onClick = { colorMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.size(18.dp).background(Color(colorArgb ?: defaultColorArgb(kind)), CircleShape))
                        Spacer(Modifier.size(8.dp))
                        Text("Цвет: ${if (colorArgb == null) "По умолчанию" else entryColorOptions.find { it.argb == colorArgb }?.name ?: "Сохранённый"}")
                        Spacer(Modifier.weight(1f))
                        Text("▾")
                    }
                    DropdownMenu(expanded = colorMenuOpen, onDismissRequest = { colorMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("По умолчанию") }, leadingIcon = { Box(Modifier.size(18.dp).background(Color(defaultColorArgb(kind)), CircleShape)) }, onClick = { colorArgb = null; colorMenuOpen = false })
                        entryColorOptions.forEach { option ->
                            DropdownMenuItem(text = { Text(option.name) }, leadingIcon = { Box(Modifier.size(18.dp).background(Color(option.argb), CircleShape)) }, onClick = { colorArgb = option.argb; colorMenuOpen = false })
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { iconMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${selectedIconKey}  Иконка: ${entryIconOptions.find { it.symbol == selectedIconKey }?.name ?: "Выбранная"}")
                        Spacer(Modifier.weight(1f))
                        Text("▾")
                    }
                    DropdownMenu(expanded = iconMenuOpen, onDismissRequest = { iconMenuOpen = false }) {
                        entryIconOptions.forEach { option ->
                            DropdownMenuItem(text = { Text("${option.symbol}  ${option.name}") }, onClick = { selectedIconKey = option.symbol; iconMenuOpen = false })
                        }
                    }
                }
                if (kind == EntryKind.HABIT) {
                    if (initial == null) {
                        OutlinedButton(onClick = { datePickerTarget = EntryDatePickerTarget.START_DATE }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Начать с: ${formatDate(startDate)}")
                        }
                        Text("Можно указать дату в прошлом и потом отметить выполненные дни в календаре.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Повторять в дни:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        DayOfWeek.values().forEachIndexed { index, day ->
                            val selected = day in days
                            Box(
                                modifier = Modifier.weight(1f).height(40.dp)
                                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp))
                                    .clickable { days = if (selected) days - day else days + day },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(dayLabels[index], style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    OutlinedButton(onClick = { datePickerTarget = EntryDatePickerTarget.DUE_DATE }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(dueDate?.let { "Срок: ${formatDate(it)}" } ?: "Добавить срок")
                    }
                    if (dueDate != null) {
                        TextButton(onClick = { dueDate = null }, modifier = Modifier.align(Alignment.End)) { Text("Убрать срок") }
                    }
                }
                OutlinedButton(
                    onClick = {
                        val hour = (reminderMinuteOfDay ?: 9 * 60) / 60
                        val minute = (reminderMinuteOfDay ?: 9 * 60) % 60
                        TimePickerDialog(context, { _, chosenHour, chosenMinute ->
                            reminderMinuteOfDay = chosenHour * 60 + chosenMinute
                        }, hour, minute, true).show()
                    },
                    enabled = kind == EntryKind.HABIT || dueDate != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(reminderMinuteOfDay?.let { "Напомнить в %02d:%02d".format(it / 60, it % 60) } ?: "Добавить напоминание")
                }
                if (reminderMinuteOfDay != null) {
                    TextButton(onClick = { reminderMinuteOfDay = null }, modifier = Modifier.align(Alignment.End)) { Text("Убрать напоминание") }
                }
                if (kind == EntryKind.TASK && dueDate == null) {
                    Text("Для напоминания о деле сначала выбери срок.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), kind, days, dueDate, startDate, colorArgb, selectedIconKey, reminderMinuteOfDay.takeIf { kind == EntryKind.HABIT || dueDate != null }, if (kind == EntryKind.HABIT) goal.toInt() else 1, if (kind == EntryKind.HABIT) unit.trim() else "", if (kind == EntryKind.TASK) category.trim() else "") },
                enabled = canSave,
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
    datePickerTarget?.let { target ->
        val initialDate = if (target == EntryDatePickerTarget.START_DATE) startDate else dueDate ?: LocalDate.now()
        var selectedDate by remember(target, initial?.id) { mutableStateOf(initialDate) }
        var month by remember(target, initial?.id) { mutableStateOf(YearMonth.from(initialDate)) }
        AlertDialog(
            onDismissRequest = { datePickerTarget = null },
            title = { Text(if (target == EntryDatePickerTarget.START_DATE) "Когда начал(а)?" else "Выбери срок") },
            text = {
                MonthCalendar(
                    month = month,
                    selectedDate = selectedDate,
                    markedDates = emptySet(),
                    today = LocalDate.now(),
                    allowFuture = target == EntryDatePickerTarget.DUE_DATE,
                    onMonthChange = { month = it },
                    onDateSelect = { selectedDate = it },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (target == EntryDatePickerTarget.START_DATE) startDate = minOf(selectedDate, LocalDate.now())
                    else dueDate = selectedDate
                    datePickerTarget = null
                }) { Text("Выбрать") }
            },
            dismissButton = { TextButton(onClick = { datePickerTarget = null }) { Text("Отмена") } },
        )
    }
}

private fun isCompleteOn(entry: TrackerEntry, date: LocalDate): Boolean = when (entry.kind) {
    EntryKind.HABIT -> date in entry.completedDates
    EntryKind.TASK -> entry.taskCompletedOn == date
}

private fun formatDate(date: LocalDate): String {
    val locale = Locale.forLanguageTag("ru-RU")
    return date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
}

private fun shortWeekday(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Пн"
    DayOfWeek.TUESDAY -> "Вт"
    DayOfWeek.WEDNESDAY -> "Ср"
    DayOfWeek.THURSDAY -> "Чт"
    DayOfWeek.FRIDAY -> "Пт"
    DayOfWeek.SATURDAY -> "Сб"
    DayOfWeek.SUNDAY -> "Вс"
}

@Composable
private fun ThemePickerDialog(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Оформление") },
        text = {
            Column {
                listOf(
                    ThemeMode.SYSTEM to "Как на телефоне",
                    ThemeMode.LIGHT to "Светлая",
                    ThemeMode.DARK to "Лесная",
                    ThemeMode.GRAPHITE to "Графит",
                    ThemeMode.COFFEE to "Кофе",
                    ThemeMode.AMOLED to "AMOLED",
                ).forEach { (mode, label) ->
                    TextButton(onClick = { onSelect(mode) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected == mode, onClick = { onSelect(mode) })
                            Text(label)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}
