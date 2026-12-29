package it.arcanum

import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class PlannerTest {
    // Rome has already crossed midnight. Tests never depend on the machine's clock or zone.
    private val now = Instant.parse("2030-01-01T23:15:00Z").toEpochMilli()
    private val day = "2030-01-02"
    private val reading = Task(
        id = "local-id-reading", title = "Leggere", date = day, time = 570, zone = "Europe/Rome",
        revision = 3, priority = 1, reminders = listOf(15), notes = "nota riservata",
        checklist = listOf("passaggio riservato"), tags = "tag riservato", project = "progetto riservato"
    )
    private val ritual = Task(
        id = "local-id-ritual", title = "Disegnare", kind = Kind.HABIT,
        date = "2030-01-04", zone = "Europe/Rome", repeat = Repeat.WEEKLY,
        time = 1080, goal = 5, unit = "schizzi", revision = 2
    )
    private val unseen = Task(id = "local-id-private", date = day, title = "Riunione privata")
    private val key = Key(ritual.id, ritual.date)
    private val moved = Progress(key, movedTo = "2030-01-08", count = 2, measurements = mapOf("id-privato" to 2))
    private val world = World(
        profile = Profile(name = "nome privato", zone = "Europe/Rome"),
        tasks = listOf(reading, ritual, unseen), progress = listOf(moved)
    )
    private val event = """{"op":"new","kind":"EVENT","title":"Prova orchestra","date":"2030-01-15","time":"20:15","duration":75,"binding":true,"grace":10}"""
    private val edit = """{"op":"edit","id":"T1","title":"Leggere il terzo capitolo","time":"10:05","reminders":[30,5,30]}"""
    private val move = """{"op":"move","id":"T2","occurrence":"2030-01-04","date":"2030-01-09"}"""
    private val create = """{"op":"new","kind":"HABIT","title":"Nuotare","date":"2030-01-05","goal":12,"unit":"vasche"}"""

    private fun open(w: World = world, ids: Set<String> = setOf(reading.id, ritual.id)) =
        PlanSession.open(w, ids, "  Riorganizza la settimana  ", now)

    private fun PlanSession.response(vararg changes: String) =
        """{"session":"$id","changes":[${changes.joinToString(",")}]}"""

    private fun rejected(block: () -> Any?) {
        val cause = runCatching { block() }.exceptionOrNull()
        assertTrue("La proposta doveva essere rifiutata, esito $cause",
            cause is IllegalArgumentException || cause is IllegalStateException)
    }

    @Test fun onlyExplicitlySelectedPlanningFieldsAndLocalReferencesAreShared() {
        val session = open()
        assertEquals(4, UUID.fromString(session.id).version())
        assertNotEquals(session.id, open().id)
        val data = Json.parseToJsonElement(session.prompt.lineSequence().last()).jsonObject
        assertEquals(session.id, data.getValue("session").jsonPrimitive.content)
        assertEquals(day, data.getValue("today").jsonPrimitive.content)
        assertEquals("Europe/Rome", data.getValue("zone").jsonPrimitive.content)
        assertEquals("Riorganizza la settimana", data.getValue("request").jsonPrimitive.content)
        val rows = data.getValue("agenda").jsonArray.map { it.jsonObject }
        assertEquals(listOf("T1", "T2"), rows.map { it.getValue("id").jsonPrimitive.content })
        assertEquals(listOf(reading.title, ritual.title), rows.map { it.getValue("title").jsonPrimitive.content })
        assertEquals("09:30", rows.first().getValue("time").jsonPrimitive.content)
        assertEquals(5, rows.last().getValue("goal").jsonPrimitive.int)
        val exception = rows.last().getValue("exceptions").jsonArray.single().jsonObject
        assertEquals(setOf("occurrence", "date", "status"), exception.keys)
        assertEquals(moved.movedTo, exception.getValue("date").jsonPrimitive.content)
        for (privateValue in listOf(reading.id, ritual.id, unseen.id, unseen.title, world.profile.name,
            reading.notes, reading.tags, reading.project, reading.checklist.single(), "id-privato")) {
            assertFalse(session.prompt.contains(privateValue))
        }
        val empty = open(ids = emptySet())
        assertTrue(empty.selection.isEmpty())
        assertFalse(empty.prompt.contains(reading.title))
        rejected { empty.preview(world, empty.response(edit), now) }
    }

    @Test fun rejectsMissingArchivedOrOversizedSelectionsAndEmptyRequests() {
        rejected { open(ids = setOf("missing")) }
        rejected { open(world.copy(tasks = listOf(reading.copy(archived = true), ritual))) }
        rejected { PlanSession.open(world, emptySet(), "  ", now) }
        rejected { PlanSession.open(world, emptySet(), "a".repeat(1601), now) }
        val many = List(31) { reading.copy(id = "id-$it") }
        rejected { open(world.copy(tasks = many), many.map { it.id }.toSet()) }
        val long = reading.copy(title = "è".repeat(12_000))
        rejected { open(world.copy(tasks = listOf(long)), setOf(long.id)) }
    }

    @Test fun oneConsentCommitsNewEditAndMoveWithoutChangingPersonalDataOrRewards() {
        val session = open()
        val preview = session.preview(world, session.response(edit, move, event), now)
        assertEquals(3, preview.lines.size)
        assertEquals(reading, preview.lines.first().old)
        assertEquals(moved.movedTo, preview.lines[1].fromDate)
        assertEquals(Action.Move(key, "2030-01-09"), preview.lines[1].action)
        assertTrue(preview.requiresConsent)
        rejected { preview.applyTo(world, now, consent = false) }
        assertEquals(listOf(reading, ritual, unseen), world.tasks)
        assertEquals(moved, world.progressOf(key))
        val accepted = preview.applyTo(world, now + 1, consent = true)
        val renamed = accepted.tasks.single { it.id == reading.id }
        assertEquals(reading.copy(title = "Leggere il terzo capitolo", time = 605, reminders = listOf(5, 30),
            revision = reading.revision + 1), renamed)
        assertEquals(moved.copy(movedTo = "2030-01-09"), accepted.progressOf(key))
        assertTrue(ritual in accepted.tasks && unseen in accepted.tasks)
        val created = accepted.tasks.single { it.kind == Kind.EVENT }
        assertTrue(created.binding)
        assertEquals(now + 1, created.bindingSince)
        assertEquals(10, created.grace)
        assertEquals("Prova orchestra", created.title)
        assertEquals(1215, created.time)
        assertEquals(75, created.duration)
        assertEquals(world.profile.zone, created.zone)
        assertEquals(world.profile, accepted.profile)
        assertEquals(world.entries, accepted.entries)
        rejected { preview.applyTo(accepted, now + 2, consent = true) }
    }

    @Test fun unbindingOrMovingAnExistingCommitmentAlsoRequiresConsent() {
        val bound = ritual.copy(binding = true, bindingSince = now, grace = 15)
        val w = world.copy(tasks = listOf(reading, bound, unseen))
        val session = open(w)
        val remove = """{"op":"edit","id":"T2","binding":false}"""
        for (change in listOf(remove, move)) {
            val proposal = session.preview(w, session.response(change), now)
            assertTrue(proposal.requiresConsent)
            rejected { proposal.applyTo(w, now, false) }
            val updated = proposal.applyTo(w, now, true)
            if (change == remove) {
                val task = updated.tasks.single { it.id == bound.id }
                assertFalse(task.binding)
                assertEquals(0, task.grace)
                assertNull(task.bindingSince)
            } else assertEquals("2030-01-09", updated.progressOf(key).movedTo)
        }
    }

    @Test fun optionalCreationIsStableAndCannotBeInsertedTwice() {
        val session = open(ids = emptySet())
        val response = session.response(create)
        val first = session.preview(world, response, now)
        val again = session.preview(world, response, now + 1)
        assertFalse(first.requiresConsent)
        assertEquals(first.lines.single().task.id, again.lines.single().task.id)
        val saved = first.applyTo(world, now + 2, false)
        val ritual = saved.tasks.single { it.title == "Nuotare" }
        assertEquals(Repeat.DAILY, ritual.repeat)
        assertEquals(12, ritual.goal)
        assertFalse(ritual.binding)
        rejected { first.applyTo(saved, now + 3, false) }
        rejected { again.applyTo(saved, now + 3, false) }
        rejected { session.preview(saved, response, now + 3) }
        rejected { session.preview(world, session.response(create, create), now) }
        rejected { session.preview(world, session.response(create, event, create), now) }
    }

    @Test fun invalidDatesKindsAndUnapprovedOperationsAreRejectedBeforeAnyWrite() {
        val session = open()
        val invalid = listOf(
            """{"op":"complete","id":"T1"}""",
            """{"op":"delete","id":"T1"}""",
            """{"op":"edit","id":"T3","title":"Altro"}""",
            """{"op":"edit","id":"${unseen.id}","title":"Altro"}""",
            """{"op":"edit","id":"T1","kind":"EVENT"}""",
            """{"op":"edit","id":"T1","duration":15}""",
            """{"op":"edit","id":"T1","goal":3}""",
            """{"op":"edit","id":"T1","title":"Leggere"}""",
            """{"op":"edit","id":"T1","time":null}""",
            """{"op":"edit","id":"T1","time":"24:00"}""",
            """{"op":"edit","id":"T1","date":"2030-02-29"}""",
            """{"op":"edit","id":"T1","title":"test\u202e"}""",
            """{"op":"edit","id":"T1","binding":"true"}""",
            """{"op":"edit","id":"T1","grace":12}""",
            """{"op":"edit","id":"T1","priority":"2"}""",
            """{"op":"edit","id":"T1","priority":4}""",
            """{"op":"edit","id":"T1","reminders":[1,2,3,4,5,6]}""",
            """{"op":"edit","id":"T1","reminders":[-1]}""",
            """{"op":"edit","id":"T1","repeat":"YEARLY"}""",
            """{"op":"new","kind":"EVENT","title":"Visita","date":"2030-01-06","binding":true}""",
            event.replace("EVENT", "BONUS"),
            event.replace("2030-01-15", "2029-01-15"),
            create.replace("12", "0"),
            move.replace("2030-01-04", "2030-01-05"),
            move.replace("2030-01-09", "2030-01-08"),
            move.replace("T2", "T1")
        )
        for (bad in invalid) rejected { session.preview(world, session.response(bad), now) }
        for (field in listOf("xp", "gold", "grade", "stat", "notes", "tags", "checklist", "difficulty", "revision", "archived")) {
            val bad = """{"op":"edit","id":"T1","$field":42}"""
            rejected { session.preview(world, session.response(move, bad), now) }
        }
        assertEquals(moved, world.progressOf(key))
        assertEquals(reading, world.tasks.first())
    }

    @Test fun invalidEnvelopesWrongSessionsDuplicateReferencesAndLimitsAreRejected() {
        val session = open()
        val valid = session.response(edit)
        val invalid = listOf(
            "not JSON", "[]", "{}", session.response(), session.response("null"),
            valid.replace(session.id, open().id),
            valid.replace("\"changes\"", "\"reward\":10,\"changes\""),
            session.response(edit, edit),
            session.response(*Array(21) { create.replace("Nuotare", "Nuotare $it") }),
            session.response(create.replace("Nuotare", "é".repeat(8_001)))
        )
        for (bad in invalid) rejected { session.preview(world, bad, now) }
    }

    @Test fun sessionExpiryAndClockRollbackApplyToPreviewAndConfirmation() {
        val session = open()
        val response = session.response(edit)
        val proposal = session.preview(world, response, session.expires - 1)
        assertEquals(now + 30 * 60_000L, session.expires)
        for (invalidTime in listOf(now - 1, session.expires, session.expires + 1)) {
            rejected { session.preview(world, response, invalidTime) }
            rejected { proposal.applyTo(world, invalidTime, false) }
        }
        val deadline = event.replace("2030-01-15", day).replace("20:15", "00:20").replace("\"grace\":10", "\"grace\":0")
        val close = session.preview(world, session.response(deadline), now)
        val cutoff = now + 5 * 60_000L
        assertTrue(close.applyTo(world, cutoff, true).tasks.last().binding)
        rejected { close.applyTo(world, cutoff + 1, true) }
    }

    @Test fun staleSelectionAndClosedOrPausedOccurrencesCannotBeOverwritten() {
        val session = open()
        val raw = session.response(edit, move)
        val preview = session.preview(world, raw, now)
        val stale = listOf(
            world.copy(profile = world.profile.copy(zone = "UTC")),
            world.copy(profile = world.profile.copy(difficulty = Difficulty.ADEPT)),
            world.copy(tasks = listOf(ritual, unseen)),
            world.copy(tasks = listOf(reading.copy(notes = "Modificata"), ritual, unseen)),
            world.copy(progress = listOf(moved.copy(count = 3))),
            world.copy(pauses = listOf(Pause("2030-01-08", "2030-01-08", ritual.id)))
        )
        for (changed in stale) {
            rejected { session.preview(changed, raw, now) }
            rejected { preview.applyTo(changed, now, true) }
            changed.tasks.firstOrNull { it.id == reading.id }?.let {
                assertEquals(reading.revision, it.revision)
                assertEquals(reading.title, it.title)
            }
        }
        val closed = world.copy(progress = listOf(moved.copy(status = Status.DONE),
            Progress(Key(reading.id, reading.date), status = Status.DONE)))
        val later = open(closed)
        rejected { later.preview(closed, later.response(move), now) }
        rejected { later.preview(closed, later.response(edit), now) }
        val unrelated = unseen.copy(title = "Modifica locale")
        val updated = preview.applyTo(world.copy(tasks = listOf(reading, ritual, unrelated)), now, false)
        assertTrue(unrelated in updated.tasks)
    }
}
