package ru.codex.habittracker.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.LocalDate

private const val BACKUP_FORMAT = "chekopotam-backup"
private const val BACKUP_VERSION = 1
private const val MAX_BACKUP_BYTES = 16 * 1024 * 1024

class BackupManager(context: Context) {
    private val appContext = context.applicationContext
    private val database = TrackerDatabase.get(appContext)
    private val dao = database.trackerDao()
    private val themePreferences = ThemePreferences(appContext)

    private suspend fun readSnapshot() = database.withTransaction {
            BackupSnapshot(
                entries = dao.allEntries(),
                schedules = dao.allSchedules(),
                completions = dao.allCompletions(),
                statuses = dao.allStatuses(),
                theme = themePreferences.mode.first(),
            )
        }
    suspend fun sync(host: String, secret: String): Int = withContext(Dispatchers.IO) {
        val original = readSnapshot()
        val prefs = appContext.getSharedPreferences("pc-sync", Context.MODE_PRIVATE)
        val (requestId, response) = exchange(host, secret, original.toJson(), prefs.getString("lastReply", null))
        val merged = BackupSnapshot.fromJson(response)
        if (original == merged) {
            prefs.edit().putString("lastReply", requestId).putString("host", host).commit()
            return@withContext original.entries.size
        }
        val old = original.entries.associateBy { it.id }
        require(merged.entries.map { it.id }.containsAll(old.keys))
        database.withTransaction {
            check(readSnapshot() == original) { "Во время обмена записи изменились. Повтори синхронизацию." }
            merged.entries.forEach {
                if (it.id in old) dao.updateEntry(it) else dao.insertEntry(it)
            }
            val removed = original.completions.toSet() - merged.completions.toSet()
            removed.forEach { dao.deleteCompletion(it.entryId, it.date) }
            merged.completions.forEach { dao.saveCompletion(it) }
            merged.schedules.forEach { dao.saveSchedule(it) }
            merged.statuses.forEach { dao.saveStatusChange(it) }
        }
        prefs.edit().putString("lastReply", requestId).putString("host", host).commit()
        merged.entries.size
    }

    suspend fun exportTo(uri: Uri): Int = withContext(Dispatchers.IO) {
        val snapshot = readSnapshot()
        val bytes = snapshot.toJson().toString().toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BACKUP_BYTES) { "Копия слишком большая для сохранения" }
        val output = appContext.contentResolver.openOutputStream(uri, "wt")
            ?: error("Не удалось открыть файл для сохранения")
        output.use { it.write(bytes) }
        snapshot.entries.size
    }

    suspend fun importFrom(uri: Uri): Int = withContext(Dispatchers.IO) {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("Не удалось открыть файл копии")
        val text = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                require(output.size() + read <= MAX_BACKUP_BYTES) { "Файл копии слишком большой" }
                output.write(buffer, 0, read)
            }
            output.toString(Charsets.UTF_8.name())
        }
        val snapshot = try {
            BackupSnapshot.fromJson(JSONObject(text))
        } catch (error: Exception) {
            throw IllegalArgumentException("Файл копии повреждён или имеет неподдерживаемый формат", error)
        }
        database.withTransaction {
            check(dao.countEntries() == 0) { "Восстановление доступно только в пустом приложении" }
            snapshot.entries.forEach { dao.insertEntry(it) }
            snapshot.schedules.forEach { dao.saveSchedule(it) }
            snapshot.completions.forEach { dao.saveCompletion(it) }
            snapshot.statuses.forEach { dao.saveStatusChange(it) }
        }
        themePreferences.setMode(snapshot.theme)
        snapshot.entries.size
    }
}

