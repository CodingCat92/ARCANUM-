package it.arcanum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.time.*
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

private enum class ViewMode(val label: String) {
    DAY("Giorno"), WEEK("Settimana"), MONTH("Mese"), LIST("Elenco")
}

@Composable
private fun CalendarTabs(mode: ViewMode, choose: (ViewMode) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth
        Row(
            Modifier.horizontalScroll(rememberScrollState()).selectableGroup().widthIn(min = width),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ViewMode.entries.forEach { option ->
                val selected = mode == option
                Column(
                    Modifier.width(IntrinsicSize.Max)
                        .selectable(selected, role = Role.Tab) { choose(option) }
                        .heightIn(min = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        option.label, Modifier.padding(horizontal = 8.dp, vertical = 13.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Parchment else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (selected) Box(Modifier.fillMaxWidth().height(2.dp).background(giltLine))
                }
            }
        }
    }
}

@Composable
private fun DateFolio(
    period: String, simple: Boolean, pick: () -> Unit, shift: (Long) -> Unit
) {
    val bevel = CutCornerShape(10.dp)
    Box(
        Modifier.fillMaxWidth().clip(bevel).background(Ink).border(.8.dp, giltLine, bevel),
        contentAlignment = Alignment.Center
    ) {
        if (!simple) {
            Painting(R.drawable.aetherion, Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                Ink.copy(alpha = .16f), Ink.copy(alpha = .75f), Ink.copy(alpha = .88f)
            ))))
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = if (simple) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { shift(-1) }) {
                Icon(Icons.Outlined.ChevronLeft, "Indietro", tint = Brass)
            }
            Column(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = "Scegli una data", onClick = pick),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (!simple) Relic(RelicKind.ORRERY, Modifier.size(40.dp))
                Text(period, fontFamily = Titles, color = Parchment, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, fontSize = 19.sp, lineHeight = 24.sp)
            }
            IconButton(onClick = { shift(1) }) {
                Icon(Icons.Outlined.ChevronRight, "Avanti", tint = Brass)
            }
        }
    }
}

@Composable
private fun AgendaAction(icon: RelicKind, label: String, simple: Boolean, action: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = action)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!simple) Relic(icon, Modifier.size(28.dp))
        Text(label, color = Brass, style = MaterialTheme.typography.labelLarge)
    }
}

