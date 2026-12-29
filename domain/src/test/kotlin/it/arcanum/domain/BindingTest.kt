package it.arcanum.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class BindingTest {
    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()
    private val morning = at("2026-03-28T07:00:00Z")
    private val limit = at("2026-03-28T17:10:00Z")
    private val tomorrow = at("2026-03-29T16:10:00Z") // Europe/Rome switches to summer time
    private val event = Task(
        id = "lesson", title = "Lezione", kind = Kind.EVENT, grade = 3,
        date = "2026-03-28", time = 18 * 60, zone = "Europe/Rome", duration = 90,
        binding = true, grace = 10, created = morning
    )
    private val key = Key(event.id, event.date)
    private val next = key.copy(date = "2026-03-29")
    private val initial = World(profile = Profile(zone = event.zone, xp = 200, bestLevel = 2))
    private fun World.act(action: Action, now: Long) = Engine.apply(this, action, now)
    private fun start(t: Task = event, now: Long = morning) = initial.act(Action.Save(t), now)
    private fun World.reload() = Json.decodeFromString<World>(Json.encodeToString(this)).also { Engine.validate(it) }

    @Test fun allKindsRequireAnExplicitTimeAndDateOnlyWhenBinding() {
        for (kind in Kind.entries) {
            val t = event.copy(kind = kind)
            Engine.validate(t)
            assertThrows(IllegalArgumentException::class.java) { Engine.validate(t.copy(time = null)) }
            assertThrows(IllegalArgumentException::class.java) { Engine.validate(t.copy(date = "")) }
            val optional = t.copy(binding = false, time = null)
            Engine.validate(optional)
            assertNull(Engine.cutoff(optional, t.date))
            assertTrue(start(optional).act(Action.Reconcile, tomorrow).entries.isEmpty())
            assertEquals(limit, Engine.cutoff(t, t.date))
            assertNull(Engine.cutoff(t.copy(archived = true), t.date))
        }
    }

    @Test fun anAppointmentUsesItsStartAndInclusiveGraceRegardlessOfDurationAndSnooze() {
        val w = start().act(Action.Snooze(key, tomorrow), morning).reload()
        assertEquals(limit - 600_000, Engine.due(event, key.date))
        val kept = w.act(Action.Complete(key), limit)
        assertEquals(Status.DONE, kept.progressOf(key).status)
        assertEquals(initial.profile, kept.profile)
        assertEquals(0, Engine.preview(kept, event, limit, key).xp)
        assertTrue(kept.entries.isEmpty())
        assertFalse(kept.hasRealCompletion)
        assertEquals(kept, kept.reload().act(Action.Complete(key), limit + 1))
        val missed = w.act(Action.Reconcile, limit + 1)
        val charge = missed.entries.single()
        assertEquals(EntryType.PENALTY, charge.type)
        assertEquals(limit + 1, charge.at)
        assertEquals(listOf(-32, -10, -3), listOf(charge.xp, charge.gold, charge.growth))
        assertEquals(5.0, charge.corruption, 0.0)
        assertNull(missed.progressOf(key).snoozedUntil)
        assertEquals(missed, missed.reload().act(Action.Reconcile, limit + 2))
    }

    @Test fun anAppointmentReopenedAfterTheCursorPassedChargesAtUndoTimeOnlyOnce() {
        val later = at("2026-06-01T10:00:00Z")
        val kept = start().act(Action.Complete(key), morning).act(Action.Reconcile, later).reload()
        val missed = kept.act(Action.Undo(key), later)
        assertEquals(Status.FAILED, missed.progressOf(key).status)
        assertEquals(later, missed.entries.single().at)
        assertEquals(missed, missed.act(Action.Undo(key), later + 1))
        val late = missed.act(Action.Complete(key), later + 2)
        assertTrue(late.progressOf(key).late)
        assertEquals(Status.DONE, late.progressOf(key).status)
        assertEquals(missed.entries, late.entries)
        assertEquals(missed, late.reload().act(Action.Undo(key), later + 3))
    }

    @Test fun allKindsCanBeReopenedWithinGraceAndCompletedWithoutASecondAward() {
        for (kind in Kind.entries) {
            val t = event.copy(kind = kind)
            val done = start(t).act(Action.Complete(key), limit - 1)
            val open = done.act(Action.Undo(key), limit)
            assertEquals(Status.OPEN, open.progressOf(key).status)
            val restored = open.act(Action.Complete(key), limit)
            assertEquals(done.profile, restored.profile)
            assertEquals(restored, restored.act(Action.Complete(key), limit + 1))
            assertEquals(if (kind == Kind.EVENT) 0 else 40, restored.entries.sumOf { it.grossXp })
            assertTrue(restored.entries.none { it.type == EntryType.PENALTY })
        }
    }

    @Test fun aReopenedRewardConvertedToAnEventStillHasOneEnforceableDeadline() {
        val open = start(event.copy(kind = Kind.TASK)).act(Action.Complete(key), morning)
            .act(Action.Undo(key), morning)
        val kept = open.act(Action.Save(event), morning).act(Action.Complete(key), morning)
        assertEquals(0, Engine.preview(kept, event, morning, key).xp)
        val missed = kept.act(Action.Undo(key), limit + 1)
        assertEquals(listOf(EntryType.REWARD, EntryType.UNDO, EntryType.PENALTY), missed.entries.map { it.type })
        assertEquals(168, missed.profile.xp)
        assertEquals(Status.FAILED, missed.progressOf(key).status)
    }

    @Test fun partialRitualFollowedByALateMeasurementDoesNotRestoreTheStreakOrPay() {
        val t = event.copy(kind = Kind.HABIT, repeat = Repeat.DAILY, goal = 20)
        val partial = start(t).act(Action.Count(key, 8, "eight"), morning)
        assertEquals(0, Engine.preview(partial, t, limit + 1, key).xp)
        val missed = partial.act(Action.Reconcile, limit + 1)
        assertEquals(8, missed.progressOf(key).count)
        assertEquals(Status.FAILED, missed.progressOf(key).status)
        val finish = Action.Count(key, 12, "twelve")
        val late = missed.act(finish, limit + 2).reload()
        assertTrue(late.progressOf(key).late)
        assertEquals(20, late.progressOf(key).count)
        assertEquals(missed.entries, late.entries)
        assertEquals(late, late.act(finish, limit + 3))
        val done = late.act(Action.Count(next, 20), tomorrow)
        assertEquals(1, Engine.streak(done, next))
        assertEquals(listOf(EntryType.PENALTY, EntryType.REWARD), done.entries.map { it.type })
        assertEquals(0, done.act(Action.Undo(key), tomorrow).progressOf(key).count)
    }

    @Test fun movingOneRitualAcrossTheClockChangePreservesQuantityAndDistinctKeys() {
        val t = event.copy(kind = Kind.HABIT, repeat = Repeat.DAILY, goal = 20)
        val partial = start(t).act(Action.Count(key, 8, "eight"), morning)
        val moved = partial.act(Action.Move(key, next.date), limit).reload()
        val both = Engine.onDate(moved, LocalDate.parse(next.date))
        assertEquals(setOf(key, next), both.toSet())
        assertEquals(tomorrow, Engine.cutoff(t, moved.progressOf(key).movedTo!!))
        val done = moved.act(Action.Count(key, 12, "twelve"), tomorrow)
        val settled = done.act(Action.Reconcile, tomorrow + 1)
        assertEquals(Status.DONE, settled.progressOf(key).status)
        assertEquals(Status.FAILED, settled.progressOf(next).status)
        assertEquals(listOf(key, next), settled.entries.map { it.key })
        assertEquals(settled, settled.act(Action.Move(next, "2026-03-30"), tomorrow + 2))
    }

    @Test fun aRecurringAppointmentMayNotBeMarkedOrMovedBeforeItsOwnPeriod() {
        val recurring = event.copy(repeat = Repeat.DAILY)
        val w = start(recurring)
        assertTrue(Engine.isFuturePeriod(w, next, morning))
        assertThrows(IllegalArgumentException::class.java) { w.act(Action.Complete(next), morning) }
        assertThrows(IllegalArgumentException::class.java) { w.act(Action.Move(next, key.date), morning) }
        val optional = start(recurring.copy(binding = false)).act(Action.Move(next, key.date), morning)
        assertThrows(IllegalArgumentException::class.java) { optional.act(Action.Save(recurring), morning) }
        val one = start(event.copy(date = next.date)).act(Action.Complete(next), morning)
        assertEquals(Status.DONE, one.progressOf(next).status)
    }

    @Test fun optionalAppointmentsRemainOptionalAfterSerializationAndActivatingASeriesIsProspective() {
        val optional = event.copy(binding = false, repeat = Repeat.DAILY)
        val old = start(optional).reload().act(Action.Reconcile, limit + 1)
        assertTrue(old.entries.isEmpty())
        val activated = old.act(Action.Save(optional.copy(binding = true)), limit + 2)
        val task = activated.tasks.single()
        assertNull(Engine.cutoff(task, key.date))
        assertEquals(tomorrow, Engine.cutoff(task, next.date))
        val missed = activated.act(Action.Reconcile, tomorrow + 1)
        assertEquals(next, missed.entries.single().key)
        assertThrows(IllegalArgumentException::class.java) { start(event, limit + 1) }
        assertTrue(start(event, limit).act(Action.Complete(key), limit).entries.isEmpty())
    }

    @Test fun changingARecurringTimeCannotCreateRetroactiveFailures() {
        val w = start(event.copy(repeat = Repeat.DAILY))
        val earlier = w.tasks.single().copy(time = 6 * 60)
        val edited = w.act(Action.Save(earlier), morning)
        assertTrue(edited.act(Action.Reconcile, limit + 1).entries.isEmpty())
        assertEquals(next, edited.act(Action.Reconcile, tomorrow).entries.single().key)
        assertThrows(IllegalArgumentException::class.java) {
            start().act(Action.Save(event.copy(time = 6 * 60)), morning)
        }
    }

    @Test fun expirySettlesBeforeChangingTheGradeOrDisablingTheBinding() {
        val changed = start().act(Action.Save(event.copy(grade = 1, binding = false)), limit + 1)
        assertEquals(-32, changed.entries.single().xp)
        assertNull(changed.tasks.single().bindingSince)
        val late = changed.act(Action.Complete(key), limit + 2)
        assertTrue(late.progressOf(key).late)
        assertEquals(changed.profile, late.profile)
    }

    @Test fun acrossMidnightTheSuspensionUsesTheEffectiveDateRatherThanTheEndOfGrace() {
        val t = event.copy(time = 23 * 60 + 55)
        val moved = start(t).act(Action.Move(key, next.date), morning)
        val w = moved.act(Action.Suspend(Pause(next.date, next.date, t.id)), morning)
        val cutoff = at("2026-03-29T22:05:00Z")
        assertEquals(cutoff, Engine.cutoff(t, next.date))
        val settled = w.act(Action.Reconcile, cutoff + 1)
        assertEquals(Status.SUSPENDED, settled.progressOf(key).status)
        assertTrue(settled.entries.isEmpty())
    }

    @Test fun oldPenaltyReceiptsMigrateAndRemainLateEvenWithoutALocalLedger() {
        val done = start(event.copy(kind = Kind.HABIT)).act(Action.Complete(key), limit + 1)
        val old = done.copy(progress = listOf(done.progressOf(key).copy(late = false))).reload()
        assertEquals(done, old.act(Action.Reconcile, limit + 2))
        val personal = done.copy(entries = emptyList(),
            progress = listOf(done.progressOf(key).copy(receiptId = null, imported = true)))
        val failed = personal.reload().act(Action.Undo(key), limit + 3)
        assertEquals(Status.FAILED, failed.progressOf(key).status)
        assertTrue(failed.entries.isEmpty())
    }
}
