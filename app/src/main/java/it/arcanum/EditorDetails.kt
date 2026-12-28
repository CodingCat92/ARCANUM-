package it.arcanum

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val entryTime = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.ITALIAN)

@Composable
fun TaskDetails(
    world: World, key: Key, onAction: (Action) -> Unit,
    onEdit: (Task) -> Unit, onDismiss: () -> Unit
) {
    val task = world.tasks.firstOrNull { it.id == key.taskId } ?: return
    val p = world.progressOf(key)
    val day = p.movedTo ?: key.date
    val zone = ZoneId.of(task.zone)
    val localDay = day.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
    val habit = task.kind == Kind.HABIT
    val series = task.repeat != Repeat.NONE
    val done = p.status == Status.DONE
    val paused = Engine.isPaused(world, key)
    val valid = if (key.date.isBlank()) task.date.isBlank() else Engine.occurs(task, LocalDate.parse(key.date))
    val now = System.currentTimeMillis()
    val future = Engine.isFuturePeriod(world, key, now)
    val active = !paused && !task.archived && valid && !future
    var dialog by rememberSaveable(key.taskId, key.date) { mutableStateOf("") }
    val history = remember(world.entries, key.taskId) {
        world.entries.asReversed().filter { it.key.taskId == key.taskId }
    }
    val statusText = when {
        task.archived -> "Archiviata"
        !valid -> "Occorrenza rimossa dalla serie"
        paused -> "Sospesa"
        done -> "Completata"
        future -> "Il periodo non è ancora iniziato"
        p.status == Status.FAILED -> "Scadenza mancata"
        p.count > 0 || p.checked.isNotEmpty() -> "In corso"
        else -> "Da iniziare"
    }

    EditorLayout(task.kind.label, onDismiss, task.kind, world.settings.simple, footer = {
        if (active) {
            val label = when {
                done -> "Annulla completamento"
                p.status == Status.FAILED -> "Registra in ritardo"
                habit -> "Segna obiettivo raggiunto"
                else -> "Completa"
            }
            EnchantedButton(
                label, onClick = {
                    if (done) dialog = "undo" else onAction(Action.Complete(key))
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 52.dp)
            )
        }
    }) {
        EditorPane {
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!world.settings.simple) {
                    val art = if (task.kind == Kind.EVENT) RelicKind.COMPASS else task.stat.art
                    Relic(art, Modifier.size(54.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        task.title, style = MaterialTheme.typography.titleLarge, color = Parchment,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        statusText, color = if (p.status == Status.FAILED) MaterialTheme.colorScheme.error else Sea,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
            EditorRule()
            Text(task.copy(date = day).scheduleText())
            if (task.time != null) EditorHint(task.zone)
            if (task.duration > 0) EditorHint("Durata prevista · ${task.duration} min")
            task.until?.let { EditorHint("Fine serie inclusa · ${LocalDate.parse(it).format(editorDate)}") }
            if (p.movedTo != null && key.date.isNotBlank()) {
                EditorHint("Spostata dal ${LocalDate.parse(key.date).format(editorDate)}")
            }
            if (task.reminders.isNotEmpty()) {
                EditorHint("Promemoria · " + task.reminders.joinToString(" · ", transform = ::reminderLabel))
            }
            p.snoozedUntil?.takeIf { it > now }?.let {
                EditorHint("Avviso posticipato al " + entryTime.format(Instant.ofEpochMilli(it).atZone(zone)))
            }
            if (task.project.isNotBlank()) Text(task.project, color = MaterialTheme.colorScheme.primary)
            if (task.notes.isNotBlank()) Text(task.notes)
            if (task.tags.isNotBlank()) EditorHint("Tag · " + task.tags)
            OutlinedButton(onClick = { onEdit(task) }) { Text(if (series) "Modifica serie" else "Modifica") }
        }
        if (habit) {
            EditorPane {
                EditorHeading("Obiettivo", RelicKind.FOCUS)
                Text(
                    "${p.count} / ${task.goal} ${task.unit}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                LinearProgressIndicator(
                    progress = { (p.count.toFloat() / task.goal).coerceIn(0f, 1f) },
                    color = Sea, trackColor = Ink, modifier = Modifier.fillMaxWidth()
                )
                val streak = remember(world, key) { Engine.streak(world, key) }
                EditorHint("Serie attuale · $streak")
                if (active) {
                    var amount by rememberSaveable(key.taskId, key.date) { mutableIntStateOf(1) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorNumber("Quantità", amount, Modifier.weight(1f)) { amount = it }
                        OutlinedButton(onClick = {
                            onAction(Action.Count(key, amount))
                            amount = 1
                        }, enabled = amount > 0) { Text("Registra") }
                    }
                    if (done) EditorHint("Le aggiunte aggiornano il totale senza un altro premio.")
                }
            }
        }
        if (task.checklist.isNotEmpty()) {
            EditorPane {
                EditorHeading("Checklist · ${p.checked.size} di ${task.checklist.size}", RelicKind.BOOK)
                task.checklist.forEachIndexed { index, text ->
                    val checked = index in p.checked
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(checked, enabled = active, role = Role.Checkbox) {
                                onAction(Action.Check(key, index, it))
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Checkbox(checked, onCheckedChange = null, enabled = active)
                        Text(text)
                    }
                }
            }
        }
        if (task.kind != Kind.EVENT && !world.settings.simple) {
            EditorPane {
                EditorHeading("Progressione", RelicKind.CHEST)
                Text("${task.stat.label} · ${gradeNames[task.grade - 1]}")
                EditorHint("Priorità ${priorityNames[task.priority].lowercase()}")
                if (p.status == Status.FAILED) {
                    EditorHint("Puoi registrare il lavoro svolto. La penalità resta nello storico.")
                } else if (active && !done) {
                    val preview = remember(world, key) {
                        Engine.preview(world, task, System.currentTimeMillis(), key)
                    }
                    EditorHint("Ricompensa prevista · ${entrySummary(preview)}")
                }
                if (task.binding && p.status == Status.OPEN) {
                    Text("Vincolante · ${task.grace} min di grazia", color = MaterialTheme.colorScheme.error)
                    EditorHint("Penalità prevista · ${entrySummary(Engine.penalty(task))}")
                }
            }
        } else if (task.binding && p.status == Status.OPEN) {
            EditorHint("Vincolante · ${task.grace} min di grazia · ${entrySummary(Engine.penalty(task))}")
        }
        if (!task.archived && valid && p.status == Status.OPEN && localDay != null) {
            EditorPane {
                EditorHeading(if (series) "Questa occorrenza" else "Pianificazione", RelicKind.CALENDAR)
                if (!paused) {
                    TextButton(onClick = { dialog = "move" }) { Text("Riprogramma") }
                    TextButton(onClick = { dialog = "pause" }) { Text("Sospendi") }
                    if (world.settings.notifications && task.reminders.isNotEmpty()) {
                        TextButton(onClick = {
                            onAction(Action.Snooze(key, System.currentTimeMillis() + 10 * 60_000L))
                        }) { Text("Ricordamelo tra 10 minuti") }
                        EditorHint("L’avviso non cambia la scadenza.")
                    }
                } else {
                    val today = LocalDate.now(ZoneId.of(world.profile.zone)).toString()
                    val pause = world.pauses.firstOrNull {
                        it.taskId == task.id && day in it.start..it.end && it.end >= today
                    }
                    if (pause != null) {
                        EditorHint("Sospesa fino al ${LocalDate.parse(pause.end).format(editorDate)} incluso.")
                        TextButton(onClick = { onAction(Action.Resume(pause)) }) { Text("Riprendi da oggi") }
                    } else EditorHint("Nessuna penalità per la data sospesa. Le sospensioni generali sono nelle impostazioni.")
                }
            }
        }
        if (history.isNotEmpty()) {
            EditorPane {
                var limit by rememberSaveable(key.taskId) { mutableIntStateOf(3) }
                EditorHeading(if (series) "Movimenti della serie" else "Movimenti", RelicKind.HOURGLASS)
                history.take(limit).forEach { entry ->
                    Text(entry.reason)
                    EditorHint(entryTime.format(Instant.ofEpochMilli(entry.at).atZone(zone)))
                    EditorHint(entrySummary(entry))
                }
                if (history.size > limit) TextButton(onClick = { limit += 10 }) { Text("Mostra altri") }
            }
        }
        EditorPane {
            EditorHeading(if (series) "Gestisci la serie" else "Gestisci", RelicKind.FEATHER)
            TextButton(onClick = { onEdit(task.asDuplicate()) }) { Text("Duplica come facoltativa") }
            TextButton(onClick = { dialog = "archive" }) {
                Text(if (task.archived) "Ripristina dall’archivio" else "Archivia")
            }
            TextButton(onClick = { dialog = "delete" }) {
                Text(if (series) "Elimina serie" else "Elimina", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    val cancel = { dialog = "" }
    when (dialog) {
        "undo" -> EditorConfirm(
            "Annullare il completamento?",
            "La voce tornerà aperta. Le ricompense ricevute verranno stornate. " +
                "Le eventuali risorse già spese saranno compensate sui premi futuri." +
                (if (habit) " Il conteggio tornerà a zero." else "") +
                (if (task.binding) " Se il termine è trascorso si applica la penalità prevista." else ""),
            "Riapri", cancel
        ) { cancel(); onAction(Action.Undo(key)) }
        "move" -> PickDate(localDay ?: LocalDate.now(zone), {
            cancel()
            onAction(Action.Move(key, it.toString()))
        }, cancel)
        "pause" -> EditorConfirm(
            "Sospendere questa data?",
            "Il ${localDay?.format(editorDate)} non ci saranno promemoria, premi o penalità per questa voce.",
            "Sospendi", cancel
        ) { cancel(); onAction(Action.Suspend(Pause(day, day, task.id))) }
        "archive" -> EditorConfirm(
            if (task.archived) "Ripristinare la voce?" else "Archiviare la voce?",
            if (task.archived) "La voce tornerà visibile con le scadenze e gli avvisi configurati."
            else "Le date della voce usciranno dall’agenda. Le registrazioni resteranno disponibili nell’archivio.",
            if (task.archived) "Ripristina" else "Archivia", cancel
        ) { cancel(); onAction(Action.Save(task.copy(archived = !task.archived))) }
        "delete" -> EditorConfirm(
            if (series) "Eliminare tutta la serie?" else "Eliminare la voce?",
            "Rimuoverai la voce, le registrazioni e i promemoria. I movimenti già contabilizzati restano. " +
                "L’operazione è definitiva.",
            "Elimina", cancel
        ) { cancel(); onAction(Action.Delete(task.id)) }
    }
}