private fun Task.firstKey(): Key {
    if (date.isBlank() || repeat == Repeat.NONE) return Key(id, date)
    val anchor = LocalDate.parse(date)
    val first = (0L..6L).map { anchor.plusDays(it) }.firstOrNull { Engine.occurs(this, it) }
        ?: if (weekdays.isNotEmpty() && repeat == Repeat.WEEKLY)
            anchor.minusDays(anchor.dayOfWeek.value - 1L).plusWeeks(interval.toLong()).plusDays(weekdays.min() - 1L)
        else anchor
    return Key(id, first.toString())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarPage(
    world: World, selected: LocalDate, change: (LocalDate) -> Unit, open: (Key) -> Unit,
    send: (Action) -> Unit, create: (Kind) -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(ViewMode.DAY) }
    var choose by rememberSaveable { mutableStateOf(false) }
    var archived by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<Kind?>(null) }
    var priority by rememberSaveable { mutableStateOf(false) }
    var bindingOnly by rememberSaveable { mutableStateOf(false) }
    val start = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val range = if (mode == ViewMode.WEEK) (0L..6L).map { start.plusDays(it) } else listOf(selected)
    val colors = MaterialTheme.colorScheme
    fun shift(n: Long) = change(when (mode) {
        ViewMode.DAY -> selected.plusDays(n)
        ViewMode.WEEK -> selected.plusWeeks(n)
        ViewMode.MONTH -> selected.plusMonths(n)
        ViewMode.LIST -> selected
    })
    if (choose) PickDate(selected, { change(it); choose = false }, { choose = false })
    LazyColumn(contentPadding = Spacing, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            CalendarTabs(mode) { mode = it }
        }
        if (mode == ViewMode.LIST) {
            item {
                EditorPane {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), placeholder = { Text("Titolo, progetto, nota o tag") },
                        shape = CutCornerShape(8.dp),
                        leadingIcon = {
                            if (world.settings.simple) Icon(Icons.Outlined.Search, "Cerca")
                            else Relic(RelicKind.BOOK, Modifier.size(32.dp), "Cerca")
                        },
                        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Clear, "Cancella ricerca")
                        } }
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(filter == null, { filter = null }, { Text("Tutto") })
                        Kind.entries.forEach { option ->
                            FilterChip(filter == option, { filter = option }, { Text(option.label) })
                        }
                    }
                    EditorToggle("Archiviate", archived) { archived = it }
                    EditorToggle("Solo vincolanti", bindingOnly) { bindingOnly = it }
                    EditorToggle("Ordina per priorità", priority) { priority = it }
                }
            }
            val candidates = world.tasks.filter { t ->
                t.archived == archived && (!bindingOnly || t.binding) && (filter == null || t.kind == filter) &&
                    listOf(t.title, t.notes, t.project, t.tags).any { it.contains(query.trim(), true) }
            }
            val results = candidates.sortedWith(compareBy<Task> { if (priority) -it.priority else 0 }
                .thenBy { it.date }.thenBy { it.time ?: 1440 })
            item { SectionTitle(if (archived) "Archivio" else "Tutte le voci", results.size.toString()) }
            items(results, key = { it.id }) { task ->
                val key = if (Engine.occurs(task, selected)) Key(task.id, selected.toString()) else task.firstKey()
                world.item(key)?.let { TaskLine(it, open, send, showDate = true) }
            }
            if (results.isEmpty()) item { EditorHint("Nessuna voce corrisponde ai filtri.") }
        } else {
            item {
                val period = when (mode) {
                    ViewMode.MONTH -> selected.dayText("MMMM yyyy")
                    ViewMode.WEEK -> start.dayText("d MMM") + " – " + start.plusDays(6).dayText("d MMM yyyy")
                    else -> selected.dayText("d MMMM yyyy")
                }
                DateFolio(period, world.settings.simple, { choose = true }, ::shift)
            }
            if (mode == ViewMode.MONTH) item { MonthGrid(world, selected, change) }
            item {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AgendaAction(RelicKind.SUN, "Oggi", world.settings.simple) { change(LocalDate.now()) }
                    AgendaAction(RelicKind.FEATHER, "+ Appuntamento", world.settings.simple) { create(Kind.EVENT) }
                }
            }
            range.forEach { date ->
                val scheduled = world.itemsOn(date)
                val workload = scheduled.filter { it.p.status == Status.OPEN && !it.paused }.sumOf { it.task.duration.toLong() }
                item {
                    Row(Modifier.fillMaxWidth().clip(Shape)
                        .background(if (date == selected && mode == ViewMode.WEEK) colors.surfaceVariant else Color.Transparent)
                        .clickable { change(date); mode = ViewMode.DAY }.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(date.dayText("EEEE d MMMM"), style = MaterialTheme.typography.titleMedium,
                            color = Parchment, fontFamily = Titles,
                            modifier = Modifier.weight(1f).semantics { heading() })
                        Text(if (workload > 0) "$workload min" else "${scheduled.size} voci",
                            style = MaterialTheme.typography.labelMedium, color = colors.secondary)
                    }
                }
                items(scheduled) { TaskLine(it, open, send) }
                if (scheduled.isEmpty() && mode != ViewMode.WEEK) item {
                    EmptyState(Icons.Outlined.EventAvailable, "Giornata libera",
                        "Scegli un orario per un appuntamento o aggiungi un’attività.", "Nuova attività") { create(Kind.TASK) }
                }
            }
            val undated = world.undated()
            if (undated.isNotEmpty()) {
                item { SectionTitle("Senza data") }
                items(undated) { TaskLine(it, open, send) }
            }
        }
    }
}

