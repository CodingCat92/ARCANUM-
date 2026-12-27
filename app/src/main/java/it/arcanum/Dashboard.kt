package it.arcanum

import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.*

internal val Italian = Locale.ITALY
internal fun LocalDate.dayText(pattern: String = "d MMMM"): String =
    format(DateTimeFormatter.ofPattern(pattern, Italian)).replaceFirstChar { it.titlecase(Italian) }
internal fun Int.asTime() = "%02d:%02d".format(Italian, this / 60, this % 60)
internal fun Double.display() = "%,.2f".format(Italian, this).trimEnd('0').trimEnd(',')
internal fun Difficulty.title() = when (this) {
    Difficulty.ADEPT -> "Adepto"
    Difficulty.MAGISTER -> "Magister"
    Difficulty.ARCHMAGE -> "Arcimago"
    Difficulty.HARDCORE -> "Hardcore"
}
internal val Spacing = PaddingValues(start = 18.dp, end = 18.dp, bottom = 102.dp)
internal val Shape = RoundedCornerShape(18.dp)

@Composable
internal fun PageHeader(title: String, settings: () -> Unit, calendar: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("ARCANUM", color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.SemiBold)
            Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        }
        if (calendar != null) IconButton(onClick = calendar) {
            Icon(Icons.Outlined.Today, "Apri la data di oggi in Agenda")
        }
        IconButton(onClick = settings) { Icon(Icons.Outlined.Settings, "Impostazioni") }
    }
}

@Composable
internal fun SectionTitle(label: String, detail: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (detail != null) Text(detail, color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun Painting(id: Int, modifier: Modifier) {
    val resources = LocalResources.current
    val image by produceState<ImageBitmap?>(null, id, resources) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = if (id == R.drawable.nox) 4 else 2 })
                ?.asImageBitmap()
        }
    }
    Box(modifier) {
        image?.let {
            Image(it, if (id == R.drawable.nox) "Ritratto di Elia e Nox" else null,
                Modifier.matchParentSize().testTag("painting-$id"), contentScale = ContentScale.Crop,
                alignment = if (id == R.drawable.nox) BiasAlignment(0f, -.45f) else Alignment.CenterEnd)
        }
    }
}

@Composable
internal fun Identity(p: Profile, profile: Boolean = false, onTap: (() -> Unit)? = null) {
    val level = Engine.level(p.xp)
    val earned = p.xp - Engine.threshold(level)
    val needed = Engine.threshold(level + 1) - Engine.threshold(level)
    val gold = MaterialTheme.colorScheme.primary
    val slate = Color(0xFF131F33)
    Box(Modifier.fillMaxWidth().clip(Shape).background(slate)
        .border(1.dp, gold.copy(alpha = .35f), Shape)
        .then(if (onTap == null) Modifier else Modifier.clickable(onClickLabel = "Apri il profilo", onClick = onTap))) {
        Painting(R.drawable.aetherion, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            listOf(slate.copy(alpha = .96f), slate.copy(alpha = .74f), slate.copy(alpha = .05f)))))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(Color.Transparent, slate.copy(alpha = .4f), slate))))
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Painting(R.drawable.nox, Modifier.size(if (profile) 72.dp else 56.dp).clip(CircleShape).border(1.dp, gold, CircleShape))
                Column(Modifier.weight(1f)) {
                    Text("LIVELLO  $level", color = gold, letterSpacing = 1.9.sp,
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(p.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
                if (!profile) Icon(Icons.Outlined.ChevronRight, null, tint = Color.White)
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("$earned / $needed XP", color = Color.White, style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(
                    progress = { earned.toFloat() / needed.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = gold, trackColor = Color(0xFF475364)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniStat("Oro", p.gold.toString(), gold)
                MiniStat("Mana", p.mana.toString(), Color(0xFF96D8FF))
                MiniStat("Essenza", p.essence.toString(), Color(0xFFD4B6FB))
                MiniStat("Corruzione", p.corruption.display() + "%", Color(0xFFF3B5A7))
            }
        }
    }
}

@Composable
private fun RowScope.MiniStat(label: String, value: String, tint: Color) {
    Column(Modifier.weight(if (label == "Corruzione") 1.4f else 1f).semantics(mergeDescendants = true) {}) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = tint)
    }
}

@Composable
internal fun EmptyState(icon: ImageVector, title: String, text: String, action: String? = null, onClick: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().clip(Shape).background(MaterialTheme.colorScheme.surface).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
        EditorHint(text)
        if (action != null) FilledTonalButton(onClick = onClick) { Text(action) }
    }
}

internal data class Item(val task: Task, val key: Key, val p: Progress, val paused: Boolean, val future: Boolean) {
    val date get() = p.movedTo ?: key.date
}
internal fun World.item(key: Key): Item? {
    val task = tasks.firstOrNull { it.id == key.taskId } ?: return null
    return Item(task, key, progressOf(key), Engine.isPaused(this, key),
        Engine.isFuturePeriod(this, key, System.currentTimeMillis()))
}
internal fun World.itemsOn(date: LocalDate): List<Item> =
    Engine.onDate(this, date).mapNotNull { item(it) }
        .sortedWith(compareBy<Item> { it.task.time ?: 1440 }.thenByDescending { it.task.priority })

internal fun World.undated() = tasks.filter { !it.archived && it.date.isBlank() }.mapNotNull { item(Key(it.id, "")) }

