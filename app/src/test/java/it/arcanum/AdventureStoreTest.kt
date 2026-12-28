package it.arcanum

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import it.arcanum.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdventureStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databaseName = "adventure-reopen.db"
    private lateinit var db: ArcanumDb

    @After fun close() {
        if (::db.isInitialized) db.close()
        context.deleteDatabase(databaseName)
    }

    @Test fun oldAgendaUnlocksTheCourtAndRoomRestoresAnInFlightProjectile() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, ArcanumDb::class.java).build()
        // The connection must stay alive in memory. Each Store starts with an empty state cache.
        exerciseReopens { Store(db) {} }
    }

    @Test fun victoryAndReceiptSurviveClosingTheDatabaseBetweenCommands() = runBlocking {
        exerciseReopens {
            if (::db.isInitialized) db.close()
            db = Room.databaseBuilder(context, ArcanumDb::class.java, databaseName).build()
            Store(db) {}
        }
    }

    private suspend fun exerciseReopens(open: () -> Store) {
        val agenda = open()
        val task = Task(title = "Leggere un capitolo", grade = 3)
        val key = Key(task.id, task.date)
        agenda.dispatch(Action.Save(task))
        val earned = agenda.dispatch(Action.Complete(key))

        // Version 1 already persisted tasks, progress and ledger in separate tables.
        // Recreate its profile payload, which had no adventure field.
        val header = checkNotNull(db.archive().header())
        val legacy = JsonObject(Json.parseToJsonElement(header.payload).jsonObject - "adventure")
        db.archive().upsert(header.copy(payload = legacy.toString()))

        val upgraded = open()
        val loaded = upgraded.read()
        assertEquals(earned.profile, loaded.profile)
        assertEquals(earned.tasks, loaded.tasks)
        assertEquals(earned.entries, loaded.entries)
        assertEquals(Status.DONE, loaded.progressOf(key).status)
        assertEquals(loaded.entries.single().id, loaded.progressOf(key).receiptId)
        assertTrue(loaded.hasRealCompletion)
        assertEquals(Adventure(), loaded.adventure)

        val migrated = upgraded.dispatch(Action.Reconcile)
        assertEquals(earned, migrated)
        assertEquals(8, migrated.adventure.noxXp)
        assertEquals(2, migrated.adventure.dew)
        assertEquals(1, migrated.adventure.sage)
        assertEquals(1, migrated.adventure.flower)
        val court = open()
        assertEquals(migrated, court.dispatch(Action.Reconcile))

        val start = Action.StartExpedition(id = "cortile-room")
        val initial = checkNotNull(court.dispatch(start).adventure.battle)
        assertFalse(initial.training)
        var frame = Combat.act(initial, Order.STRIKE)
        repeat(4) { frame = Combat.step(frame) }
        assertTrue(frame.bolts.isNotEmpty())
        val saved = court.dispatch(Action.SaveBattle(frame))
        val restored = open()
        val resumed = restored.read()
        assertEquals(saved, resumed)
        val checkpoint = checkNotNull(resumed.adventure.battle)
        assertEquals(frame, checkpoint)
        assertEquals(Combat.step(frame), Combat.step(checkpoint))

        // Finish both waves through the combat engine, without fabricating a terminal frame.
        var battle = checkpoint
        while (battle.outcome == Outcome.ACTIVE && battle.tick < 6_000) {
            if (battle.threat && battle.remaining == 8) battle = Combat.act(battle, Order.GUARD)
            battle = Combat.step(Combat.act(battle, Order.STRIKE))
        }
        assertEquals(Outcome.VICTORY, battle.outcome)
        val finish = Action.SaveBattle(battle)
        val won = restored.dispatch(finish)
        assertNull(won.adventure.battle)
        assertEquals(1, won.adventure.victories)
        assertEquals(Outcome.VICTORY, won.adventure.lastReport?.outcome)
        val receipt = won.entries.single { it.type == EntryType.EXPEDITION }
        assertEquals("expedition-" + start.id, receipt.id)
        assertTrue(receipt.gold > 0)
        assertEquals(migrated.profile.gold + receipt.gold, won.profile.gold)
        assertEquals(migrated.profile.xp + receipt.xp, won.profile.xp)

        val retry = open()
        assertEquals(won, retry.dispatch(finish))
        assertEquals(won, retry.dispatch(Action.SaveBattle(Combat.act(checkpoint, Order.RETREAT))))
        assertEquals(won, retry.dispatch(start))
        assertEquals(won, open().read())
    }
}
