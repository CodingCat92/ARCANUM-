package it.arcanum

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import it.arcanum.domain.*
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: ArcanumDb
    private val task = Task(title = "Leggere un capitolo", grade = 3)
    private val key = Key(task.id, task.date)

    private fun open(sync: (World) -> Unit = {}): Store {
        if (::db.isInitialized) db.close()
        db = Room.databaseBuilder(context, ArcanumDb::class.java, "probe.db").build()
        return Store(db, sync)
    }

    @After fun close() {
        if (::db.isInitialized) db.close()
        context.deleteDatabase("probe.db")
    }

    @Test fun concurrentCompletionAndUndoRemainUniqueAcrossReopens() = runBlocking {
        val saved = open().dispatch(Action.Save(task))
        val store = open()
        assertEquals(saved, store.read())
        coroutineScope {
            List(2) { async(Dispatchers.IO) { store.dispatch(Action.Complete(key)) } }.awaitAll()
        }
        val earned = store.read()
        assertEquals(40, earned.profile.xp)
        assertEquals(112, earned.profile.gold)
        assertEquals(EntryType.REWARD, earned.entries.single().type)
        val reopened = open()
        assertEquals(earned, reopened.read())
        reopened.dispatch(Action.Undo(key))
        reopened.dispatch(Action.Undo(key))
        val undone = open().read()
        assertEquals(Status.OPEN, undone.progressOf(key).status)
        assertEquals(saved.profile, undone.profile)
        assertEquals(listOf(EntryType.REWARD, EntryType.UNDO), undone.entries.map { it.type })
        assertEquals(earned.entries.single().id, undone.entries.last().reference)
    }

    @Test fun failedLedgerInsertRollsBackProfileAndProgress() = runBlocking {
        val store = open()
        val saved = store.dispatch(Action.Save(task))
        withContext(Dispatchers.IO) {
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER stop_entry BEFORE INSERT ON ledger BEGIN SELECT RAISE(ABORT, 'stop'); END"
            )
        }
        val result = runCatching { store.dispatch(Action.Complete(key)) }
        assertTrue("Unexpected outcome: $result", result.exceptionOrNull() is SQLiteException)
        assertEquals(saved, store.state.value)
        assertEquals(saved, open().read())
    }

    @Test fun oversizeRestoreLeavesTheOriginalDatabaseReadable() = runBlocking {
        val store = open()
        val saved = store.dispatch(Action.Save(task))
        val oversized = World(tasks = listOf(task.copy(notes = "à".repeat(530_000))))
        val result = runCatching { store.restore(oversized, onlyCalendar = false) }
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(saved, open().read())
    }

    @Test fun schedulerFailureDoesNotLoseACommittedTask() = runBlocking {
        val store = open { error("AlarmManager indisponibile") }
        val saved = store.dispatch(Action.Save(task))
        assertTrue(store.schedulingFailed.value)
        val reopened = open()
        assertEquals(saved, reopened.read())
        assertFalse(reopened.schedulingFailed.value)
    }

    @Test fun completeAndCalendarOnlyRestoreSurviveRestart() = runBlocking {
        val store = open()
        store.dispatch(Action.Save(task))
        val copy = store.dispatch(Action.Complete(key))
        store.erase()
        val empty = open()
        assertEquals(World(), empty.read())
        empty.restore(copy, onlyCalendar = true)
        val merged = open()
        val personal = merged.read()
        assertTrue(personal.entries.isEmpty())
        assertEquals(Profile(), personal.profile)
        assertTrue(personal.progressOf(key).imported)
        assertEquals(Status.DONE, personal.progressOf(key).status)
        merged.restore(copy, onlyCalendar = false)
        assertEquals(copy, open().read())
    }
}
