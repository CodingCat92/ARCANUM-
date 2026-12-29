package it.arcanum

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID
import java.time.ZoneId
import java.util.Locale

private val draftCodec = Json { encodeDefaults = true }
private val taskSaver = Saver<Task, String>(
    save = { draftCodec.encodeToString(Task.serializer(), it) },
    restore = { draftCodec.decodeFromString(Task.serializer(), it) }
)
internal fun Task.forStorage() = copy(
    title = title.trim(),
    unit = unit.trim().ifBlank { "volte" },
    project = project.trim(), tags = tags.trim(),
    checklist = checklist.map { it.trim() }.filter { it.isNotEmpty() },
    reminders = reminders.distinct().sorted()
)

internal fun Task.asDuplicate() = copy(
    id = UUID.randomUUID().toString(), title = "$title (copia)",
    binding = false, grace = 0, reminders = emptyList(), archived = false, revision = 0,
    created = System.currentTimeMillis(), bindingSince = null
)

internal fun Task.withoutTime(removeDate: Boolean): Task {
    val cleared = copy(time = null, binding = false, grace = 0, reminders = emptyList(), bindingSince = null)
    return if (removeDate) cleared.copy(
        date = "", repeat = Repeat.NONE, interval = 1, weekdays = emptySet(), until = null
    ) else cleared
}

internal val gradeNames = listOf("I · Minore", "II · Semplice", "III · Ordinaria", "IV · Impegnativa", "V · Epica")
internal val priorityNames = listOf("Bassa", "Normale", "Alta", "Critica")

internal fun entrySummary(entry: Entry): String = with(entry) {
    fun signed(value: Int) = if (value > 0) "+$value" else value.toString()
    buildList {
        if (xp != 0) add("${signed(xp)} XP")
        if (gold != 0) add("${signed(gold)} oro")
        if (essence != 0) add("${signed(essence)} essenza")
        if (growth != 0) {
            val label = if (growth in -1..1) "punto crescita" else "punti crescita"
            add("${signed(growth)} $label per ${stat.label}")
        }
        if (mana != 0) add("${signed(mana)} mana")
        if (corruption != 0.0) add("%+.2f".format(Locale.ITALIAN, corruption)
            .trimEnd('0').trimEnd(',') + " corruzione")
    }.joinToString(" · ").ifEmpty { "Nessuna variazione" }
}

@Composable
internal fun EditorLayout(
    title: String, onClose: () -> Unit, kind: Kind, simple: Boolean,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onClose)
    CompositionLocalProvider(LocalEditorSimple provides simple) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            Box(contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                    Box(Modifier.fillMaxWidth()) {
                        if (!simple) {
                            Painting(R.drawable.aetherion, Modifier.matchParentSize())
                            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                                0f to Ink.copy(.9f), .46f to Ink.copy(.75f),
                                .78f to Ink.copy(.46f), 1f to Ink.copy(.85f)
                            )))
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!simple) Relic(kind.editorArt, Modifier.size(44.dp))
                            Text(
                                title, style = MaterialTheme.typography.headlineSmall,
                                fontFamily = Titles, color = Parchment,
                                modifier = Modifier.weight(1f).semantics { heading() }
                            )
                            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Chiudi", tint = Brass) }
                        }
                    }
                    EditorRule()
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp), content = content
                    )
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), content = footer)
                }
            }
        }
    }
}

