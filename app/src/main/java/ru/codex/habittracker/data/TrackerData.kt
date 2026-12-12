package ru.codex.habittracker.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.withTransaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.LocalDate

@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String,
    val createdOn: Long,
    val dueDate: Long? = null,
    val taskCompletedOn: Long? = null,
    val colorArgb: Int? = null,
    val tags: String? = null,
    val iconKey: String? = null,
    val reminderMinuteOfDay: Int? = null,
)

@Entity(
    tableName = "habit_schedules",
    primaryKeys = ["entryId", "effectiveFrom"],
    foreignKeys = [ForeignKey(entity = EntryEntity::class, parentColumns = ["id"], childColumns = ["entryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("entryId")],
)
data class HabitScheduleEntity(
    val entryId: Long,
    val effectiveFrom: Long,
    val weekdaysMask: Int,
)

@Entity(
    tableName = "habit_completions",
    primaryKeys = ["entryId", "date"],
    foreignKeys = [ForeignKey(entity = EntryEntity::class, parentColumns = ["id"], childColumns = ["entryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("entryId")],
)
data class HabitCompletionEntity(
    val entryId: Long,
    val date: Long,
)

@Entity(
    tableName = "entry_status_changes",
    primaryKeys = ["entryId", "effectiveFrom"],
    foreignKeys = [ForeignKey(entity = EntryEntity::class, parentColumns = ["id"], childColumns = ["entryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("entryId")],
)
data class EntryStatusEntity(
    val entryId: Long,
    val effectiveFrom: Long,
    val archived: Boolean,
)

@Dao
interface TrackerDao {
    @Query("SELECT COUNT(*) FROM entries")
    suspend fun countEntries(): Int

    @Query("SELECT * FROM entries ORDER BY id")
    suspend fun allEntries(): List<EntryEntity>

    @Query("SELECT * FROM habit_schedules ORDER BY entryId, effectiveFrom")
    suspend fun allSchedules(): List<HabitScheduleEntity>

    @Query("SELECT * FROM habit_completions ORDER BY entryId, date")
    suspend fun allCompletions(): List<HabitCompletionEntity>

    @Query("SELECT * FROM entry_status_changes ORDER BY entryId, effectiveFrom")
    suspend fun allStatuses(): List<EntryStatusEntity>

    @Query("SELECT * FROM entries ORDER BY createdOn, id")
    fun observeEntries(): Flow<List<EntryEntity>>

    @Query("SELECT * FROM habit_schedules ORDER BY entryId, effectiveFrom")
    fun observeSchedules(): Flow<List<HabitScheduleEntity>>

    @Query("SELECT * FROM habit_completions ORDER BY entryId, date")
    fun observeCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM entry_status_changes ORDER BY entryId, effectiveFrom")
    fun observeStatusChanges(): Flow<List<EntryStatusEntity>>

    @Insert
    suspend fun insertEntry(entry: EntryEntity): Long

    @Update
    suspend fun updateEntry(entry: EntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSchedule(schedule: HabitScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveStatusChange(change: EntryStatusEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE entryId = :entryId AND date = :date")
    suspend fun deleteCompletion(entryId: Long, date: Long)

    @Query("UPDATE entries SET taskCompletedOn = :completedOn WHERE id = :entryId")
    suspend fun setTaskCompletion(entryId: Long, completedOn: Long?)

    @Query("SELECT * FROM habit_schedules WHERE entryId = :entryId ORDER BY effectiveFrom")
    suspend fun getSchedules(entryId: Long): List<HabitScheduleEntity>

    @Query("SELECT * FROM entries WHERE id = :entryId")
    suspend fun getEntry(entryId: Long): EntryEntity?

    @Transaction
    suspend fun create(entry: EntryEntity, schedule: HabitScheduleEntity?): Long {
        val id = insertEntry(entry)
        if (schedule != null) saveSchedule(schedule.copy(entryId = id))
        return id
    }

    @Transaction
    suspend fun update(entry: EntryEntity, schedule: HabitScheduleEntity?) {
        updateEntry(entry)
        if (schedule != null) saveSchedule(schedule)
    }
}

@Database(
    entities = [EntryEntity::class, HabitScheduleEntity::class, HabitCompletionEntity::class, EntryStatusEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class TrackerDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao

    companion object {
        @Volatile private var instance: TrackerDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN colorArgb INTEGER")
                db.execSQL("ALTER TABLE entries ADD COLUMN tags TEXT")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN iconKey TEXT")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN reminderMinuteOfDay INTEGER")
            }
        }

        fun get(context: Context): TrackerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                TrackerDatabase::class.java,
                "habit-tracker.db",
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { instance = it }
        }
    }
}

enum class EntryKind { HABIT, TASK }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ScheduleVersion(val effectiveFrom: LocalDate, val days: Set<DayOfWeek>)
data class StatusVersion(val effectiveFrom: LocalDate, val archived: Boolean)

data class TrackerEntry(
    val id: Long,
    val title: String,
    val kind: EntryKind,
    val createdOn: LocalDate,
    val dueDate: LocalDate?,
    val taskCompletedOn: LocalDate?,
    val colorArgb: Int?,
    val tags: Set<String>,
    val iconKey: String?,
    val reminderMinuteOfDay: Int?,
    val completedDates: Set<LocalDate>,
    val schedules: List<ScheduleVersion>,
    val statuses: List<StatusVersion>,
) {
    fun isArchivedOn(date: LocalDate): Boolean = statuses.lastOrNull { !it.effectiveFrom.isAfter(date) }?.archived ?: false

    fun willRestoreAfter(date: LocalDate): Boolean = statuses.lastOrNull()?.let { !it.archived && it.effectiveFrom.isAfter(date) } == true

    fun isScheduledOn(date: LocalDate): Boolean {
        if (kind != EntryKind.HABIT || date.isBefore(createdOn) || isArchivedOn(date)) return false
        val schedule = schedules.lastOrNull { !it.effectiveFrom.isAfter(date) } ?: return false
        return date.dayOfWeek in schedule.days
    }

    fun daysForEditing(): Set<DayOfWeek> = schedules.lastOrNull()?.days ?: DayOfWeek.values().toSet()
}

class TrackerRepository(private val database: TrackerDatabase) {
    private val dao = database.trackerDao()

    fun observeEntries(): Flow<List<TrackerEntry>> = combine(
        dao.observeEntries(),
        dao.observeSchedules(),
        dao.observeCompletions(),
        dao.observeStatusChanges(),
    ) { entries, schedules, completions, statuses ->
        val schedulesByEntry = schedules.groupBy { it.entryId }
        val completionsByEntry = completions.groupBy { it.entryId }
        val statusesByEntry = statuses.groupBy { it.entryId }
        entries.map { entity ->
            TrackerEntry(
                id = entity.id,
                title = entity.title,
                kind = EntryKind.valueOf(entity.kind),
                createdOn = LocalDate.ofEpochDay(entity.createdOn),
                dueDate = entity.dueDate?.let(LocalDate::ofEpochDay),
                taskCompletedOn = entity.taskCompletedOn?.let(LocalDate::ofEpochDay),
                colorArgb = entity.colorArgb,
                tags = entity.tags.orEmpty().split('|').filter(String::isNotBlank).toSet(),
                iconKey = entity.iconKey,
                reminderMinuteOfDay = entity.reminderMinuteOfDay,
                completedDates = completionsByEntry[entity.id].orEmpty().map { LocalDate.ofEpochDay(it.date) }.toSet(),
                schedules = schedulesByEntry[entity.id].orEmpty().map {
                    ScheduleVersion(LocalDate.ofEpochDay(it.effectiveFrom), decodeWeekdays(it.weekdaysMask))
                },
                statuses = statusesByEntry[entity.id].orEmpty().map {
                    StatusVersion(LocalDate.ofEpochDay(it.effectiveFrom), it.archived)
                },
            )
        }
    }

    suspend fun create(
        title: String,
        kind: EntryKind,
        days: Set<DayOfWeek>,
        dueDate: LocalDate?,
        startDate: LocalDate,
        colorArgb: Int?,
        iconKey: String?,
        reminderMinuteOfDay: Int?,
    ) {
        val entry = EntryEntity(
            title = title,
            kind = kind.name,
            createdOn = startDate.toEpochDay(),
            dueDate = dueDate?.toEpochDay(),
            colorArgb = colorArgb,
            iconKey = iconKey,
            reminderMinuteOfDay = reminderMinuteOfDay,
        )
        val schedule = if (kind == EntryKind.HABIT) {
            HabitScheduleEntity(0, startDate.toEpochDay(), encodeWeekdays(days))
        } else null
        database.withTransaction { dao.create(entry, schedule) }
    }

    suspend fun update(
        entry: TrackerEntry,
        title: String,
        kind: EntryKind,
        days: Set<DayOfWeek>,
        dueDate: LocalDate?,
        colorArgb: Int?,
        iconKey: String?,
        reminderMinuteOfDay: Int?,
    ) {
        val updated = EntryEntity(
            id = entry.id,
            title = title,
            kind = kind.name,
            createdOn = entry.createdOn.toEpochDay(),
            dueDate = dueDate?.toEpochDay(),
            taskCompletedOn = entry.taskCompletedOn?.toEpochDay(),
            colorArgb = colorArgb,
            tags = entry.tags.takeIf { kind == EntryKind.HABIT }?.joinToString("|"),
            iconKey = iconKey,
            reminderMinuteOfDay = reminderMinuteOfDay,
        )
        val schedule = if (kind == EntryKind.HABIT && (entry.kind != EntryKind.HABIT || days != entry.daysForEditing())) {
            HabitScheduleEntity(entry.id, LocalDate.now().plusDays(1).toEpochDay(), encodeWeekdays(days))
        } else null
        database.withTransaction { dao.update(updated, schedule) }
    }

    suspend fun setCompletion(entry: TrackerEntry, date: LocalDate, checked: Boolean) {
        if (date.isAfter(LocalDate.now()) || entry.isArchivedOn(date) || date.isBefore(entry.createdOn)) return
        when (entry.kind) {
            EntryKind.HABIT -> {
                if (!entry.isScheduledOn(date)) return
                if (checked) dao.saveCompletion(HabitCompletionEntity(entry.id, date.toEpochDay()))
                else dao.deleteCompletion(entry.id, date.toEpochDay())
            }
            EntryKind.TASK -> {
                val completion = if (checked) date.toEpochDay() else entry.taskCompletedOn
                    ?.takeUnless { it == date }?.toEpochDay()
                dao.setTaskCompletion(entry.id, completion)
            }
        }
    }

    suspend fun setHabitCompletionRange(entry: TrackerEntry, start: LocalDate, end: LocalDate) {
        if (entry.kind != EntryKind.HABIT) return
        val first = minOf(start, end)
        val last = minOf(maxOf(start, end), LocalDate.now())
        if (last.isBefore(first)) return
        database.withTransaction {
            var date = first
            while (!date.isAfter(last)) {
                if (entry.isScheduledOn(date)) {
                    dao.saveCompletion(HabitCompletionEntity(entry.id, date.toEpochDay()))
                }
                date = date.plusDays(1)
            }
        }
    }

    suspend fun archive(entry: TrackerEntry) {
        dao.saveStatusChange(EntryStatusEntity(entry.id, LocalDate.now().toEpochDay(), true))
    }

    suspend fun restore(entry: TrackerEntry) {
        val today = LocalDate.now()
        database.withTransaction {
            dao.saveStatusChange(EntryStatusEntity(entry.id, today.toEpochDay(), false))
            if (entry.kind == EntryKind.HABIT) {
                dao.saveSchedule(HabitScheduleEntity(entry.id, today.toEpochDay(), encodeWeekdays(entry.daysForEditing())))
            }
        }
    }
}

private fun encodeWeekdays(days: Set<DayOfWeek>): Int = days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

private fun decodeWeekdays(mask: Int): Set<DayOfWeek> = DayOfWeek.values().filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()
