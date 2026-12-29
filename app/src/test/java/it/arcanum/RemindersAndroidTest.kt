package it.arcanum

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.room.Room
import it.arcanum.domain.*
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemindersAndroidTest {
    private lateinit var app: Application
    private lateinit var manager: NotificationManager
    private lateinit var alarms: AlarmManager

    @Before fun prepare() {
        app = RuntimeEnvironment.getApplication()
        manager = app.getSystemService(NotificationManager::class.java)!!
        alarms = app.getSystemService(AlarmManager::class.java)!!
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Reminders.sync(app, World())
    }

    private fun task(offset: Long = -2): Task {
        val time = Instant.ofEpochMilli(System.currentTimeMillis() + offset * 60_000L).atZone(ZoneOffset.UTC)
        return Task(
            title = "Visita medica", date = time.toLocalDate().toString(), time = time.hour * 60 + time.minute,
            zone = "UTC", created = 0, reminders = listOf(0)
        )
    }

    @Test fun noDeliveryWithoutPermissionAndNoReplayAfterDismissal() {
        val world = World(tasks = listOf(task()))
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Reminders.sync(app, world)
        assertTrue(manager.activeNotifications.isEmpty())
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Reminders.sync(app, world)
        val note = manager.activeNotifications.single().notification
        assertEquals(Notification.VISIBILITY_PRIVATE, note.visibility)
        assertFalse(note.publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE).toString().contains("medica"))
        assertTrue(note.actions.all { it.isAuthenticationRequired })
        assertEquals(world.tasks.single().id, shadowOf(note.contentIntent).savedIntent.getStringExtra("taskId"))
        manager.cancelAll()
        Reminders.sync(app, world)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test fun overdueBatchProducesOneSummaryAndNoDuplicate() {
        val world = World(tasks = List(25) { task() })
        repeat(2) { Reminders.sync(app, world) }
        val notice = manager.activeNotifications.single()
        assertTrue(notice.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString().contains("25"))
        Reminders.sync(app, World())
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test fun exactAlarmUsesFallbackWhenPermissionChanges() {
        val world = World(settings = Settings(exact = true), tasks = listOf(task(30), task(45)))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        repeat(2) { Reminders.sync(app, world) }
        val schedule = shadowOf(alarms).scheduledAlarms
        assertEquals(2, schedule.size)
        assertEquals(0L, schedule.first().windowLengthMs)
        assertEquals(schedule.first().triggerAtMs + 120_000L, schedule.last().triggerAtMs)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        Reminders.sync(app, world)
        assertNotEquals(0L, shadowOf(alarms).scheduledAlarms.single().windowLengthMs)
        Reminders.sync(app, world.copy(tasks = emptyList()))
        assertTrue(shadowOf(alarms).scheduledAlarms.isEmpty())
    }

    @Test fun snoozeSurvivesRebootAndStaleCompletionIsRejected() = runBlocking {
        val t = task()
        val key = Key(t.id, t.date)
        val db = Room.inMemoryDatabaseBuilder(app, ArcanumDb::class.java).build()
        try {
            val store = Store(db) { Reminders.sync(app, it) }
            val receiver = RemindersReceiver()
            store.restore(World(tasks = listOf(t)), false)
            val note = manager.activeNotifications.single().notification
            val complete = shadowOf(note.actions[0].actionIntent).savedIntent
            val later = shadowOf(note.actions[1].actionIntent).savedIntent
            receiver.handle(app, later, store)
            assertTrue(manager.activeNotifications.isEmpty())
            val due = store.read().progressOf(key).snoozedUntil
            assertNotNull(due)
            alarms.cancelAll()
            val reopened = Store(db) { Reminders.sync(app, it) }
            receiver.handle(app, Intent(Intent.ACTION_BOOT_COMPLETED), reopened)
            assertEquals(due, shadowOf(alarms).scheduledAlarms.single().triggerAtMs)
            receiver.handle(app, complete, reopened)
            assertEquals(Status.OPEN, reopened.read().progressOf(key).status)
            assertTrue(reopened.read().entries.isEmpty())
        } finally {
            db.close()
        }
    }

    @Test fun advanceHabitReminderAllowsSnoozeButNotCompletion() = runBlocking {
        // Two days of notice keep this occurrence in the future even just after midnight.
        val lead = 2 * 24 * 60
        val habit = task(lead - 2L).copy(
            kind = Kind.HABIT, repeat = Repeat.DAILY, reminders = listOf(lead)
        )
        val key = Key(habit.id, habit.date)
        val db = Room.inMemoryDatabaseBuilder(app, ArcanumDb::class.java).build()
        try {
            val store = Store(db) { Reminders.sync(app, it) }
            val receiver = RemindersReceiver()
            store.restore(World(tasks = listOf(habit)), false)
            val note = manager.activeNotifications.single().notification
            val snooze = note.actions.single()
            assertEquals("Posticipa 10 min", snooze.title.toString())
            val later = shadowOf(snooze.actionIntent).savedIntent
            // An action kept from an older app version must be ignored, not throw.
            receiver.handle(app, Intent(later).setAction("it.arcanum.COMPLETE"), store)
            assertEquals(Status.OPEN, store.read().progressOf(key).status)
            assertTrue(store.read().entries.isEmpty())
            receiver.handle(app, later, store)
            assertNotNull(store.read().progressOf(key).snoozedUntil)
            assertTrue(manager.activeNotifications.isEmpty())
        } finally {
            db.close()
        }
    }

    @Test fun notificationAndAgendaPostOneReward() = runBlocking {
        val t = task()
        val key = Key(t.id, t.date)
        val db = Room.inMemoryDatabaseBuilder(app, ArcanumDb::class.java).build()
        try {
            val store = Store(db) { Reminders.sync(app, it) }
            store.restore(World(tasks = listOf(t)), false)
            val note = manager.activeNotifications.single().notification
            val complete = shadowOf(note.actions[0].actionIntent).savedIntent
            repeat(2) { RemindersReceiver().handle(app, complete, store) }
            assertEquals(Status.DONE, store.read().progressOf(key).status)
            assertTrue(manager.activeNotifications.isEmpty())
            val state = store.dispatch(Action.Complete(key))
            assertEquals(1, state.entries.size)
            assertEquals(20, state.profile.xp)
        } finally {
            db.close()
        }
    }

    @Test fun bindingEventShowsRiskAndCannotBeSnoozedPastGrace() = runBlocking {
        val t = task().copy(kind = Kind.EVENT, binding = true, grace = 5, duration = 60)
        val key = Key(t.id, t.date)
        val db = Room.inMemoryDatabaseBuilder(app, ArcanumDb::class.java).build()
        try {
            val store = Store(db) { Reminders.sync(app, it) }
            store.restore(World(tasks = listOf(t)), false)
            val note = manager.activeNotifications.single().notification
            assertEquals("scadenze", note.channelId)
            assertTrue(note.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("Appuntamento vincolante"))
            assertTrue(note.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("5 minuti di grazia"))
            assertEquals("Completa", note.actions.single().title.toString())
            val complete = shadowOf(note.actions.single().actionIntent).savedIntent
            val receiver = RemindersReceiver()
            receiver.handle(app, Intent(complete).setAction("it.arcanum.SNOOZE"), store)
            assertNull(store.read().progressOf(key).snoozedUntil)
            receiver.handle(app, complete, store)
            assertEquals(Status.DONE, store.read().progressOf(key).status)
            assertTrue(store.read().entries.isEmpty())
            assertTrue(manager.activeNotifications.isEmpty())
            assertEquals(Status.OPEN, store.dispatch(Action.Undo(key)).progressOf(key).status)
        } finally {
            db.close()
        }
    }
}