@Composable
private fun MonthGrid(world: World, selected: LocalDate, change: (LocalDate) -> Unit) {
    val first = selected.withDayOfMonth(1)
    val start = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val colors = MaterialTheme.colorScheme
    val days = (first.dayOfWeek.value - 1 + first.lengthOfMonth() + 6) / 7 * 7
    val counts = remember(world, start) { (0 until days).map { Engine.onDate(world, start.plusDays(it.toLong())).size } }
    val monthShape = CutCornerShape(10.dp)
    Column(Modifier.fillMaxWidth().clip(monthShape)
        .background(Brush.verticalGradient(listOf(colors.surface, Ink)))
        .border(.75.dp, Brass.copy(alpha = .4f), monthShape)
        .padding(vertical = 10.dp)) {
        Row {
            DayOfWeek.entries.forEach { day ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(day.getDisplayName(TextStyle.NARROW, Italian), color = Brass, fontFamily = Titles)
                }
            }
        }
        Ornament(Modifier.padding(vertical = 4.dp, horizontal = 14.dp))
        repeat(days / 7) { week ->
            Row {
                repeat(7) { slot ->
                    val index = week * 7 + slot
                    val date = start.plusDays(index.toLong())
                    val active = date == selected
                    val count = counts[index]
                    Box(Modifier.weight(1f).heightIn(min = 49.dp).clickable { change(date) }
                        .semantics {
                            contentDescription = date.dayText("EEEE d MMMM") + ", $count impegni"
                            this.selected = active
                        }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.sizeIn(minWidth = 32.dp, minHeight = 32.dp)
                                .background(if (active) colors.primary else Color.Transparent, CircleShape)
                                .then(if (date == LocalDate.now()) Modifier.border(1.dp, Sea, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center) {
                                Text(date.dayOfMonth.toString(), color = when {
                                    active -> colors.onPrimary
                                    date.month != first.month -> colors.outline
                                    date == LocalDate.now() -> colors.secondary
                                    else -> colors.onSurface
                                })
                            }
                            Box(Modifier.size(5.dp).background(if (count > 0) colors.secondary else Color.Transparent, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Habits(world: World, today: LocalDate, open: (Key) -> Unit, send: (Action) -> Unit, create: (Kind) -> Unit) {
    val active = world.tasks.filter { it.kind == Kind.HABIT && !it.archived }
    val due = world.itemsOn(today).filter { it.task.kind == Kind.HABIT }
    LazyColumn(contentPadding = Spacing, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionTitle("Abitudini di oggi", "${due.count { it.p.status == Status.DONE }} su ${due.size}") }
        items(due) { TaskLine(it, open, send) }
        if (due.isEmpty()) item {
            EmptyState(Icons.Outlined.Autorenew, if (active.isEmpty()) "Il tuo primo rituale" else "Nessun rituale per oggi",
                "Scegli la frequenza e un obiettivo, per esempio 20 pagine al giorno. Puoi registrarle in più momenti.",
                "Nuova abitudine") { create(Kind.HABIT) }
        }
        if (active.isNotEmpty()) item { SectionTitle("Ultimi sette giorni") }
        items(active, key = { it.id }) { task ->
            val days = (6L downTo 0L).map { today.minusDays(it) }
            val occurrences = days.map { date -> world.itemsOn(date).firstOrNull { it.task.id == task.id } }
            val last = occurrences.lastOrNull { it != null }?.key ?: task.firstKey()
            val count = world.progress.count { it.key.taskId == task.id && it.status == Status.DONE }
            Frame(Modifier.clickable(role = Role.Button) { open(last) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!world.settings.simple) Relic(task.stat.art, Modifier.size(48.dp), task.stat.label)
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium, color = Parchment)
                        EditorHint("Serie di ${Engine.streak(world, last)} · $count completamenti totali")
                    }
                }
                Ornament()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    days.forEachIndexed { index, date ->
                        val occurrence = occurrences[index]
                        val state = when {
                            occurrence == null -> "–"
                            occurrence.p.status == Status.DONE -> "✓"
                            occurrence.paused -> "Ⅱ"
                            occurrence.p.status == Status.FAILED -> "×"
                            else -> "○"
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics {
                            contentDescription = date.dayText() + ", " + when (state) {
                                "–" -> "non prevista"
                                "✓" -> "completata"
                                "Ⅱ" -> "in pausa"
                                "×" -> "fallita"
                                else -> "da completare"
                            }
                        }) {
                            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium)
                            Text(state, color = if (state == "✓") MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
