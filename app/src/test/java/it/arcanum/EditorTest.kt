package it.arcanum

import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class EditorTest {
    private val now = Instant.parse("2026-01-12T08:00:00Z").toEpochMilli()
    private val lesson = Task(
        title = "Leggere un capitolo", date = "2026-01-12", time = 18 * 60, zone = "Europe/Rome",
        repeat = Repeat.WEEKLY, interval = 2, weekdays = setOf(1, 3), until = "2026-10-12",
        grade = 3, priority = 0, binding = true, grace = 15, bindingSince = now,
        checklist = listOf("Aprire il libro", "Leggere"), reminders = listOf(15, 60), revision = 2
    )

    @Test fun inputCleanupPreservesNotesAndChecklistOrder() {
        val raw = lesson.copy(
            title = "  Lettura  ", checklist = listOf("  Storia ", " ", "Test"),
            notes = "  Testo\n  Rientro", project = " Studio ", tags = " libri ",
            reminders = listOf(60, 15, 0, 60), unit = " "
        )
        val saved = raw.forStorage()
        Engine.validate(saved)
        assertEquals("Lettura", saved.title)
        assertEquals(listOf("Storia", "Test"), saved.checklist)
        assertEquals(raw.notes, saved.notes)
        assertEquals("Studio", saved.project)
        assertEquals("libri", saved.tags)
        assertEquals("volte", saved.unit)
        assertEquals(listOf(0, 15, 60), saved.reminders)
        assertEquals(saved, saved.forStorage())
    }

    @Test fun clearingTimeKeepsDatesButRemovesTheContract() {
        val cleared = lesson.withoutTime(false)
        Engine.validate(cleared)
        assertEquals(lesson.date, cleared.date)
        assertEquals(lesson.until, cleared.until)
        assertEquals(lesson.weekdays, cleared.weekdays)
        assertEquals(Repeat.WEEKLY, cleared.repeat)
        assertNull(cleared.time)
        assertFalse(cleared.binding)
        assertNull(cleared.bindingSince)
        assertEquals(0, cleared.grace)
        assertTrue(cleared.reminders.isEmpty())
    }

    @Test fun undatedTaskIsNeverARecurringPenalty() {
        val cleared = lesson.withoutTime(true)
        Engine.validate(cleared)
        assertTrue(cleared.date.isEmpty())
        assertNull(cleared.until)
        assertFalse(cleared.binding)
        assertEquals(Repeat.NONE, cleared.repeat)
        assertEquals(1, cleared.interval)
        assertTrue(cleared.weekdays.isEmpty())
        assertEquals("Senza data", cleared.scheduleText())
        val saved = Engine.apply(World(), Action.Save(cleared), now)
        assertTrue(Engine.apply(saved, Action.Reconcile, now + 90L * 86_400_000).entries.isEmpty())
    }

    @Test fun duplicateStartsWithoutObligationsAchievementsOrNotifications() {
        val key = Key(lesson.id, lesson.date)
        val world = Engine.apply(World(tasks = listOf(lesson)), Action.Complete(key), now)
        val copy = lesson.copy(archived = true).asDuplicate()
        assertFalse(copy.binding || copy.archived)
        assertNull(copy.bindingSince)
        assertTrue(copy.reminders.isEmpty())
        assertEquals(0, copy.revision)
        assertNotEquals(lesson.id, copy.id)
        assertEquals(lesson.checklist, copy.checklist)
        val saved = Engine.apply(world, Action.Save(copy), now)
        assertEquals(world.profile, saved.profile)
        assertEquals(world.entries, saved.entries)
        assertEquals(Status.OPEN, saved.progressOf(Key(copy.id, copy.date)).status)
        assertEquals(Status.DONE, saved.progressOf(key).status)
    }

    @Test fun previewShowsOnlyAvailableRewardsAndSignedPenalty() {
        val expected = Engine.preview(World(), lesson, now)
        assertEquals("+40 XP · +12 oro · +4 essenza · +4 punti crescita per Sapienza", entrySummary(expected))
        assertEquals("-32 XP · -10 oro · -3 punti crescita per Sapienza · +5 corruzione",
            entrySummary(Engine.penalty(lesson)))
        val reduced = Engine.preview(World(profile = Profile(corruption = 0.5)), lesson, now)
        assertTrue(entrySummary(reduced).endsWith("-0,5 corruzione"))
        assertEquals("Nessuna variazione", entrySummary(Engine.preview(World(),
            lesson.copy(kind = Kind.EVENT, binding = false), now)))
    }

    @Test fun reminderOffsetsAndWeeklyIntervalsRemainDistinct() {
        assertEquals("All’orario fissato", reminderLabel(0))
        assertEquals("1 minuto prima", reminderLabel(1))
        assertEquals("15 minuti prima", reminderLabel(15))
        assertEquals("1 ora prima", reminderLabel(60))
        assertEquals("2 ore prima", reminderLabel(120))
        assertEquals("1 giorno prima", reminderLabel(1440))
        assertEquals("2 giorni prima", reminderLabel(2880))
        assertEquals("00:00", editorClock(0))
        assertEquals("23:59", editorClock(1439))
        val label = lesson.scheduleText()
        assertTrue(label.contains("18:00"))
        assertTrue(label.contains("Ogni 2 settimane"))
        assertTrue(label.contains("lun"))
        assertTrue(label.contains("mer"))
    }

    @Test fun eventDeadlineUsesTheStartAndElapsedGraceEvenDuringTheClockChange() {
        val event = lesson.copy(kind = Kind.EVENT, date = "2026-03-29", time = 110,
            duration = 90, repeat = Repeat.NONE, weekdays = emptySet(), grace = 20)
        assertTrue(event.deadlineLabel()!!.endsWith("03:10"))
        assertEquals(event.deadlineLabel(), event.copy(duration = 0).deadlineLabel())
        assertTrue(event.bindingConsent().contains("Nessuna ricompensa"))
        assertTrue(event.bindingConsent().contains(entrySummary(Engine.penalty(event))))
        val cleared = event.withoutTime(removeDate = false)
        assertFalse(cleared.binding)
        assertNull(cleared.deadlineLabel())
        assertNull(cleared.bindingSince)
        assertFalse(event.asDuplicate().binding)
    }
}
