package it.arcanum

import it.arcanum.domain.*
import java.io.ByteArrayInputStream
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class BackupTest {
    private val password = "Il sentiero dell’acqua 42"
    private val task = Task(id = "s", title = "Visita oculistica", date = "2026-03-29", time = 600, zone = "Europe/Rome")
    private val key = Key(task.id, task.date)
    private val now = Instant.parse("2026-03-29T05:10:00Z").toEpochMilli()
    private val completed = Engine.apply(World(tasks = listOf(task)), Action.Complete(key), now)

    @Test fun encryptedRoundTripIncludesReceiptsAndDates() {
        val data = Backup.encode(completed, password)
        assertFalse(data.decodeToString().contains(task.title))
        assertEquals(completed, Backup.read(ByteArrayInputStream(data), password))
        assertFalse(data.contentEquals(Backup.encode(completed, password)))
    }

    @Test fun rejectWrongPasswordTruncationTamperingAndUnknownVersion() {
        val data = Backup.encode(completed, password)
        fun rejects(bytes: ByteArray, pass: String = password) {
            assertThrows(IllegalArgumentException::class.java) { Backup.decode(bytes, pass) }
        }
        rejects(data, "Password diversa")
        rejects(data.copyOfRange(0, 4))
        rejects(data.copyOf(data.size - 1))
        rejects(data.clone().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() })
        rejects(data.clone().apply { this[7] = 2 })
    }

    @Test fun rejectWeakPasswordAndBrokenLinks() {
        assertThrows(IllegalArgumentException::class.java) { Backup.encode(completed, "breve") }
        val invalid = completed.copy(tasks = emptyList())
        assertThrows(IllegalArgumentException::class.java) { Backup.encode(invalid, password) }
        assertThrows(IllegalArgumentException::class.java) { Backup.personal(invalid, World()) }
    }

    @Test fun calendarImportKeepsLocalConflictsAndDoesNotPayTwice() {
        val overlap = task.copy(id = "abc", title = "Versione locale")
        val current = World(tasks = listOf(overlap))
        val incoming = completed.copy(tasks = listOf(task, overlap.copy(title = "Versione esterna")))
        val merged = Backup.personal(incoming, current)
        assertEquals(listOf(overlap, task), merged.tasks)
        assertEquals(current.profile, merged.profile)
        assertEquals(Status.DONE, merged.progressOf(key).status)
        assertNull(merged.progressOf(key).receiptId)
        val undone = Engine.apply(merged, Action.Undo(key), now)
        val redone = Engine.apply(undone, Action.Complete(key), now)
        assertEquals(current.profile, redone.profile)
        assertTrue(redone.entries.isEmpty())
        assertEquals(redone, Backup.personal(incoming, redone))
        val deleted = Engine.apply(completed, Action.Delete(task.id), now)
        assertEquals(deleted, Backup.personal(completed, deleted))
    }

    @Test fun oldObligationsAndGlobalPausesDoNotAffectLocalProfile() {
        val past = task.copy(date = "2001-01-01", binding = true)
        val incoming = World(tasks = listOf(past), pauses = listOf(Pause("2002-01-01", "2002-01-03")))
        val imported = Backup.personal(incoming, World())
        assertEquals(past.id, imported.pauses.single().taskId)
        val reconciled = Engine.apply(imported, Action.Reconcile, System.currentTimeMillis())
        assertTrue(reconciled.entries.isEmpty())
    }
}