@Composable
fun TaskEditor(world: World, initial: Task, onSave: (Task) -> Unit, onDismiss: () -> Unit) {
    val existing = world.tasks.any { it.id == initial.id }
    val start = if (existing) initial else initial.copy(difficulty = world.profile.difficulty)
    var draft by rememberSaveable(initial.id, stateSaver = taskSaver) { mutableStateOf(start) }
    var dialog by rememberSaveable(initial.id) { mutableStateOf("") }
    var error by rememberSaveable(initial.id) { mutableStateOf<String?>(null) }
    var schedule by rememberSaveable(initial.id) { mutableStateOf(false) }
    var deadlineDay by rememberSaveable(initial.id) { mutableStateOf("") }
    var rewards by rememberSaveable(initial.id) { mutableStateOf(false) }
    var extras by rememberSaveable(initial.id) { mutableStateOf(false) }
    // A newly accepted commitment uses today's profile. Older ones retain their original risk.
    val task = if (draft.binding && !initial.binding) draft.copy(difficulty = world.profile.difficulty) else draft
    val event = task.kind == Kind.EVENT
    val scheduled = if (existing && task.repeat == Repeat.NONE && task.date == initial.date) {
        val moved = world.progressOf(Key(task.id, initial.date)).movedTo
        if (moved != null) task.copy(date = moved) else task
    } else task
    val update: (Task) -> Unit = { draft = it; error = null }
    val close = { if (draft == start) onDismiss() else dialog = "discard" }
    val saveTitle = if (existing) "Salva modifiche" else when (task.kind) {
        Kind.TASK -> "Salva attività"
        Kind.HABIT -> "Salva abitudine"
        Kind.EVENT -> "Salva appuntamento"
    }
    val title = if (existing) "Modifica" else when (task.kind) {
        Kind.TASK -> "Nuova attività"
        Kind.HABIT -> "Nuova abitudine"
        Kind.EVENT -> "Nuovo appuntamento"
    }
    fun save() {
        val result = task.forStorage()
        try {
            Engine.validate(result)
        } catch (e: IllegalArgumentException) {
            error = e.message ?: "Controlla i campi prima di salvare."
            return
        }
        val changedDeadline = !existing || !initial.binding || task.time != initial.time ||
            task.date != initial.date || task.grace != initial.grace ||
            task.zone != initial.zone || task.repeat != initial.repeat
        val originalDate = if (initial.repeat == Repeat.NONE) initial.date else task.date
        if (result.binding && !result.archived && result.repeat == Repeat.NONE && changedDeadline &&
            world.progressOf(Key(task.id, originalDate)).status == Status.OPEN &&
            (Engine.cutoff(scheduled, scheduled.date) ?: Long.MIN_VALUE) < System.currentTimeMillis()
        ) {
            error = "Il termine è già passato. Scegli una scadenza futura o disattiva il vincolo."
            return
        }
        if (result.binding) dialog = "binding" else onSave(result)
    }
    EditorLayout(title, close, task.kind, world.settings.simple, footer = {
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            })
        }
        EnchantedButton(
            saveTitle, onClick = ::save, enabled = task.title.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 52.dp)
        )
    }) {
        OutlinedTextField(
            task.title, { update(task.copy(title = it)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Titolo") }, placeholder = { Text("Che cosa vuoi fare?") },
            shape = CutCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Bronze, focusedBorderColor = Brass,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )
        EditorPane {
            EditorChoice("Tipo", task.kind, Kind.entries, { it.label }) { kind ->
                if (kind != task.kind) {
                    val habit = kind == Kind.HABIT
                    val next = task.copy(
                        kind = kind,
                        date = if (kind != Kind.TASK && task.date.isBlank())
                            LocalDate.now(ZoneId.of(task.zone)).toString() else task.date,
                        repeat = if (habit && task.repeat == Repeat.NONE) Repeat.DAILY else task.repeat,
                        goal = if (habit) task.goal else 1
                    )
                    update(next)
                    schedule = true
                }
            }
            if (task.kind == Kind.HABIT) {
                EditorNumber("Obiettivo per ogni occorrenza", task.goal) { update(task.copy(goal = it)) }
                OutlinedTextField(
                    task.unit, { update(task.copy(unit = it)) }, Modifier.fillMaxWidth(),
                    label = { Text("Unità, ad esempio pagine") }, singleLine = true
                )
            }
            EditorRule()
            EditorRow("Quando e promemoria",
                task.scheduleText() + if (task.reminders.isEmpty()) "" else " · ${task.reminders.size} avvisi",
                schedule, RelicKind.CALENDAR
            ) { schedule = !schedule }
            if (schedule) EditorSchedule(task, world.settings.notifications, update)
            if (existing && initial.repeat != Repeat.NONE) {
                EditorHint("Le modifiche riguardano la serie. Per spostare una sola data usa Riprogramma nei dettagli.")
            }
        }
        EditorPane {
            val needsTime = task.date.isBlank() || task.time == null
            val note = when {
                needsTime -> "Scegli data e ora per attivare il vincolo."
                !task.binding && event -> "Appuntamento facoltativo. Nessuna ricompensa o penalità."
                !task.binding -> "Se lasci la voce facoltativa non subirai penalità."
                event -> "Conta l’ora d’inizio, indipendentemente dalla durata. Nessuna ricompensa."
                task.kind == Kind.HABIT -> "Raggiungi l’obiettivo entro ogni scadenza per evitare la penalità."
                else -> "Una scadenza mancata comporta perdite nel gioco."
            }
            EditorToggle("Vincolante", task.binding, note, RelicKind.SHIELD) { enabled ->
                if (enabled && needsTime) {
                    deadlineDay = task.date
                    dialog = if (deadlineDay.isBlank()) "deadline" else "deadlineTime"
                } else {
                    update(task.copy(binding = enabled, grace = if (enabled) task.grace else 0,
                        bindingSince = task.bindingSince.takeIf { enabled }))
                }
            }
            if (task.binding) {
                EditorNumber("Grazia in minuti", task.grace) { update(task.copy(grace = it)) }
                if (task.repeat == Repeat.NONE) {
                    scheduled.deadlineLabel()?.let { EditorHint("Completa entro il $it · ${task.zone}") }
                } else EditorHint("La grazia si aggiunge all’orario di ogni occorrenza della serie.")
                Text("Penalità prevista · ${task.difficulty.title()}", color = MaterialTheme.colorScheme.error)
                Text(entrySummary(Engine.penalty(task)))
                if (!world.settings.notifications || task.reminders.isEmpty()) {
                    EditorHint("Nessun avviso attivo. Il vincolo resta valido anche senza promemoria.")
                }
            }
            if (!event || task.binding) {
                EditorRule()
                EditorRow(
                    if (event) "Grado e rischio" else "Progressione",
                    "${task.stat.label} · ${gradeNames[task.grade - 1]} · Priorità ${priorityNames[task.priority].lowercase()}",
                    rewards, task.stat.art
                ) { rewards = !rewards }
                if (rewards) {
                    EditorChoice("Grado", task.grade, (1..5).toList(), { gradeNames[it - 1] }) {
                        update(task.copy(grade = it))
                    }
                    EditorChoice("Priorità", task.priority, (0..3).toList(), { priorityNames[it] }) {
                        update(task.copy(priority = it))
                    }
                    EditorChoice("Statistica", task.stat, Stat.entries, { it.label }) {
                        update(task.copy(stat = it))
                    }
                }
            }
        }
        EditorPane {
            val summary = buildList {
                task.project.takeIf { it.isNotBlank() }?.let { add(it) }
                if (task.checklist.isNotEmpty()) add("${task.checklist.size} passaggi")
                if (task.notes.isNotBlank()) add("Note")
                if (task.tags.isNotBlank()) add("Tag")
            }.joinToString(" · ")
            EditorRow("Altre opzioni", summary.ifBlank { "Progetto, checklist, note e tag" }, extras, RelicKind.BOOK) {
                extras = !extras
            }
            if (extras) EditorExtras(task, update)
        }
        if (!event && !world.settings.simple) {
            val preview = remember(
                world, task.id, task.kind, task.date, task.zone, task.repeat, task.interval,
                task.weekdays, task.until, task.grade, task.priority, task.stat
            ) {
                if (task.interval > 0) Engine.preview(world, task, System.currentTimeMillis()) else null
            }
            if (preview != null) {
                EditorPane {
                    EditorHeading("Ricompensa prevista", RelicKind.CHEST)
                    Text(entrySummary(preview), color = Sea)
                }
            }
        }
    }

    when (dialog) {
        "discard" -> EditorConfirm("Scartare le modifiche?", "La bozza non verrà salvata.", "Scarta",
            { dialog = "" }) { dialog = ""; onDismiss() }
        "binding" -> EditorConfirm(
            "Confermi il vincolo in modalità ${task.difficulty.title()}?",
            scheduled.bindingConsent(),
            "Conferma e salva", { dialog = "" }
        ) { dialog = ""; onSave(task.forStorage()) }
        "deadline" -> PickDate(task.date.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
            ?: LocalDate.now(ZoneId.of(task.zone)), {
            deadlineDay = it.toString()
            dialog = "deadlineTime"
        }, { dialog = "" })
        "deadlineTime" -> EditorDeadlineTime(task.time, {
            update(task.copy(date = deadlineDay, time = it, binding = true))
            dialog = ""
        }, { dialog = "" })
    }
}

@Composable
private fun EditorExtras(task: Task, update: (Task) -> Unit) {
    OutlinedTextField(task.project, { update(task.copy(project = it)) }, Modifier.fillMaxWidth(),
        singleLine = true, label = { Text("Progetto o categoria") })
    EditorHeading("Checklist")
    task.checklist.forEachIndexed { index, text ->
        OutlinedTextField(
            text, { value ->
                update(task.copy(checklist = task.checklist.toMutableList().apply { set(index, value) }))
            },
            Modifier.fillMaxWidth(), singleLine = true, label = { Text("Passaggio ${index + 1}") },
            trailingIcon = {
                IconButton(onClick = {
                    update(task.copy(checklist = task.checklist.toMutableList().apply { removeAt(index) }))
                }) { Icon(Icons.Outlined.Close, "Rimuovi passaggio ${index + 1}") }
            }
        )
    }
    OutlinedButton(onClick = { update(task.copy(checklist = task.checklist + "")) }) {
        Text("Aggiungi passaggio")
    }
    OutlinedTextField(task.notes, { update(task.copy(notes = it)) }, Modifier.fillMaxWidth(),
        label = { Text("Note") }, minLines = 2)
    OutlinedTextField(task.tags, { update(task.copy(tags = it)) }, Modifier.fillMaxWidth(),
        singleLine = true, label = { Text("Tag separati da virgole") })
}
