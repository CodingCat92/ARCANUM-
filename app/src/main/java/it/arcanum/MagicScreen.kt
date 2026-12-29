package it.arcanum

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.arcanum.domain.*
import it.arcanum.domain.Element
import kotlinx.coroutines.delay

private enum class Bench(val title: String) {
    FORGE("Forgia"), ALCHEMY("Alchimia"), BOOK("Grimorio")
}

internal fun formula(element: Element, form: Form, rune: Rune): Spell {
    val strong = rune == Rune.POWER
    val title = when (element) {
        Element.FIRE -> when (form) {
            Form.DART -> if (strong) "Filo di brace" else "Scintilla errante"
            Form.SPHERE -> if (strong) "Cuore di fornace" else "Sole di rame"
        }
        Element.ICE -> when (form) {
            Form.DART -> if (strong) "Spina di brina" else "Ago di neve"
            Form.SPHERE -> if (strong) "Luna di vetro" else "Sfera d’inverno"
        }
    }
    return Spell(title, element, form, rune)
}

private val Element.illustration: RelicKind
    get() = if (this == Element.FIRE) RelicKind.FIRE else RelicKind.ICE
private val Element.tint: Color
    get() = if (this == Element.FIRE) MagicFlame else MagicIce

private fun Spell.inscription() = "${element.label} · ${form.label} · ${rune.label}"
private fun Spell.costToCast() = "$mana mana  ·  $resonance Risonanza"

internal fun World.forgeRestriction(spell: Spell): String? {
    if (adventure.battle != null) return "Termina lo scontro per usare la Forgia."
    if (spell.q > profile.budget) return "Aumenta Creatività per sostenere questa formula."
    val missing = buildList {
        if (profile.gold < spell.gold) add("${spell.gold - profile.gold} oro")
        if (profile.essence < spell.essence) add("${spell.essence - profile.essence} essenza")
    }
    return if (missing.isEmpty()) null else "Da raccogliere con le attività · " + missing.joinToString(" e ")
}

@Composable
internal fun MagicScreen(world: World, send: (Action) -> Unit, kingdom: () -> Unit) {
    val a = world.adventure
    val reduced = world.settings.simplifyEffects
    var bench by rememberSaveable { mutableStateOf(Bench.FORGE) }
    var element by rememberSaveable { mutableStateOf(a.equipped?.element ?: Element.FIRE) }
    var form by rememberSaveable { mutableStateOf(a.equipped?.form ?: Form.DART) }
    var rune by rememberSaveable { mutableStateOf(a.equipped?.rune ?: Rune.POWER) }
    var potion by rememberSaveable { mutableStateOf(Potion.HEALING) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    val proposal = formula(element, form, rune)
    val existing = a.spells.firstOrNull(proposal::sameFormula)
    val spell = existing ?: proposal
    val alchemy = bench == Bench.ALCHEMY
    val image = when (bench) {
        Bench.ALCHEMY -> if (potion == Potion.HEALING) RelicKind.HEALING else RelicKind.MANA
        Bench.BOOK -> RelicKind.BOOK
        Bench.FORGE -> element.illustration
    }
    val aura = when (bench) {
        Bench.ALCHEMY -> if (potion == Potion.HEALING) MagicRose else MagicIce
        Bench.BOOK -> MagicGold
        Bench.FORGE -> element.tint
    }
    // A successful animation and receipt follow the committed world, never a button press.
    val audio = rememberAudio()
    var previous by remember { mutableStateOf(a) }
    var receipt by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(a) {
        val old = previous
        previous = a
        receipt = when {
            a.spells.size > old.spells.size -> "Incantesimo creato e preparato · ${a.equippedName.orEmpty()}"
            a.spells != old.spells -> "Nome aggiornato nel Grimorio"
            a.equippedName != old.equippedName -> "Incantesimo preparato · ${a.equippedName.orEmpty()}"
            a.healingPotions > old.healingPotions -> "Pozione curativa aggiunta alla scorta"
            a.manaPotions > old.manaPotions -> "Pozione di mana aggiunta alla scorta"
            a.noxHp > old.noxHp && a.healingPotions < old.healingPotions -> "Salute di ${a.noxName} recuperata"
            a.healingPotions < old.healingPotions -> "Salute recuperata"
            a.manaPotions < old.manaPotions -> "Mana recuperato"
            else -> null
        }
        if (receipt != null) {
            audio.play(when {
                a.healingPotions < old.healingPotions || a.manaPotions < old.manaPotions -> AudioCue.HEAL
                a.spells.size > old.spells.size || a.healingPotions > old.healingPotions ||
                    a.manaPotions > old.manaPotions -> AudioCue.CRAFT
                else -> AudioCue.CONFIRM
            })
            delay(2600)
            receipt = null
        }
    }

    val scroll = rememberScrollState()
    val original = a.spells.firstOrNull { it.name == renaming }
    if ((naming && existing == null || original != null) && a.battle == null) {
        NameSpell(world, original ?: spell, original != null, {
            naming = false
            renaming = null
        }) { value ->
            naming = false
            renaming = null
            send(if (original == null) Action.Craft(spell.copy(name = value))
                 else Action.RenameSpell(original.name, value))
        }
        return
    }
    Box(Modifier.fillMaxSize().background(MagicInk), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxSize().verticalScroll(scroll).padding(bottom = 26.dp)
        ) {
            LabHero(world.profile, image, aura, listOf(bench, spell, potion, a.spells.size,
                a.healingPotions, a.manaPotions), reduced)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Bench.entries.forEach { choice ->
                    val active = choice == bench
                    val tint = if (active) MagicGold else MagicAsh
                    Column(
                        Modifier.weight(1f)
                            .selectable(active, role = Role.Tab) { bench = choice }
                            .heightIn(min = 50.dp).padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            choice.title, Modifier.padding(vertical = 13.dp), color = tint,
                            textAlign = TextAlign.Center,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                        Box(Modifier.fillMaxWidth().height(2.dp).background(Brush.horizontalGradient(
                            listOf(Color.Transparent, tint.copy(if (active) 1f else .15f), Color.Transparent)
                        )))
                    }
                }
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                if (a.battle != null) {
                    LabLink("Scontro in pausa · Torna al Regno", kingdom)
                }
                Crossfade(bench, animationSpec = tween(if (reduced) 0 else 210), label = "Banchi del laboratorio") { page ->
                    when (page) {
                        Bench.FORGE -> Forge(world, spell, existing != null,
                            { element = it }, { form = it }, { rune = it },
                            name = { naming = true }, openBook = { bench = Bench.BOOK },
                            equip = { send(Action.Equip(spell.name)) }
                        )
                        Bench.ALCHEMY -> Alchemy(world, potion, { potion = it }, send)
                        Bench.BOOK -> Grimoire(
                            world, send, kingdom, rename = { renaming = it },
                            select = { stored ->
                                if (stored != null) {
                                    element = stored.element
                                    form = stored.form
                                    rune = stored.rune
                                }
                                bench = Bench.FORGE
                            }
                        )
                    }
                }
            }
        }
        receipt?.let {
            Text(
                it, modifier = Modifier.fillMaxWidth().background(MagicInk.copy(.96f))
                    .padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                textAlign = TextAlign.Center, color = if (alchemy) MagicTeal else MagicGold
            )
        }
    }
}

