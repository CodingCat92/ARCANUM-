package it.arcanum.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class EconomyTest {
    private val now = Instant.parse("2026-03-28T15:00:00Z").toEpochMilli()
    private val task = Task(
        id = "book", title = "Leggere un capitolo", date = "2026-03-28",
        zone = "Europe/Rome", grade = 3, priority = 0, created = now
    )
    private val key = Key(task.id, task.date)
    private val initial = World(profile = Profile(zone = task.zone), tasks = listOf(task))

    @Test fun firstMissionHasOneReceiptEvenAfterProcessRecreation() {
        val done = Engine.apply(initial, Action.Complete(key), now)
        with(done.profile) {
            assertEquals(40, xp)
            assertEquals(112, gold)
            assertEquals(24, essence)
            assertEquals(100, mana)
            assertEquals(4, growth[Stat.WISDOM])
        }
        assertEquals(1, done.entries.size)
        val restored = Json.decodeFromString<World>(Json.encodeToString(done))
        Engine.validate(restored)
        assertEquals(done, Engine.apply(restored, Action.Complete(key), now + 50))
    }

    @Test fun manaIsCappedAndUndoRestoresOnlyWhatWasAwarded() {
        val start = initial.copy(profile = initial.profile.copy(mana = 97))
        val done = Engine.apply(start, Action.Complete(key), now)
        assertEquals(3, done.entries.single().mana)
        val reversed = Engine.apply(done, Action.Undo(key), now)
        assertEquals(start.profile, reversed.profile)
        assertEquals(reversed, Engine.apply(reversed, Action.Undo(key), now))
    }

    @Test fun spentGoldBecomesAResourceSpecificOffset() {
        val start = initial.copy(profile = initial.profile.copy(gold = 0))
        val done = Engine.apply(start, Action.Complete(key), now)
        val spent = done.copy(profile = done.profile.copy(gold = 3))
        val undone = Engine.apply(spent, Action.Undo(key), now)
        assertEquals(0, undone.profile.gold)
        assertEquals(9, undone.profile.debt.gold)
        assertEquals(-3, undone.entries.last().gold)
        assertEquals(done.entries.single().id, undone.entries.last().reference)
        val again = Engine.apply(undone, Action.Complete(key), now)
        assertEquals(spent.profile, again.profile)
        assertEquals(EntryType.RESTORE, again.entries.last().type)
        val twice = Engine.apply(again, Action.Undo(key), now)
        assertEquals(undone.profile, twice.profile)
        Engine.validate(twice)
    }

    @Test fun recompletingAfterAnEditCannotIncreaseTheOriginalReward() {
        val done = Engine.apply(initial, Action.Complete(key), now)
        val reopened = Engine.apply(done, Action.Undo(key), now)
        val edited = Engine.apply(reopened, Action.Save(task.copy(grade = 5, priority = 3, stat = Stat.COURAGE)), now)
        val paid = Engine.apply(edited, Action.Complete(key), now)
        assertEquals(done.profile, paid.profile)
        assertEquals(40, paid.entries.sumOf { it.grossXp })
    }

    @Test fun allGradesAndPenaltyCoefficientsMatchTheDossier() {
        val expected = listOf(
            listOf(10, 3, 1, -8, -2, -1), listOf(20, 6, 2, -16, -5, -2),
            listOf(40, 12, 4, -32, -10, -3), listOf(75, 22, 7, -60, -18, -5),
            listOf(150, 45, 15, -120, -36, -10)
        )
        expected.forEachIndexed { index, values ->
            val t = task.copy(grade = index + 1)
            val award = Engine.preview(initial, t, now)
            val loss = Engine.penalty(t)
            assertEquals(values, listOf(award.xp, award.gold, award.essence, loss.xp, loss.gold, loss.growth))
        }
        assertEquals(listOf(-16, -24, -32, -48), Difficulty.entries.map {
            Engine.penalty(task.copy(difficulty = it)).xp
        })
        val magister = Engine.penalty(task.copy(difficulty = Difficulty.MAGISTER))
        assertEquals(-8, magister.gold)
        assertEquals(3.75, magister.corruption, 0.0)
    }

    @Test fun thresholdsAndGrowthAreReversible() {
        assertEquals(0, Engine.threshold(1))
        assertEquals(1_620, Engine.threshold(10))
        assertEquals(28_420, Engine.threshold(50))
        assertEquals(106_920, Engine.threshold(100))
        for (l in 2..200) {
            val threshold = Engine.threshold(l)
            assertEquals(l, Engine.level(threshold))
            assertEquals(l - 1, Engine.level(threshold - 1))
        }
        assertEquals(listOf(5, 5, 9, 10, 10, 11, 11, 12),
            listOf(-999, -70, -1, 0, 19, 20, 41, 42).map(Engine::stat))
    }

    @Test fun historicalPeakSurvivesAReversal() {
        val start = initial.copy(profile = initial.profile.copy(xp = 80))
        val done = Engine.apply(start, Action.Complete(key), now)
        val reversed = Engine.apply(done, Action.Undo(key), now)
        assertEquals(1, Engine.level(reversed.profile.xp))
        assertEquals(2, reversed.profile.bestLevel)
    }

    @Test fun marginalBracketsAreCumulativeAcrossSimultaneousAwards() {
        assertEquals(listOf(300L, 525L, 685L, 700L), listOf(300L, 600L, 1000L, 1100L).map(Economy::daily))
        assertEquals(32L, Economy.daily(330) - Economy.daily(290))
        val tasks = List(101) { task.copy(id = "task-$it", grade = 1) }
        var state = initial.copy(tasks = tasks)
        for (t in tasks.take(100)) state = Engine.apply(state, Action.Complete(Key(t.id, t.date)), now)
        assertEquals(685, state.profile.xp)
        assertEquals(400, state.profile.gold)
        assertEquals(120, state.profile.essence)
        assertEquals(100, state.profile.growth[Stat.WISDOM])
        assertEquals(1, Engine.preview(state, tasks.last(), now).xp)
        val tomorrow = Instant.parse("2026-03-28T23:00:00Z").toEpochMilli()
        assertEquals(10, Engine.preview(state, tasks.last(), tomorrow).xp)
    }

    @Test fun sevenPreviousHabitPeriodsAndCorruptionMatchPage55() {
        val habit = task.copy(kind = Kind.HABIT, repeat = Repeat.DAILY, date = "2026-03-21", priority = 1)
        val history = (21..27).map {
            Progress(Key(task.id, "2026-03-$it"), Status.DONE, count = 1, imported = true)
        }
        val state = initial.copy(tasks = listOf(habit), progress = history,
            profile = initial.profile.copy(corruption = 15.0))
        val preview = Engine.preview(state, habit, now)
        assertEquals(44, preview.xp)
        assertEquals(12, preview.gold)
        assertEquals(4, preview.essence)
        assertEquals(-1.5, preview.corruption, 0.0)
        val done = Engine.apply(state, Action.Complete(key), now)
        assertEquals(44, done.profile.xp)
        assertEquals(13.5, done.profile.corruption, 0.0)
        assertEquals(8, Engine.streak(done, key))
    }

    @Test fun quantitiesCanExceedTheGoalButOnlyPayOnce() {
        val habit = task.copy(kind = Kind.HABIT, goal = 20)
        val w = initial.copy(tasks = listOf(habit))
        val eight = Action.Count(key, 8)
        val partial = Engine.apply(w, eight, now)
        assertEquals(8, partial.progressOf(key).count)
        assertEquals(partial, Engine.apply(partial, eight, now))
        assertThrows(IllegalArgumentException::class.java) {
            Engine.apply(partial, eight.copy(amount = 12), now)
        }
        assertTrue(partial.entries.isEmpty())
        val done = Engine.apply(partial, Action.Count(key, 12), now)
        val extra = Engine.apply(done, Action.Count(key, 1), now)
        assertEquals(21, extra.progressOf(key).count)
        assertEquals(Status.DONE, extra.progressOf(key).status)
        assertEquals(1, extra.entries.size)
        assertEquals(done.profile, extra.profile)
    }

    @Test fun importedHistoryAndAppointmentsHaveNoRetroactiveReward() {
        for (w in listOf(
            initial.copy(progress = listOf(Progress(key, Status.DONE, imported = true))),
            initial.copy(tasks = listOf(task.copy(kind = Kind.EVENT)))
        )) {
            val reopened = Engine.apply(w, Action.Undo(key), now)
            val done = Engine.apply(reopened, Action.Complete(key), now)
            assertEquals(Status.DONE, done.progressOf(key).status)
            assertTrue(done.entries.isEmpty())
        }
    }
}
