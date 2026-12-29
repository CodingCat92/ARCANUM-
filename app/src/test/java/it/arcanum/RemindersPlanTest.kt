package it.arcanum

import it.arcanum.domain.*
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class RemindersPlanTest {
    private fun at(utc: String) = Instant.parse(utc).toEpochMilli()
    private val roma = ZoneId.of("Europe/Rome")
    private val task = Task(
        title = "Passeggiata", date = "2026-03-29", time = 8 * 60, zone = roma.id,
        reminders = listOf(15, 0), created = 0
    )
    private val key = Key(task.id, task.date)
    private val world = World(tasks = listOf(task))
    private val now = at("2026-03-29T05:45:00Z")

    @Test fun occurrenceUsesTaskZoneAndRetainsIdentityAcrossAlerts() {
        val before = ReminderPlan.build(world, now - 1, ZoneId.of("America/New_York"))
        assertEquals(now, before.next)
        assertTrue(before.ready.isEmpty())
        val first = ReminderPlan.build(world, now, roma)
        assertEquals(key, first.ready.single().key)
        assertEquals(now + 900_000L, first.next)
        val last = ReminderPlan.build(world, now + 900_000L, roma)
        assertNull(last.next)
        assertEquals(key, last.ready.single().key)
        assertNotEquals(first.ready.single().tag, last.ready.single().tag)
        assertEquals(first.ready.single().tag, ReminderPlan.build(world, now, roma).ready.single().tag)
        val edited = world.copy(tasks = listOf(task.copy(revision = 1)))
        assertNotEquals(first.ready.single().tag, ReminderPlan.build(edited, now, roma).ready.single().tag)
    }

    @Test fun springGapAndAutumnOverlapProduceOneLocalAlert() {
        val spring = task.copy(time = 150, reminders = listOf(0))
        val autumn = spring.copy(date = "2026-10-25")
        val gap = at("2026-03-29T01:30:00Z")
        val overlap = at("2026-10-25T00:30:00Z")
        assertEquals(gap, ReminderPlan.build(World(tasks = listOf(spring)), gap - 1, roma).next)
        val plan = ReminderPlan.build(World(tasks = listOf(autumn)), overlap, roma)
        assertEquals(overlap, plan.ready.single().at)
        assertNull(plan.next)
    }

    @Test fun snoozeIsDurableAndDoesNotChangeTheDeadline() {
        val later = now + 600_000L
        val changed = Engine.apply(world, Action.Snooze(key, later), now)
        val plan = ReminderPlan.build(changed, now, roma)
        assertTrue(plan.ready.isEmpty())
        assertEquals(later, plan.next)
        val alert = ReminderPlan.build(changed, later, roma).ready.single()
        assertEquals(now + 900_000L, alert.due)
        assertEquals(later, alert.at)
    }

    @Test fun quietHoursAcrossMidnightDeferWithoutChangingTheDate() {
        val evening = task.copy(time = 23 * 60, reminders = listOf(0))
        val quiet = World(tasks = listOf(evening), settings = Settings(quietStart = 1320, quietEnd = 420))
        val end = at("2026-03-30T05:00:00Z")
        val plan = ReminderPlan.build(quiet, at("2026-03-29T21:00:00Z"), roma)
        assertTrue(plan.ready.isEmpty())
        assertEquals(end, plan.next)
        assertEquals(key, ReminderPlan.build(quiet, end, roma).ready.single().key)
    }

    @Test fun completedDisabledArchivedAndPausedAreExcluded() {
        val states = listOf(
            Engine.apply(world, Action.Complete(key), now),
            world.copy(settings = Settings(notifications = false)),
            world.copy(tasks = listOf(task.copy(archived = true))),
            world.copy(pauses = listOf(Pause(task.date, task.date)))
        )
        for (state in states) assertEquals(ReminderPlan(emptyList(), null), ReminderPlan.build(state, now, roma))
    }

    @Test fun monthlyOccurrenceMovedFromOutsideWindowKeepsOriginalKey() {
        val monthly = task.copy(date = "2025-01-31", repeat = Repeat.MONTHLY)
        val original = Key(task.id, "2025-02-28")
        val moved = World(tasks = listOf(monthly), progress = listOf(Progress(original, movedTo = task.date)))
        assertEquals(original, ReminderPlan.build(moved, now, roma).ready.single().key)
    }

    @Test fun skippedAnchorDateIsNotAnOccurrence() {
        // 29 March 2026 is a Sunday. The first valid Monday is the following day.
        val monday = task.copy(repeat = Repeat.WEEKLY, weekdays = setOf(1))
        val plan = ReminderPlan.build(World(tasks = listOf(monday)), now, roma)
        assertTrue(plan.ready.isEmpty())
        assertEquals(at("2026-03-30T05:45:00Z"), plan.next)
    }

    @Test fun zeroGraceCanStillProduceReadOnlyDeadlineNotice() {
        val deadline = now + 900_000L
        val binding = task.copy(binding = true, grace = 0)
        val state = Engine.apply(World(tasks = listOf(binding)), Action.Reconcile, deadline + 1)
        assertEquals(Status.FAILED, state.progressOf(key).status)
        assertTrue(ReminderPlan.build(state, deadline + 1, roma).ready.single().expired)
        assertTrue(ReminderPlan.build(state, deadline + 3_600_000L, roma).ready.isEmpty())
    }

    @Test fun longLeadBeforeMonthlyTaskCanFallInsideTheCurrentWeek() {
        val monthly = task.copy(date = "2026-01-19", repeat = Repeat.MONTHLY, reminders = listOf(21 * 1440))
        val alarm = ReminderPlan.build(World(tasks = listOf(monthly)), now, roma)
        assertEquals(at("2026-03-29T06:00:00Z"), alarm.next)
    }

    @Test fun allKindsUseTheFinalInclusiveGraceInstantAndRejectLateSnoozes() {
        for (kind in Kind.entries) {
            val bound = task.copy(kind = kind, binding = true, grace = 10, duration = 90)
            val state = World(tasks = listOf(bound))
            val due = now + 900_000L
            val cutoff = due + 600_000L
            val atStart = ReminderPlan.build(state, due, roma).ready.single()
            assertEquals(cutoff, atStart.cutoff)
            assertTrue(atStart.canSnooze(due))
            assertFalse(atStart.canSnooze(due + 1))
            assertFalse(ReminderPlan.build(state, cutoff, roma).ready.single().expired)
            val late = ReminderPlan.build(state, cutoff + 1, roma).ready.single()
            assertTrue(late.expired)
            assertFalse(late.canSnooze(cutoff + 1))
        }
    }

    @Test fun alertsBeforeTheFirstBindingPeriodDoNotImplyAPenalty() {
        val event = task.copy(kind = Kind.EVENT, repeat = Repeat.DAILY, binding = true, bindingSince = now + 901_000L)
        val state = World(tasks = listOf(event))
        val earlier = ReminderPlan.build(state, now + 901_000L, roma).ready.single()
        assertFalse(earlier.expired)
        assertNull(earlier.cutoff)
    }
}