@Composable
internal fun LabLink(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp), contentAlignment = Alignment.Center
    ) {
        Text(label, color = MagicTeal, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Forge(
    world: World, spell: Spell, known: Boolean,
    chooseElement: (Element) -> Unit, chooseForm: (Form) -> Unit, chooseRune: (Rune) -> Unit,
    name: () -> Unit, openBook: () -> Unit, equip: () -> Unit
) {
    val p = world.profile
    val a = world.adventure
    val reduced = world.settings.simplifyEffects
    val tint = spell.element.tint
    val equipped = a.equipped == spell
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        LabHeading(spell.name)
        LabHint(if (spell.form == Form.DART) "Dardo rapido · ${spell.damage} danni base"
            else "Sfera ampia e lenta · ${spell.damage} danni base", tint)
        RunicChoices("Elemento") {
            Element.entries.forEach { e ->
                LabChoice(spell.element == e, e.label, e.illustration, e.tint, "${e.cost} punti", reduced) {
                    chooseElement(e)
                }
            }
        }
        RunicChoices("Forma") {
            Form.entries.forEach { f ->
                val relic = if (f == Form.DART) RelicKind.WAND else RelicKind.ESSENCE
                LabChoice(spell.form == f, f.label, relic, MagicGold, "${f.cost} punti", reduced) { chooseForm(f) }
            }
        }
        RunicChoices("Runa") {
            Rune.entries.forEach { r ->
                val relic = if (r == Rune.POWER) RelicKind.SHIELD else RelicKind.FEATHER
                LabChoice(spell.rune == r, r.label, relic, MagicTeal, "${r.cost} punti", reduced) { chooseRune(r) }
            }
        }

        val over = spell.q > p.budget
        val power = if (over) MagicRose else MagicTeal
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Potenza runica", color = MagicAsh, modifier = Modifier.weight(1f))
            Text("${spell.q} / ${p.budget}", color = power, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth().height(4.dp).background(Color.White.copy(.12f))) {
            Box(Modifier.fillMaxWidth((spell.q.toFloat() / p.budget).coerceIn(0f, 1f))
                .fillMaxHeight().background(Brush.horizontalGradient(listOf(power.copy(.5f), power))))
        }
        LabHint("Lancio · " + spell.costToCast())
        if (!known) {
            val issue = world.forgeRestriction(spell)
            LabHint("Creazione · ${spell.gold} oro e ${spell.essence} essenza", MagicGold)
            if (issue != null) LabHint(issue, MagicRose)
            EnchantedButton("Forgia incantesimo", name, Modifier.fillMaxWidth(), issue == null)
        } else {
            if (over) LabHint("Aumenta Creatività per preparare questa magia.", MagicRose)
            if (!equipped) {
                EnchantedButton("Equipaggia", equip, Modifier.fillMaxWidth(), !over && a.battle == null)
            } else LabHint("Incantesimo equipaggiato", MagicTeal)
            LabLink("Apri il Grimorio", openBook)
        }
    }
}

@Composable
private fun RunicChoices(label: String, content: @Composable RowScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stack = maxWidth < 335.dp * LocalDensity.current.fontScale
        Column {
            if (stack) Text(
                label, color = MagicAsh, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.semantics { heading() }
            )
            Row(
                Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (!stack) Text(
                    label, color = MagicAsh, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(63.dp * LocalDensity.current.fontScale).semantics { heading() }
                )
                content()
            }
        }
    }
}