private data class BackupSnapshot(
    val entries: List<EntryEntity>,
    val schedules: List<HabitScheduleEntity>,
    val completions: List<HabitCompletionEntity>,
    val statuses: List<EntryStatusEntity>,
    val theme: ThemeMode,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("format", BACKUP_FORMAT)
        put("version", BACKUP_VERSION)
        put("theme", theme.name)
        put("entries", JSONArray().apply {
            entries.forEach { entry -> add(JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("kind", entry.kind)
                put("createdOn", entry.createdOn)
                put("dueDate", entry.dueDate ?: JSONObject.NULL)
                put("taskCompletedOn", entry.taskCompletedOn ?: JSONObject.NULL)
                put("colorArgb", entry.colorArgb ?: JSONObject.NULL)
                put("tags", entry.tags ?: JSONObject.NULL)
                put("iconKey", entry.iconKey ?: JSONObject.NULL)
                put("reminderMinuteOfDay", entry.reminderMinuteOfDay ?: JSONObject.NULL)
            }) }
        })
        put("schedules", JSONArray().apply {
            schedules.forEach { schedule -> add(JSONObject().apply {
                put("entryId", schedule.entryId)
                put("effectiveFrom", schedule.effectiveFrom)
                put("weekdaysMask", schedule.weekdaysMask)
            }) }
        })
        put("completions", JSONArray().apply {
            completions.forEach { completion -> add(JSONObject().apply {
                put("entryId", completion.entryId)
                put("date", completion.date)
            }) }
        })
        put("statuses", JSONArray().apply {
            statuses.forEach { status -> add(JSONObject().apply {
                put("entryId", status.entryId)
                put("effectiveFrom", status.effectiveFrom)
                put("archived", status.archived)
            }) }
        })
    }

    companion object {
        fun fromJson(root: JSONObject): BackupSnapshot {
            require(root.getString("format") == BACKUP_FORMAT)
            require(root.getInt("version") == BACKUP_VERSION)
            val theme = ThemeMode.valueOf(root.getString("theme"))
            val entries = root.getJSONArray("entries").mapObjects { item ->
                EntryEntity(
                    id = item.getLong("id"),
                    title = item.getString("title"),
                    kind = item.getString("kind"),
                    createdOn = item.getLong("createdOn"),
                    dueDate = item.nullableLong("dueDate"),
                    taskCompletedOn = item.nullableLong("taskCompletedOn"),
                    colorArgb = item.nullableInt("colorArgb"),
                    tags = item.nullableString("tags"),
                    iconKey = item.nullableString("iconKey"),
                    reminderMinuteOfDay = item.nullableInt("reminderMinuteOfDay"),
                )
            }
            val schedules = root.getJSONArray("schedules").mapObjects { item ->
                HabitScheduleEntity(item.getLong("entryId"), item.getLong("effectiveFrom"), item.getInt("weekdaysMask"))
            }
            val completions = root.getJSONArray("completions").mapObjects { item ->
                HabitCompletionEntity(item.getLong("entryId"), item.getLong("date"))
            }
            val statuses = root.getJSONArray("statuses").mapObjects { item ->
                EntryStatusEntity(item.getLong("entryId"), item.getLong("effectiveFrom"), item.getBoolean("archived"))
            }
            val ids = entries.map { it.id }.toSet()
            require(ids.size == entries.size && ids.all { it > 0 })
            require(entries.all { entry ->
                entry.title.isNotBlank() && entry.kind in EntryKind.entries.map { it.name } &&
                    entry.reminderMinuteOfDay?.let { it in 0..1439 } != false &&
                    validDate(entry.createdOn) && entry.dueDate?.let(::validDate) != false &&
                    entry.taskCompletedOn?.let(::validDate) != false
            })
            require(schedules.all { it.entryId in ids && validDate(it.effectiveFrom) && it.weekdaysMask in 0..127 })
            require(completions.all { it.entryId in ids && validDate(it.date) })
            require(statuses.all { it.entryId in ids && validDate(it.effectiveFrom) })
            require(schedules.distinctBy { it.entryId to it.effectiveFrom }.size == schedules.size)
            require(completions.distinctBy { it.entryId to it.date }.size == completions.size)
            require(statuses.distinctBy { it.entryId to it.effectiveFrom }.size == statuses.size)
            return BackupSnapshot(entries, schedules, completions, statuses, theme)
        }
    }
}

private fun JSONArray.add(value: JSONObject) { put(value) }

private inline fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
    (0 until length()).map { transform(getJSONObject(it)) }

private fun JSONObject.nullableLong(name: String): Long? = if (isNull(name)) null else getLong(name)
private fun JSONObject.nullableInt(name: String): Int? = if (isNull(name)) null else getInt(name)
private fun JSONObject.nullableString(name: String): String? = if (isNull(name)) null else getString(name)
private fun validDate(epochDay: Long): Boolean = runCatching { LocalDate.ofEpochDay(epochDay) }.isSuccess
