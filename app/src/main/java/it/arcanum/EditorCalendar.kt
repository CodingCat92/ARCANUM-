package it.arcanum

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.arcanum.domain.Engine
import it.arcanum.domain.Kind
import it.arcanum.domain.Repeat
import it.arcanum.domain.Task
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal val editorDate = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ITALIAN)
internal fun editorClock(value: Int): String = "%02d:%02d".format(Locale.ITALIAN, value / 60, value % 60)

private val deadlineFormat = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.ITALIAN)

/** Grace is elapsed time, including across day and daylight saving boundaries. */
internal fun Task.deadlineLabel(day: String = date): String? =
    Engine.cutoff(this, day)?.let { deadlineFormat.format(Instant.ofEpochMilli(it).atZone(ZoneId.of(zone))) }

internal fun Task.graceText() = when (grace) {
    0 -> "Nessuna grazia"
    1 -> "1 minuto di grazia"
    else -> "$grace minuti di grazia"
}

internal fun Task.bindingConsent(): String = buildString {
    appendLine(title.trim())
    appendLine(scheduleText() + " · " + zone)
    if (kind == Kind.EVENT) appendLine("Il termine decorre dall’inizio, indipendentemente dalla durata. Nessuna ricompensa.")
    appendLine(graceText() + ".")
    if (archived) {
        appendLine("Finché la voce è archiviata il vincolo resta sospeso.")
    } else if (repeat == Repeat.NONE) {
        deadlineLabel()?.let { appendLine("Completa entro il $it.") }
    } else {
        appendLine("Il vincolo vale per ogni scadenza della serie a partire dalla conferma.")
    }
    appendLine()
    appendLine("Penalità per ogni scadenza mancata")
    append(entrySummary(Engine.penalty(this@bindingConsent)))
}

internal fun reminderLabel(minutes: Int) = when {
    minutes == 0 -> "All’orario fissato"
    minutes == 1 -> "1 minuto prima"
    minutes == 60 -> "1 ora prima"
    minutes == 1440 -> "1 giorno prima"
    minutes % 1440 == 0 -> "${minutes / 1440} giorni prima"
    minutes % 60 == 0 -> "${minutes / 60} ore prima"
    else -> "$minutes minuti prima"
}

internal fun Task.scheduleText(): String {
    val day = date.takeIf { it.isNotBlank() }?.let { editorDate.format(LocalDate.parse(it)) }
        ?: return "Senza data"
    return listOfNotNull(day, time?.let(::editorClock), repeatText()).joinToString(" · ")
}

internal fun Task.repeatText(): String? {
    val base = when (repeat) {
        Repeat.DAILY -> if (interval > 1) "Ogni $interval giorni" else repeat.label
        Repeat.WEEKLY -> if (interval > 1) "Ogni $interval settimane" else repeat.label
        Repeat.MONTHLY -> if (interval > 1) "Ogni $interval mesi" else repeat.label
        Repeat.NONE -> return null
    }
    val days = weekdays.sorted().joinToString(", ") {
        DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, Locale.ITALIAN)
    }
    return base + if (repeat == Repeat.WEEKLY && days.isNotEmpty()) " · $days" else ""
}

