package it.arcanum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.arcanum.domain.*
import java.time.*
import java.time.format.DateTimeFormatter

internal fun Int.signed() = if (this > 0) "+$this" else toString()

@Composable
internal fun Character(world: World, open: (Key) -> Unit, settings: () -> Unit) {
    val p = world.profile
    val entries = world.entries
    val stats = Stat.entries.associateWith { Engine.stat(p.growth[it] ?: 0) }
    val maxMana = 50 + 3 * stats.getValue(Stat.WISDOM) + 2 * stats.getValue(Stat.FOCUS)
    val today = LocalDate.now()
    val history = remember(entries) { entries.asReversed() }
    LazyColumn(contentPadding = Spacing, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Identity(p, profile = true) }
        item {
            EditorPane {
                EditorRow("Difficoltà · ${p.difficulty.title()}", "Modifica nome e preferenze", onClick = settings)
                HorizontalDivider()
                EditorHint("Livello massimo raggiunto ${p.bestLevel}  ·  ${p.xp} XP totali")
                EditorHint("Mana ${p.mana} / $maxMana  ·  ${world.progress.count { it.status == Status.DONE }} completamenti")
            }
        }
        item { SectionTitle("Statistiche") }
        item {
            EditorPane {
                Stat.entries.forEach { stat ->
                    val level = stats.getValue(stat)
                    val progress = (p.growth[stat] ?: 0).toLong() - (level.toLong() * (level - 1) - 90)
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stat.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("$level", color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { progress.toFloat() / (2 * level) },
                        modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondary
                    )
                    EditorHint("$progress / ${2 * level} punti crescita")
                }
            }
        }
        item { SectionTitle("Registro", "${history.size} movimenti") }
        if (entries.isEmpty()) item {
            EmptyState(Icons.Outlined.History, "Nessun movimento", "Quando completi un impegno, qui trovi il dettaglio delle risorse ottenute.")
        }
        val names = world.tasks.associateBy { it.id }
        items(history, key = { it.id }) { entry ->
            val t = names[entry.key.taskId]
            val local = Instant.ofEpochMilli(entry.at).atZone(ZoneId.systemDefault())
            val label = if (local.toLocalDate() == today) "'Oggi' HH:mm" else "d MMM yyyy · HH:mm"
            val date = local.format(DateTimeFormatter.ofPattern(label, Italian))
            val title = t?.title ?: "Voce eliminata"
            val message = buildList {
                add("${entry.xp.signed()} XP")
                add("${entry.gold.signed()} oro")
                if (entry.essence != 0) add("${entry.essence.signed()} essenza")
                if (entry.mana != 0) add("${entry.mana.signed()} mana")
                if (entry.growth != 0) add("${entry.growth.signed()} PC ${entry.stat.label}")
                if (entry.corruption != 0.0) add("${entry.corruption.display()}% corruzione")
            }.joinToString("  ·  ")
            Column(Modifier.fillMaxWidth().clip(Shape).background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = t != null) { open(entry.key) }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                EditorHint(date + " · " + entry.reason)
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(message, color = if (entry.type == EntryType.PENALTY) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
