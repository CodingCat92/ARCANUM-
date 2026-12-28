package it.arcanum

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.arcanum.domain.*

internal fun World.recipeIssue(potion: Potion): String? {
    if (adventure.battle != null) return "Termina lo scontro per usare il calderone."
    val missing = buildList {
        if (adventure.dew == 0) add("rugiada")
        if (potion == Potion.HEALING && adventure.sage == 0) add("salvia stellata")
        if (potion == Potion.MANA && adventure.flower == 0) add("vetroluna")
        if (profile.gold < potion.gold) add("${potion.gold - profile.gold} oro")
    }
    return if (missing.isEmpty()) null else "Ti serve ancora · " + missing.joinToString(", ")
}

@Composable
internal fun Alchemy(world: World, potion: Potion, choose: (Potion) -> Unit, send: (Action) -> Unit) {
    val a = world.adventure
    val p = world.profile
    val healing = potion == Potion.HEALING
    val reduced = world.settings.simplifyEffects
    val available = if (healing) a.healingPotions else a.manaPotions
    val reason = world.recipeIssue(potion)
    val hue = if (healing) MagicRose else MagicIce
    // Repeated taps against the same stock share the transaction ID until the next receipt.
    val brew = remember(potion, a.dew, available) { Action.Brew(potion) }
    val drink = remember(potion, available) { Action.UsePotion(potion) }
    val give = remember(available) { Action.UsePotion(Potion.HEALING, forNox = true) }
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LabChoice(healing, "Cura", RelicKind.HEALING, MagicRose,
                "In scorta · ${a.healingPotions}", reduced) { choose(Potion.HEALING) }
            LabChoice(!healing, "Mana", RelicKind.MANA, MagicIce,
                "In scorta · ${a.manaPotions}", reduced) { choose(Potion.MANA) }
        }
        LabHeading(potion.label)
        LabHint(if (healing) "Recupera fino a ${potion.restore} punti salute per te o il gufo."
            else "Recupera fino a ${potion.restore} punti mana.", hue)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Ingredient(RelicKind.DEW, "Rugiada", a.dew, 1)
            Text("+", color = MagicGold)
            if (healing) Ingredient(RelicKind.SAGE, "Salvia stellata", a.sage, 1)
            else Ingredient(RelicKind.FLOWER, "Vetroluna", a.flower, 1)
            Text("+", color = MagicGold)
            Ingredient(RelicKind.GOLD, "Oro", p.gold, potion.gold)
        }
        if (reason != null) {
            LabHint(reason, MagicRose)
        } else {
            LabHint("Dopo la preparazione · ${p.gold - potion.gold} oro e ${available + 1} in scorta", MagicGold)
        }
        EnchantedButton("Prepara pozione", { send(brew) }, Modifier.fillMaxWidth(), reason == null)
        LabHint("Il primo impegno premiato del giorno fornisce due gocce di rugiada, una foglia e un fiore.")
        RunicRule()
        LabHeading("Usa una pozione")
        if (a.battle != null) {
            LabHint("Durante lo scontro usa il Grimorio tattico.")
        } else {
            val current = if (healing) a.hp else p.mana
            val max = if (healing) p.maxHp else p.maxMana
            Dose(
                if (healing) "Salute" else "Mana", current.toDouble(), max,
                potion.restore, available, "Bevi", hue
            ) { send(drink) }
            if (healing) {
                if (a.noxHp > 0) {
                    Dose(a.noxName, a.noxHp, a.noxMaxHp, potion.restore, available, "Cura il gufo", MagicTeal) {
                        send(give)
                    }
                } else LabHint("La pozione non può riportare in vita ${a.noxName}.")
            }
            if (available == 0) LabHint("Nessuna ampolla disponibile.")
        }
    }
}

@Composable
private fun RowScope.Ingredient(kind: RelicKind, label: String, stock: Int, need: Int) {
    Column(
        Modifier.weight(1f).semantics(mergeDescendants = true) {
            stateDescription = "Disponibili $stock, richiesti $need"
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Relic(kind, Modifier.size(56.dp))
        Text(label, color = MagicAsh, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Text("$stock / $need", color = if (stock < need) MagicRose else MagicTeal)
    }
}

@Composable
private fun Dose(
    label: String, current: Double, maximum: Int, amount: Int,
    available: Int, button: String, hue: Color, use: () -> Unit
) {
    val after = minOf(current + amount, maximum.toDouble())
    val canUse = current < maximum && available > 0
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = hue)
            val change = if (canUse) " → ${after.display()}" else ""
            Text("${current.display()}$change / $maximum", color = MagicAsh)
        }
        if (canUse) {
            LabLink(button, use, Modifier.weight(.75f))
        } else if (current >= maximum) {
            Text("Al massimo", color = MagicAsh, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
