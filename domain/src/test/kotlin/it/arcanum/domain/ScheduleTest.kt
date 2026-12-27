package it.arcanum.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ScheduleTest {
    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()
    private val t = Task(
        id = "book", title = "Leggere", date = "2026-03-28", time = 18 * 60, zone = "Europe/Rome",
        grade = 3, priority = 0, binding = true, grace = 10, created = at("2026-03-28T07:00:00Z")
    )
    private val key = Key(t.id, t.date)
    private val cutoff = at("2026-03-28T17:10:00Z")
    private val profile = Profile(xp = 200, gold = 100, zone = t.zone, bestLevel = 2)
    private val world = World(tasks = listOf(t), profile = profile)

    @Test fun graceIncludesTheLastMillisecond() {
        val valid = Engine.apply(world, Action.Reconcile, cutoff)
        assertTrue(valid.entries.isEmpty())
        val done = Engine.apply(valid, Action.Complete(key), cutoff)
        assertEquals(240, done.profile.xp)
        assertEquals(done, Engine.apply(done, Action.Reconcile, cutoff + 1))
        val failed = Engine.apply(valid, Action.Reconcile, cutoff + 1)
        assertEquals(Status.FAILED, failed.progressOf(key).status)
        assertEquals(168, failed.profile.xp)
        assertEquals(90, failed.profile.gold)
        assertEquals(5.0, failed.profile.corruption, 0.0)
        assertEquals(-3, failed.profile.growth[Stat.WISDOM])
        assertEquals(failed, Engine.apply(failed, Action.Reconcile, cutoff + 2))
        val late = Engine.apply(failed, Action.Complete(key), cutoff + 5)
        assertEquals(Status.DONE, late.progressOf(key).status)
        assertEquals(failed.profile, late.profile)
        assertEquals(failed, Engine.apply(late, Action.Undo(key), cutoff + 6))
    }

    @Test fun optionalAndUndatedTasksNeverGenerateLosses() {
        val free = t.copy(binding = false)
        val undated = free.copy(id = "later", date = "", time = null)
        val state = world.copy(tasks = listOf(free, undated))
        val future = at("2028-07-01T00:00:00Z")
        assertEquals(state, Engine.apply(state, Action.Reconcile, future))
        assertEquals(240, Engine.apply(state, Action.Complete(Key(undated.id, "")), future).profile.xp)
        assertNull(Engine.due(undated, ""))
        assertThrows(IllegalArgumentException::class.java) { Engine.validate(undated.copy(binding = true)) }
    }

    @Test fun aNewBindingCannotChargeBeforeItsCreationOrChangePastDifficulty() {
        val start = World(profile = profile.copy(difficulty = Difficulty.MAGISTER))
        val saved = Engine.apply(start, Action.Save(t.copy(repeat = Repeat.DAILY)), cutoff + 2)
        val changed = Engine.apply(saved, Action.Configure("Ada", Difficulty.HARDCORE, Settings()), cutoff + 3)
        val result = Engine.apply(changed, Action.Reconcile, at("2026-03-29T19:00:00Z"))
        assertEquals(-24, result.entries.single().xp)
        assertEquals("2026-03-29", result.entries.single().key.date)
    }

    @Test fun repeatedAbsenceReconcilesEachExpiredOccurrenceOnceInTimestampOrder() {
        val daily = t.copy(repeat = Repeat.DAILY, until = "2026-04-03")
        val early = t.copy(id = "early", time = 8 * 60)
        val future = at("2027-10-25T18:00:00Z")
        val settled = Engine.apply(world.copy(tasks = listOf(daily, early)), Action.Reconcile, future)
        assertEquals(8, settled.entries.size)
        assertEquals("early", settled.entries.first().key.taskId)
        assertEquals(8, settled.entries.distinctBy { it.key }.size)
        assertEquals(0, settled.profile.xp)
        assertEquals(20, settled.profile.gold)
        assertEquals(40.0, settled.profile.corruption, 0.0)
        val reversedClock = Engine.apply(settled, Action.Reconcile, cutoff + 1)
        assertEquals(settled, Engine.apply(reversedClock, Action.Reconcile, future))
        Engine.validate(settled)
    }

    @Test fun suspensionsAreNeutralForHabitsAndEarlyResumePreservesThePast() {
        val habit = t.copy(kind = Kind.HABIT, repeat = Repeat.DAILY)
        val start = world.copy(tasks = listOf(habit))
        val done = Engine.apply(start, Action.Complete(key), cutoff)
        val pause = Pause("2026-03-29", "2026-04-02", t.id)
        val suspended = Engine.apply(done, Action.Suspend(pause), cutoff)
        val second = key.copy(date = "2026-03-29")
        assertTrue(Engine.isPaused(suspended, second))
        assertEquals(suspended, Engine.apply(suspended, Action.Complete(second), cutoff))
        val third = key.copy(date = "2026-03-30")
        val morning = at("2026-03-30T06:00:00Z")
        val active = Engine.apply(suspended, Action.Resume(pause), morning)
        assertTrue(Engine.isPaused(active, second))
        assertFalse(Engine.isPaused(active, third))
        assertEquals(1, active.entries.size)
        assertEquals(Status.SUSPENDED, active.progressOf(second).status)
        assertEquals(2, Engine.streak(Engine.apply(active, Action.Complete(third), morning), third))
    }

    @Test fun globalAndTaskSuspensionsCanOverlapWithoutDoubleCharging() {
        val all = Pause(t.date, t.date)
        val one = Pause(t.date, t.date, t.id)
        val both = world.copy(pauses = listOf(all, one))
        val active = Engine.apply(both, Action.Resume(one), cutoff)
        assertTrue(Engine.isPaused(active, key))
        val later = Engine.apply(active, Action.Resume(all), cutoff + 1)
        assertEquals(Status.SUSPENDED, later.progressOf(key).status)
        assertTrue(later.entries.isEmpty())
    }

    @Test fun monthlySeriesKeepsTheOriginalAnchor() {
        val monthly = t.copy(date = "2024-01-31", repeat = Repeat.MONTHLY, until = "2024-03-31")
        assertTrue(Engine.occurs(monthly, LocalDate.parse("2024-02-29")))
        assertFalse(Engine.occurs(monthly, LocalDate.parse("2024-03-29")))
        assertTrue(Engine.occurs(monthly, LocalDate.parse("2024-03-31")))
        assertFalse(Engine.occurs(monthly, LocalDate.parse("2024-04-30")))
    }

    @Test fun selectedWeekdaysUseCalendarWeeksAndRespectTheStartDate() {
        val fortnight = t.copy(repeat = Repeat.WEEKLY, interval = 2, weekdays = setOf(2, 6))
        val expected = listOf(false, true, false, false, true, true)
        val dates = listOf("2026-03-24", "2026-03-28", "2026-03-31", "2026-04-04", "2026-04-07", "2026-04-11")
        assertEquals(expected, dates.map { Engine.occurs(fortnight, LocalDate.parse(it)) })
    }

    @Test fun romeGapAndOverlapAndLocalHourAreStable() {
        val halfPastTwo = t.copy(time = 150)
        assertEquals(at("2026-03-29T01:30:00Z"), Engine.due(halfPastTwo, "2026-03-29"))
        assertEquals(at("2026-10-25T00:30:00Z"), Engine.due(halfPastTwo, "2026-10-25"))
        assertEquals(23 * 3_600_000L, Engine.due(t, "2026-03-29")!! - Engine.due(t, "2026-03-28")!!)
        assertEquals(25 * 3_600_000L, Engine.due(t, "2026-10-25")!! - Engine.due(t, "2026-10-24")!!)
    }

    @Test fun rescheduledOccurrenceKeepsItsKeyAndCanCoincideWithAnotherPeriod() {
        val daily = t.copy(repeat = Repeat.DAILY)
        val tomorrow = "2026-03-29"
        val newDeadline = at("2026-03-29T16:10:00Z")
        val moved = Engine.apply(world.copy(tasks = listOf(daily)), Action.Move(key, tomorrow), cutoff)
        assertTrue(Engine.onDate(moved, LocalDate.parse(t.date)).isEmpty())
        assertEquals(setOf(key, key.copy(date = tomorrow)), Engine.onDate(moved, LocalDate.parse(tomorrow)).toSet())
        val one = Engine.apply(moved, Action.Complete(key), newDeadline)
        val other = Engine.apply(one, Action.Reconcile, newDeadline + 1)
        assertEquals(Status.DONE, other.progressOf(key).status)
        assertEquals(Status.FAILED, other.progressOf(key.copy(date = tomorrow)).status)
        assertEquals(2, other.entries.size)
    }

    @Test fun changingTheSingleDateDoesNotReissueAnAward() {
        val first = Engine.apply(world, Action.Complete(key), cutoff)
        val edited = Engine.apply(first, Action.Save(t.copy(date = "2026-04-10")), cutoff)
        val newKey = key.copy(date = "2026-04-10")
        assertEquals(Status.DONE, edited.progressOf(newKey).status)
        assertEquals(edited, Engine.apply(edited, Action.Complete(key), cutoff))
        assertEquals(edited, Engine.apply(edited, Action.Complete(newKey), cutoff))
        val undone = Engine.apply(edited, Action.Undo(newKey), cutoff)
        assertEquals(profile.copy(bestLevel = 3), undone.profile)
        Engine.validate(undone)
    }

    @Test fun checklistEditsNeverRewardOrTickAnUnrelatedItem() {
        val task = t.copy(checklist = listOf("A", "B", "C"))
        val checked = Engine.apply(world.copy(tasks = listOf(task)), Action.Check(key, 1, true), cutoff)
        val changed = Engine.apply(checked, Action.Save(task.copy(checklist = listOf("B", "C"))), cutoff)
        assertEquals(setOf(0), changed.progressOf(key).checked)
        val removed = Engine.apply(changed, Action.Save(task.copy(checklist = listOf("C"))), cutoff)
        assertTrue(removed.progressOf(key).checked.isEmpty())
        assertTrue(removed.entries.isEmpty())
    }

    @Test fun deletionRetainsOnlyOpaqueEconomicHistory() {
        val done = Engine.apply(world, Action.Complete(key), cutoff)
        val withPause = Engine.apply(done, Action.Suspend(Pause(t.date, t.date, t.id)), cutoff)
        val deleted = Engine.apply(withPause, Action.Delete(t.id), cutoff)
        assertTrue(deleted.tasks.isEmpty() && deleted.pauses.isEmpty() && deleted.progress.isEmpty())
        assertEquals(1, deleted.entries.size)
        assertFalse(deleted.entries.single().reason.contains(t.title))
        assertEquals(deleted, Engine.apply(deleted, Action.Complete(key), cutoff))
        Engine.validate(deleted)
    }

    @Test fun invalidDatesZonesAndDuplicateIdentitiesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { Engine.validate(t.copy(date = "2026-02-29")) }
        assertThrows(IllegalArgumentException::class.java) { Engine.validate(t.copy(zone = "Unknown/Here")) }
        assertThrows(IllegalArgumentException::class.java) { Engine.validate(world.copy(tasks = listOf(t, t))) }
        assertThrows(IllegalArgumentException::class.java) {
            Engine.validate(world.copy(progress = listOf(Progress(key, checked = setOf(2)))))
        }
    }

    @Test fun noRewardOrCountForFutureRecurringPeriodsEvenIfMovedToToday() {
        val habit = t.copy(kind = Kind.HABIT, repeat = Repeat.DAILY, goal = 2)
        val start = world.copy(tasks = listOf(habit))
        val next = key.copy(date = "2026-03-29")
        assertTrue(Engine.isFuturePeriod(start, next, cutoff))
        assertThrows(IllegalArgumentException::class.java) {
            Engine.apply(start, Action.Count(next, 1), cutoff)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Engine.apply(start, Action.Move(next, t.date), cutoff)
        }
        val optional = start.copy(tasks = listOf(habit.copy(binding = false)))
        val moved = Engine.apply(optional, Action.Move(next, t.date), cutoff)
        assertThrows(IllegalArgumentException::class.java) {
            Engine.apply(moved, Action.Complete(next), cutoff)
        }
        // An early completion of a one-off commitment remains valid.
        val single = world.copy(tasks = listOf(t.copy(date = next.date)))
        val early = Engine.apply(single, Action.Complete(next), cutoff)
        assertEquals(240, early.profile.xp)
    }

    @Test fun assigningADateToAnUndatedTaskMigratesItsChecklist() {
        val free = t.copy(date = "", time = null, binding = false, checklist = listOf("Libro"))
        val source = key.copy(date = "")
        val checked = Engine.apply(world.copy(tasks = listOf(free)), Action.Check(source, 0, true), cutoff)
        val moved = Engine.apply(checked, Action.Move(source, t.date), cutoff)
        assertTrue(moved.tasks.none { it.date.isEmpty() })
        assertEquals(setOf(0), moved.progressOf(key).checked)
        assertEquals(listOf(key), Engine.onDate(moved, LocalDate.parse(t.date)))
        assertEquals(moved, Engine.apply(moved, Action.Complete(source), cutoff))
        Engine.validate(moved)
    }

    @Test fun reversingAfterGraceFirstRemovesRewardThenChargesOnlyOnce() {
        val done = Engine.apply(world, Action.Complete(key), cutoff)
        val future = at("2026-05-01T20:00:00Z")
        val later = Engine.apply(done, Action.Reconcile, future)
        val undone = Engine.apply(later, Action.Undo(key), future)
        assertEquals(listOf(EntryType.REWARD, EntryType.UNDO, EntryType.PENALTY), undone.entries.map { it.type })
        assertEquals(168, undone.profile.xp)
        assertEquals(90, undone.profile.gold)
        assertEquals(Status.FAILED, undone.progressOf(key).status)
        assertEquals(undone, Engine.apply(undone, Action.Reconcile, future + 1))
        assertEquals(undone, Engine.apply(undone, Action.Undo(key), future + 2))
    }

    @Test fun changingAReopenedTaskIntoAnAppointmentCannotReverseTheSameAwardTwice() {
        val start = world.copy(tasks = listOf(t.copy(binding = false)))
        val done = Engine.apply(start, Action.Complete(key), cutoff)
        val open = Engine.apply(done, Action.Undo(key), cutoff)
        val event = Engine.apply(open, Action.Save(t.copy(binding = false, kind = Kind.EVENT)), cutoff)
        val marked = Engine.apply(event, Action.Complete(key), cutoff)
        val unmarked = Engine.apply(marked, Action.Undo(key), cutoff)
        assertEquals(start.profile.copy(bestLevel = 3), unmarked.profile)
        assertEquals(2, unmarked.entries.size)
    }

    @Test fun archivingDoesNotChargeDuringTheArchivedInterval() {
        val repeating = t.copy(repeat = Repeat.DAILY)
        val archived = Engine.apply(world.copy(tasks = listOf(repeating)),
            Action.Save(repeating.copy(archived = true)), cutoff)
        val later = at("2026-04-04T08:00:00Z")
        val restored = Engine.apply(archived, Action.Save(repeating), later)
        val checked = Engine.apply(restored, Action.Reconcile, later + 1)
        assertTrue(checked.entries.isEmpty())
        assertEquals(1, Engine.apply(checked, Action.Reconcile, at("2026-04-04T22:00:00Z")).entries.size)
    }
}