@Composable
internal fun TaskLine(row: Item, open: (Key) -> Unit, send: (Action) -> Unit, showDate: Boolean = false) {
    val (task, key, p, paused, future) = row
    val done = p.status == Status.DONE
    val colors = MaterialTheme.colorScheme
    val event = task.kind == Kind.EVENT
    val habit = task.kind == Kind.HABIT
    val detail = buildList {
        if (showDate && row.date.isNotEmpty()) add(LocalDate.parse(row.date).dayText("d MMM"))
        task.time?.let {
            val end = if (event && task.duration > 0) "–" + ((it + task.duration) % 1440).asTime() else ""
            add(it.asTime() + end)
        }
        if (habit) add("${p.count}/${task.goal} ${task.unit}")
        if (task.project.isNotBlank()) add(task.project)
        if (task.checklist.isNotEmpty()) add("${p.checked.size}/${task.checklist.size} passaggi")
        if (task.priority > 0) add(listOf("", "Normale", "Alta", "Critica")[task.priority])
        when {
            task.archived -> add("Archiviata")
            done -> add("Completata")
            paused -> add("Sospesa")
            p.status == Status.FAILED -> add("Scaduta")
            task.binding -> add("Vincolante")
            !event && !habit && task.project.isBlank() -> add("Grado ${task.grade}")
        }
    }.joinToString("  ·  ")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface)
            .clickable(onClickLabel = "Apri dettagli") { open(key) }
            .padding(start = 4.dp, end = 11.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            task.archived || paused || p.status == Status.FAILED ->
                Icon(if (paused) Icons.Outlined.PauseCircle else Icons.Outlined.Info,
                    null, Modifier.padding(12.dp), tint = colors.onSurfaceVariant)
            event -> Icon(Icons.Outlined.Event, null, Modifier.padding(12.dp), tint = colors.secondary)
            future && !done -> Icon(Icons.Outlined.Schedule, "Periodo futuro", Modifier.padding(12.dp),
                tint = colors.onSurfaceVariant)
            habit && !done -> IconButton(onClick = { send(Action.Count(key, 1)) }) {
                Icon(Icons.Outlined.AddCircleOutline, "Aggiungi uno a ${task.title}", tint = colors.secondary)
            }
            else -> Checkbox(checked = done, enabled = !future,
                onCheckedChange = { send(if (it) Action.Complete(key) else Action.Undo(key)) },
                modifier = Modifier.semantics { contentDescription = if (done) "Riapri ${task.title}" else "Completa ${task.title}" })
        }
        Column(Modifier.weight(1f).padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(task.title, style = MaterialTheme.typography.titleMedium,
                color = if (done) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else null)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall,
                color = if (p.status == Status.FAILED) colors.error else colors.onSurfaceVariant)
            if (habit) LinearProgressIndicator(progress = { (p.count.toFloat() / task.goal).coerceIn(0f, 1f) },
                color = colors.secondary, modifier = Modifier.fillMaxWidth())
        }
        if (task.reminders.isNotEmpty() && !done) Icon(Icons.Outlined.NotificationsNone, "Promemoria",
            Modifier.size(18.dp), tint = colors.primary)
        Icon(Icons.Outlined.ChevronRight, null, tint = colors.onSurfaceVariant)
    }
}

@Composable
internal fun Today(
    world: World, today: LocalDate, plain: Boolean, tick: Long, open: (Key) -> Unit,
    send: (Action) -> Unit, create: (Kind) -> Unit, profile: () -> Unit, calendar: () -> Unit
) {
    val day = remember(world, today, tick) { world.itemsOn(today) }
    val tasks = day.filter { it.task.kind != Kind.EVENT } + world.undated()
    val done = tasks.count { it.p.status == Status.DONE }
    val events = day.filter { it.task.kind == Kind.EVENT }
    val overdue = remember(world, today) {
        world.tasks.filter { !it.archived && it.kind == Kind.TASK && it.repeat == Repeat.NONE && it.date.isNotEmpty() }
            .mapNotNull { world.item(Key(it.id, it.date)) }
            .filter { it.date < today.toString() && it.p.status == Status.OPEN && !it.paused }
            .sortedBy { it.date }
    }
    LazyColumn(contentPadding = Spacing, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth().clickable { calendar() }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(today.dayText("EEEE d MMMM"), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (!plain) item { Identity(world.profile, onTap = profile) }
        val activePause = world.pauses.lastOrNull { it.taskId == null && today.toString() in it.start..it.end }
        if (activePause != null) item { EditorHint("Sospensione fino al " + LocalDate.parse(activePause.end).dayText()) }
        if (events.isNotEmpty()) {
            item { SectionTitle("Appuntamenti") }
            items(events) { TaskLine(it, open, send) }
        }
        item { SectionTitle("Attività", if (tasks.isNotEmpty()) "$done su ${tasks.size}" else null) }
        if (tasks.isEmpty()) item {
            EmptyState(Icons.Outlined.AutoStories, "Cosa vuoi fare oggi?",
                if (plain) "Aggiungi un impegno o un’abitudine." else
                    "Aggiungi un impegno reale. Quando lo completi, guadagni esperienza per il tuo personaggio.",
                "Crea attività") { create(Kind.TASK) }
        }
        items(tasks.sortedBy { it.p.status == Status.DONE }) { TaskLine(it, open, send) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { create(Kind.EVENT) }) { Text("+ Appuntamento") }
                TextButton(onClick = { create(Kind.HABIT) }) { Text("+ Abitudine") }
            }
        }
        if (overdue.isNotEmpty()) {
            item { SectionTitle("Da recuperare", overdue.size.toString()) }
            items(overdue) { TaskLine(it, open, send, showDate = true) }
        }
        val failed = day.filter { it.p.status == Status.FAILED }
        if (failed.isNotEmpty()) item {
            TextButton(onClick = profile) { Text("Vedi le conseguenze nel registro") }
        }
    }
}