/** Material stores a civil day at UTC midnight, even for users west of UTC. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDate(initial: LocalDate, onSelect: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = minOf(1900, initial.year)..maxOf(2100, initial.year)
    )
    DatePickerDialog(
        shape = CutCornerShape(12.dp),
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = picker.selectedDateMillis != null,
                onClick = {
                    picker.selectedDateMillis?.let {
                        onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                }
            ) { Text("Conferma") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    ) { DatePicker(picker) }
}

@Composable
internal fun EditorDeadlineTime(initial: Int?, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(context) {
        val minute = initial ?: (LocalTime.now().hour * 60)
        val picker = TimePickerDialog(context, { _, h, m -> currentOnSelect(h * 60 + m) },
            minute / 60, minute % 60, true)
        picker.setOnDismissListener { currentOnDismiss() }
        picker.show()
        onDispose {
            picker.setOnDismissListener(null)
            picker.dismiss()
        }
    }
}

@Composable
private fun PickZone(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val zones = remember {
        (listOf(current, ZoneId.systemDefault().id, "Europe/Rome", "UTC") +
            ZoneId.getAvailableZoneIds().sorted()).distinct()
    }
    val results = remember(query) {
        zones.filter { it.replace('_', ' ').contains(query.trim().replace('_', ' '), ignoreCase = true) }
    }
    AlertDialog(
        shape = CutCornerShape(12.dp), containerColor = Ink,
        onDismissRequest = onDismiss, title = { Text("Fuso orario", color = Parchment, fontFamily = Titles) },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), label = { Text("Città o fuso orario") }
                )
                if (results.isEmpty()) Text("Nessuna corrispondenza.")
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(results, key = { it }) { zone ->
                        DropdownMenuItem(text = { Text(zone) }, onClick = { onSelect(zone) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Chiudi") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditorSchedule(task: Task, notifications: Boolean, update: (Task) -> Unit) {
    var dialog by rememberSaveable { mutableStateOf("") }
    val today = LocalDate.now(ZoneId.of(task.zone))
    val date = task.date.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
    val repeating = task.repeat != Repeat.NONE
    val event = task.kind == Kind.EVENT

    EditorRow(if (repeating) "Prima data" else "Data", date?.format(editorDate) ?: "Senza data",
        relic = RelicKind.SUN) {
        dialog = "date"
    }
    if (date != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                EditorRow(if (event) "Inizio" else "Scadenza", task.time?.let(::editorClock) ?: "Senza orario",
                    relic = RelicKind.HOURGLASS) {
                    dialog = "time"
                }
            }
            if (task.time != null) {
                IconButton(onClick = { dialog = "clearTime" }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Rimuovi l’orario")
                }
            }
        }
        EditorRow("Fuso orario", task.zone, relic = RelicKind.COMPASS) { dialog = "zone" }
        if (task.time != null) EditorReminders(task, notifications, update)
        if (task.kind == Kind.TASK) {
            TextButton(onClick = { dialog = "clearDate" }) { Text("Rimuovi data") }
        }
    } else {
        TextButton(onClick = { update(task.copy(date = today.toString())) }) { Text("Pianifica per oggi") }
    }

    EditorNumber(if (event) "Durata in minuti" else "Minuti previsti", task.duration) {
        update(task.copy(duration = it))
    }
    EditorChoice("Ripeti", task.repeat,
        Repeat.entries.filter { task.kind != Kind.HABIT || it != Repeat.NONE }, { it.label }
    ) { r ->
        if (task.repeat != r) update(task.copy(
            date = if (r != Repeat.NONE && date == null) today.toString() else task.date,
            repeat = r, interval = 1, weekdays = emptySet(),
            until = if (r == Repeat.NONE) null else task.until
        ))
    }
    if (repeating) {
        val unit = when (task.repeat) {
            Repeat.DAILY -> "giorni"
            Repeat.WEEKLY -> "settimane"
            else -> "mesi"
        }
        EditorNumber("Intervallo in $unit", task.interval) { update(task.copy(interval = it)) }
        if (task.repeat == Repeat.WEEKLY) {
            EditorHint("Giorni della settimana. Se non selezioni nulla vale il giorno della prima data.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.values().forEach { day ->
                    val n = day.value
                    val selected = n in task.weekdays
                    FilterChip(
                        shape = CutCornerShape(6.dp),
                        selected = selected,
                        onClick = {
                            update(task.copy(weekdays = if (selected) task.weekdays - n else task.weekdays + n))
                        },
                        modifier = Modifier.semantics {
                            contentDescription = day.getDisplayName(TextStyle.FULL, Locale.ITALIAN)
                        },
                        label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.ITALIAN)) }
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                EditorRow("Fino al giorno incluso",
                    task.until?.let { LocalDate.parse(it).format(editorDate) } ?: "Senza termine"
                ) { dialog = "until" }
            }
            if (task.until != null) {
                IconButton(onClick = { update(task.copy(until = null)) }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Rimuovi fine serie")
                }
            }
        }
    }
    when (dialog) {
        "date" -> PickDate(date ?: today, {
            update(task.copy(date = it.toString()))
            dialog = ""
        }, { dialog = "" })
        "until" -> PickDate(task.until?.let { LocalDate.parse(it) } ?: date ?: today, {
            update(task.copy(until = it.toString()))
            dialog = ""
        }, { dialog = "" })
        "time" -> EditorDeadlineTime(task.time, {
            update(task.copy(time = it))
            dialog = ""
        }, { dialog = "" })
        "zone" -> PickZone(task.zone, {
            update(task.copy(zone = it))
            dialog = ""
        }, { dialog = "" })
        "clearTime", "clearDate" -> {
            val removeDate = dialog == "clearDate"
            EditorConfirm(
                if (removeDate) "Rimuovere la data?" else "Rimuovere l’orario?",
                if (event) "L’appuntamento diventerà facoltativo e perderà i promemoria."
                else "L’attività diventerà facoltativa e perderà i promemoria." +
                    if (removeDate) " Rimuoverai anche eventuali ripetizioni." else "",
                "Rimuovi", { dialog = "" }
            ) {
                update(task.withoutTime(removeDate))
                dialog = ""
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorReminders(task: Task, notifications: Boolean, update: (Task) -> Unit) {
    EditorHeading("Promemoria")
    if (!notifications) EditorHint("Avvisi disattivati nelle impostazioni. Puoi comunque pianificarli.")
    var custom by rememberSaveable { mutableIntStateOf(0) }
    val selected = task.reminders
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (listOf(0, 15, 60, 1440) + selected).distinct().sorted().forEach { m ->
            FilterChip(
                shape = CutCornerShape(6.dp),
                selected = m in selected,
                onClick = { update(task.copy(reminders = if (m in selected) selected - m else selected + m)) },
                label = { Text(reminderLabel(m)) }
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditorNumber("Altri minuti prima", custom, Modifier.weight(1f)) { custom = it }
        TextButton(
            enabled = custom > 0 && custom !in selected,
            onClick = {
                update(task.copy(reminders = selected + custom))
                custom = 0
            }
        ) { Text("Aggiungi") }
    }
}
