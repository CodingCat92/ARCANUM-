package it.arcanum.domain

import java.time.LocalDate
import java.time.ZoneId

internal object Validation {
    fun date(iso: String) {
        require(iso.length == 10 && runCatching { LocalDate.parse(iso).year in 1..9999 }.getOrDefault(false)) {
            "Data non valida. Inserisci una data di calendario."
        }
    }

    private fun zone(id: String) {
        require(runCatching { ZoneId.of(id) }.isSuccess) { "Fuso orario sconosciuto." }
    }

    fun task(t: Task) {
        require(t.id.isNotBlank()) { "Manca l'identificativo dell'attività." }
        require(t.title.isNotBlank()) { "Inserisci il titolo." }
        if (t.date.isNotEmpty()) date(t.date)
        zone(t.zone)
        require(t.time == null || (t.date.isNotEmpty() && t.time in 0..1439)) {
            "Seleziona una data e un orario valido."
        }
        require(t.kind != Kind.EVENT || t.date.isNotEmpty()) { "Scegli una data per l'appuntamento." }
        require(t.repeat == Repeat.NONE || t.date.isNotEmpty()) { "Scegli la prima data della serie." }
        require(t.interval > 0 && t.goal > 0) { "Intervallo e obiettivo devono essere positivi." }
        require(t.weekdays.all { it in 1..7 }) { "Giorni della settimana non validi." }
        t.until?.let {
            date(it)
            require(t.date.isNotEmpty() && it >= t.date) { "La serie termina prima dell'inizio." }
        }
        require(t.duration >= 0 && t.grace >= 0) { "Durata e grazia non possono essere negative." }
        require(t.grade in 1..5 && t.priority in 0..3) { "Grado o priorità non validi." }
        require(!t.binding || (t.date.isNotEmpty() && t.time != null)) {
            "Un impegno vincolante richiede una scadenza con data e ora."
        }
        require(t.reminders.isEmpty() || (t.time != null && t.reminders.all { it >= 0 })) {
            "Per i promemoria imposta data, ora e anticipi validi."
        }
        require(t.revision in 0 until Int.MAX_VALUE) { "Revisione non valida." }
    }

    fun pause(p: Pause, tasks: Set<String>) {
        date(p.start)
        date(p.end)
        require(p.start <= p.end) { "La sospensione deve finire il giorno di inizio o dopo." }
        require(p.taskId == null || p.taskId in tasks) { "Attività da sospendere non trovata." }
    }

    fun settings(s: Settings) {
        require(listOfNotNull(s.quietStart, s.quietEnd).all { it in 0..1439 }) { "Fascia di silenzio non valida." }
    }

    fun world(w: World) {
        AdventureRules.validate(w)
        val p = w.profile
        zone(p.zone)
        settings(w.settings)
        require(p.xp >= 0 && p.gold >= 0 && p.essence >= 0 && p.mana >= 0 && p.bestLevel >= 1 &&
            p.corruption in 0.0..100.0 && p.growth.values.all { it >= -70 }) { "Profilo non valido." }
        val debt = p.debt
        require(debt.xp >= 0 && debt.gold >= 0 && debt.essence >= 0 && debt.mana >= 0 &&
            debt.growth.values.all { it >= 0 }) { "Rettifica non valida." }
        val tasks = w.tasks.associateBy { it.id }
        require(tasks.size == w.tasks.size) { "Attività duplicate." }
        w.tasks.forEach(::task)
        w.pauses.forEach { pause(it, tasks.keys) }
        val ledger = w.entries.associateBy { it.id }
        require(ledger.size == w.entries.size) { "Movimenti duplicati." }
        for (e in w.entries) {
            require(e.id.isNotBlank() && e.key.taskId.isNotBlank() && e.version == 1 && e.grossXp >= 0 &&
                e.corruption in -100.0..100.0) { "Movimento non valido." }
            if (e.key.date.isNotEmpty()) date(e.key.date)
            if (e.reference != null) {
                require(ledger[e.reference]?.key?.taskId == e.key.taskId && e.id != e.reference) {
                    "Riferimento alla ricevuta non valido."
                }
            }
            e.reward?.let {
                require(it.xp >= 0 && it.gold >= 0 && it.essence >= 0 && it.mana >= 0 && it.growth >= 0) {
                    "Ricompensa non valida."
                }
            }
        }
        val keys = mutableSetOf<Key>()
        for (row in w.progress) {
            val t = requireNotNull(tasks[row.key.taskId]) { "Attività mancante nella cronologia." }
            if (row.key.date.isNotEmpty()) date(row.key.date)
            row.movedTo?.let(::date)
            require(keys.add(row.key)) { "Occorrenza duplicata." }
            require(!row.late || row.status == Status.DONE) { "Registrazione tardiva incoerente." }
            require(row.count >= 0 && row.checked.all { it in t.checklist.indices } &&
                row.measurements.values.all { it > 0 }) { "Avanzamento non valido." }
            if (row.receiptId != null) {
                require(ledger[row.receiptId]?.key?.taskId == t.id) { "Ricevuta mancante o non pertinente." }
            }
        }
    }
}