@Composable
private fun Grimoire(
    world: World, send: (Action) -> Unit, kingdom: () -> Unit,
    rename: (String) -> Unit, select: (Spell?) -> Unit
) {
    val a = world.adventure
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabHeading("Incantesimi · ${a.spells.size} / 8")
        if (a.spells.isEmpty()) {
            LabHint("Combina un elemento, una forma e una runa. La prima magia sarà pronta per il Cortile.")
            EnchantedButton("Componi un incantesimo", { select(null) }, Modifier.fillMaxWidth())
        }
        a.spells.sortedByDescending { it == a.equipped }.forEach { s ->
            val equipped = s == a.equipped
            val over = world.profile.budget < s.q
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Apri nella Forgia") {
                    select(s)
                }.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Relic(s.element.illustration, Modifier.size(66.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (equipped) Text("EQUIPAGGIATO", color = MagicTeal, letterSpacing = 2.sp,
                        style = MaterialTheme.typography.labelMedium)
                    Text(s.name, color = MagicGold, style = MaterialTheme.typography.titleLarge)
                    Text(s.inscription(), color = MagicAsh, style = MaterialTheme.typography.bodyMedium)
                    Text(s.costToCast(), color = s.element.tint, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (over) LabHint("Potenza richiesta ${s.q} · Budget attuale ${world.profile.budget}", MagicRose)
            if (a.battle == null) {
                Row(Modifier.fillMaxWidth()) {
                    LabLink("Rinomina", { rename(s.name) }, Modifier.weight(1f))
                    if (!equipped && !over) {
                        LabLink("Equipaggia", { send(Action.Equip(s.name)) }, Modifier.weight(1f))
                    }
                }
            }
            RunicRule()
        }
        LabLink("Vai al Regno", kingdom)
    }
}

@Composable
private fun NameSpell(
    world: World, spell: Spell, rename: Boolean, cancel: () -> Unit, confirm: (String) -> Unit
) {
    var name by rememberSaveable(spell) { mutableStateOf(spell.name) }
    val value = name.trim()
    val taken = world.adventure.spells.any { it != spell && it.name.equals(value, ignoreCase = true) }
    val canSave = value.isNotBlank() && !taken && if (rename) value != spell.name
        else world.forgeRestriction(spell) == null
    BackHandler(onBack = cancel)
    Box(Modifier.fillMaxSize().background(MagicInk), contentAlignment = Alignment.Center) {
        Painting(R.drawable.laboratorio, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to MagicInk.copy(.35f), .26f to MagicInk.copy(.81f),
            .61f to MagicInk.copy(.94f), 1f to MagicInk.copy(.98f)
        )))
        Atmosphere(Modifier.matchParentSize(), world.settings.simplifyEffects)
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Relic(spell.element.illustration, Modifier.size(88.dp))
            Ornament()
            LabHeading(if (rename) "Rinomina la magia" else "Dai un nome alla magia")
            LabHint(spell.inscription())
            BasicTextField(
                name, { name = it.take(40) }, singleLine = true,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    .background(MagicInk.copy(.82f)).border(.8.dp, giltLine, androidx.compose.ui.graphics.RectangleShape).padding(14.dp)
                    .semantics { contentDescription = "Nome dell’incantesimo" },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(MagicGold)
            )
            if (taken) LabHint("Scegli un nome diverso da quelli nel Grimorio.", MagicRose)
            if (!rename) {
                val p = world.profile
                LabHint("Oro    ${p.gold} → ${p.gold - spell.gold}\nEssenza    ${p.essence} → ${p.essence - spell.essence}", MagicGold)
                LabHint("La magia sarà equipaggiata subito.")
            } else LabHint("Rinominare non consuma risorse.")
            EnchantedButton(if (rename) "Salva nome" else "Conferma creazione",
                { confirm(value) }, Modifier.fillMaxWidth(), canSave)
            LabLink("Annulla", cancel)
            Ornament()
        }
    }
}
