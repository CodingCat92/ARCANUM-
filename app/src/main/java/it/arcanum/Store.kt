package it.arcanum

import android.content.Context
import androidx.room.*
import it.arcanum.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// The first schema has one local profile. Keep the aggregate header small, even for
// long histories. Calendar rows use the original occurrence date as their identity.
@Entity(tableName = "profile")
internal data class Header(@PrimaryKey val id: Int = 1, val payload: String)

@Entity(tableName = "tasks", indices = [Index("start")])
internal data class TaskRow(@PrimaryKey val id: String, val start: String, val payload: String)

@Entity(tableName = "progress", primaryKeys = ["taskId", "date"], indices = [Index("date")])
internal data class ProgressRow(val taskId: String, val date: String, val payload: String)

@Entity(tableName = "ledger", indices = [Index("at"), Index("taskId", "date")])
internal data class Movement(
    @PrimaryKey val id: String, val taskId: String, val date: String, val at: Long, val payload: String
)

@Dao
internal interface Archive {
    @Query("SELECT * FROM profile WHERE id=1") suspend fun header(): Header?
    @Query("SELECT * FROM tasks ORDER BY rowid") suspend fun tasks(): List<TaskRow>
    @Query("SELECT * FROM progress ORDER BY rowid") suspend fun progress(): List<ProgressRow>
    @Query("SELECT * FROM ledger ORDER BY rowid") suspend fun ledger(): List<Movement>

    @Upsert suspend fun upsert(value: Header)
    @Upsert suspend fun saveTasks(values: List<TaskRow>)
    @Upsert suspend fun saveProgress(values: List<ProgressRow>)
    @Upsert suspend fun saveEntries(values: List<Movement>)
    @Query("DELETE FROM tasks WHERE id=:id") suspend fun deleteTask(id: String)
    @Query("DELETE FROM progress WHERE taskId=:id AND date=:date")
    suspend fun deleteProgress(id: String, date: String)
    @Query("DELETE FROM ledger WHERE id=:id") suspend fun deleteEntry(id: String)
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM progress") suspend fun clearProgress()
    @Query("DELETE FROM ledger") suspend fun clearEntries()
}

@Database(
    entities = [Header::class, TaskRow::class, ProgressRow::class, Movement::class],
    version = 1, exportSchema = true
)
internal abstract class ArcanumDb : RoomDatabase() {
    abstract fun archive(): Archive
}

private val codec = Json { encodeDefaults = true }

// Android reads a row through a finite CursorWindow. Reject an oversized row
// inside the Room transaction instead of discovering it on the next launch.
private inline fun <reified T> rowPayload(value: T): String {
    val json = codec.encodeToString(value)
    require(json.encodeToByteArray().size <= 1024 * 1024) {
        "Voce o elenco delle sospensioni troppo grande. Operazione annullata."
    }
    return json
}

private suspend fun Archive.load(): World {
    val h = header() ?: return World()
    return codec.decodeFromString<World>(h.payload).copy(
        tasks = tasks().map { codec.decodeFromString<Task>(it.payload) },
        progress = progress().map { codec.decodeFromString<Progress>(it.payload) },
        entries = ledger().map { codec.decodeFromString<Entry>(it.payload) }
    )
}

private suspend fun <T, K> diff(
    old: List<T>, next: List<T>, key: (T) -> K, delete: suspend (K) -> Unit, save: suspend (List<T>) -> Unit
) {
    if (old === next) return
    val previous = old.associateBy(key).toMutableMap()
    val updates = next.filter { previous.remove(key(it)) != it }
    for (id in previous.keys) delete(id)
    if (updates.isNotEmpty()) save(updates)
}

private suspend fun Archive.write(old: World?, next: World) {
    if (old == null) {
        clearTasks()
        clearProgress()
        clearEntries()
    }
    upsert(Header(payload = rowPayload(next.copy(
        tasks = emptyList(), progress = emptyList(), entries = emptyList()
    ))))
    diff(old?.tasks.orEmpty(), next.tasks, Task::id, ::deleteTask) { list ->
        saveTasks(list.map { TaskRow(it.id, it.date, rowPayload(it)) })
    }
    diff(old?.progress.orEmpty(), next.progress, Progress::key, { deleteProgress(it.taskId, it.date) }) { list ->
        saveProgress(list.map { ProgressRow(it.key.taskId, it.key.date, rowPayload(it)) })
    }
    diff(old?.entries.orEmpty(), next.entries, Entry::id, ::deleteEntry) { list ->
        saveEntries(list.map { Movement(it.id, it.key.taskId, it.key.date, it.at, rowPayload(it)) })
    }
}

/** One writer shared by the activity and receivers, including notification actions. */
class Store internal constructor(
    private val db: ArcanumDb, private val sync: (World) -> Unit
) {
    private val mutex = Mutex()
    private val current = MutableStateFlow<World?>(null)
    val state = current.asStateFlow()
    private val failure = MutableStateFlow(false)
    val schedulingFailed = failure.asStateFlow()

    suspend fun read(): World = current.value ?: update { it }

    suspend fun dispatch(action: Action): World = dispatchIf(action) { true }

    suspend fun dispatchIf(action: Action, guard: (World) -> Boolean): World = update(checkpoint = action is Action.SaveBattle && action.battle.outcome == Outcome.ACTIVE) {
        if (guard(it)) Engine.apply(it, action, System.currentTimeMillis()) else it
    }

    // Check stale selections and consent under the same lock as notifications.
    internal suspend fun applyPlan(plan: PlanPreview, consent: Boolean): World = update {
        plan.applyTo(it, System.currentTimeMillis(), consent)
    }

    suspend fun restore(imported: World, onlyCalendar: Boolean): World = update(replace = true) {
        if (onlyCalendar) Backup.personal(imported, it) else imported
    }

    suspend fun erase(): World = update(replace = true) { World() }

    // Publish only after commit. Cancellation (e.g. rotation) must never leave the
    // process reading a stale profile after Room has already committed.
    private suspend fun update(replace: Boolean = false, checkpoint: Boolean = false, change: (World) -> World): World =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                withContext(NonCancellable) write@ {
                    val old = current.value ?: db.withTransaction { db.archive().load() }
                    val next = change(old)
                    if (old != next || replace) {
                        db.withTransaction { db.archive().write(if (replace) null else old, next) }
                    }
                    current.value = next
                    // AlarmManager is external to Room. Failure is visible and retried on resume.
                    if (checkpoint && old.tasks == next.tasks && old.progress == next.progress) {
                        return@write next
                    }
                    failure.value = try {
                        sync(next)
                        false
                    } catch (_: Exception) {
                        true
                    }
                    next
                }
            }
        }

    companion object {
        @Volatile private var instance: Store? = null
        fun get(context: Context): Store = instance ?: synchronized(this) {
            val app = context.applicationContext
            instance ?: Store(
                Room.databaseBuilder(app, ArcanumDb::class.java, "arcanum.db").build()
            ) { Reminders.sync(app, it) }.also { instance = it }
        }
    }
}
