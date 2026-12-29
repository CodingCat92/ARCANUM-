package it.arcanum

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import android.graphics.BitmapFactory
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import it.arcanum.domain.*
import java.util.Locale
import kotlin.math.*

private val gold = Color(0xFFFFDA91)
private val cyan = Color(0xFF81EBD6)
private val danger = Color(0xFFFFA477)
private val navy = Color(0xFF101522)
private val ivory = Color(0xFFFFF1D7)
private val lilac = Color(0xFFDAB5FA)

private enum class Mode { READY, PLAY, PAUSE, LEAVE, FINISHED }

private fun Battle.hint(): String = when (stage) {
    Stage.ADVANCE -> if (locked) "Bersaglio agganciato · attacca" else "Mira libera · orientati col movimento"
    Stage.WARNING -> when {
        !threat -> "Fuori pericolo · attacca"
        hazard == Hazard.RITUAL -> "Colpisci la runa o esci dal disco"
        hazard == Hazard.SWEEP -> if (enemy.x < 360f) "Varco a destra · spostati" else "Varco a sinistra · spostati"
        abs(line.x) < abs(line.y) -> "Muoviti a destra o sinistra"
        else -> "Muoviti in alto o in basso"
    }
    Stage.FRACTURE -> "Frattura · danni ×1,5"
    Stage.RECOVERY -> if (exposed && !immune && boss) "Sigillo esposto · colpo base" else "Recupero · attacca"
    Stage.CHANGE -> when (phase) {
        1 -> "I · Il guardiano · usa Fuoco"
        2 -> "II · Il copista · usa Ghiaccio"
        else -> "III · Il nome perduto"
    }
    Stage.REST -> "Raschiatore sconfitto · arriva il Custode"
}

private fun Battle.notice(): String {
    fun clock() = String.format(Locale.ITALIAN, "%.1f s", remaining / 60f)
    return when (stage) {
        Stage.WARNING -> "${hazard.label} · ${clock()}"
        Stage.FRACTURE -> "Frattura · ${clock()}"
        else -> if (effectTime > 0) effect else if (boss) "Fase $phase di 3" else "Prima ondata"
    }
}

/** A single foreground loop. Pauses never accrue simulation time. */
@Composable
internal fun CombatScreen(world: World, send: (Action) -> Unit, exit: () -> Unit) {
    val initial = world.adventure.battle
    if (initial == null) {
        LaunchedEffect(Unit) { exit() }
        return
    }
    val owner = LocalLifecycleOwner.current
    val audio = rememberAudio()
    val dispatch by rememberUpdatedState(send)
    var scene by remember(initial.id) { mutableStateOf(initial) }
    var mode by remember(initial.id) { mutableStateOf(Mode.READY) }
    var stick by remember(initial.id) { mutableStateOf(Point2.ZERO) }
    var destination by remember(initial.id) { mutableStateOf<Point2?>(null) }
    var swap by remember { mutableStateOf(false) }
    var queued by remember(initial.id) { mutableStateOf<Order?>(null) }
    var advance by remember(initial.id) { mutableStateOf<Point2?>(null) }

    fun save() { dispatch(Action.SaveBattle(scene)) }
    fun steer(): Point2 {
        val delta = destination?.minus(scene.player) ?: return stick
        if (delta.length() > 5f) return delta.unit()
        destination = null
        return Point2.ZERO
    }
    fun freeze(next: Mode) {
        stick = Point2.ZERO
        destination = null
        queued = null
        advance = null
        mode = next
    }
    fun stop(next: Mode) {
        freeze(next)
        save()
    }
    fun dismissPause() {
        if (mode == Mode.LEAVE) mode = Mode.PAUSE else freeze(Mode.READY)
    }
    LaunchedEffect(initial) {
        // The last pre-rotation checkpoint can finish after this screen is recreated.
        // Never write the superseded frame back, even if a retreat was pending.
        val newerAction = initial.tick == scene.tick &&
            (initial.casts > scene.casts || initial.healingPotions < scene.healingPotions ||
                initial.manaPotions < scene.manaPotions)
        if (initial.tick > scene.tick || newerAction) {
            scene = initial
            freeze(Mode.READY)
        } else if (!scene.training && scene.outcome == Outcome.ACTIVE &&
            initial.noxHp < scene.noxHp &&
            (!initial.hasNox || initial.healingPotions <= scene.healingPotions)) {
            // Reconciliation can injure Nox while the arena is frozen. A delayed
            // acknowledgement from before a local potion must not undo the cure.
            scene = scene.copy(noxHp = initial.noxHp,
                protectedByNox = scene.protectedByNox && initial.hasNox)
            if (queued == Order.SHIELD || queued == Order.HEAL_NOX) queued = null
        }
    }
    fun order(command: Order) {
        val updated = Combat.act(scene, command, steer())
        if (updated != scene) {
            orderSound(command)?.let(audio::play)
            scene = updated
            if (updated.outcome != Outcome.ACTIVE) mode = Mode.FINISHED
            if (command != Order.STRIKE && command != Order.GUARD && command != Order.DODGE) save()
        }
    }
    fun play() {
        audio.battleRunning(true)
        advance?.let { destination = (scene.player + it * 155f).bounded() }
        queued?.let { order(it) }
        queued = null
        advance = null
        mode = Mode.PLAY
    }
    LaunchedEffect(audio, mode) { audio.battleRunning(mode == Mode.PLAY) }
    DisposableEffect(owner, initial.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && mode == Mode.PLAY) stop(Mode.READY)
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            audio.battleRunning(false)
            owner.lifecycle.removeObserver(observer)
            if (mode == Mode.PLAY) save()
        }
    }
    BackHandler {
        when (mode) {
            Mode.PLAY, Mode.READY -> stop(Mode.PAUSE)
            Mode.PAUSE, Mode.LEAVE -> dismissPause()
            Mode.FINISHED -> save()
        }
    }
    LaunchedEffect(initial.id, mode) {
        if (mode != Mode.PLAY) return@LaunchedEffect
        var last = withFrameNanos { it }
        var accumulated = 0L
        while (mode == Mode.PLAY) {
            val now = withFrameNanos { it }
            if (mode != Mode.PLAY) break
            accumulated += (now - last).coerceIn(0L, 150_000_000L) * 60L
            last = now
            if (accumulated < 2_000_000_000L) continue
            val before = scene
            var frame = before
            val direction = steer()
            while (accumulated >= 1_000_000_000L && frame.outcome == Outcome.ACTIVE) {
                frame = Combat.step(frame, direction)
                accumulated -= 1_000_000_000L
            }
            battleSound(before, frame)?.let(audio::play)
            scene = frame
            if (frame.outcome != Outcome.ACTIVE) mode = Mode.FINISHED
            if (frame.tick / 60 != before.tick / 60 || frame.phase != before.phase ||
                frame.wave != before.wave || frame.hp != before.hp || frame.noxHp != before.noxHp ||
                frame.outcome != Outcome.ACTIVE) save()
        }
    }

    val playing = mode == Mode.PLAY
    val pause = { stop(Mode.PAUSE) }
    val controls: @Composable (Boolean) -> Unit = { tall ->
        CombatButtons(scene, tall, playing, ::order, pause)
    }
    val joystick: @Composable () -> Unit = {
        Joystick(stick, playing) {
            stick = it
            destination = null
        }
    }
    val atlas = ImageBitmap.imageResource(R.drawable.duel)
    val resources = LocalResources.current
    val courtyard = remember(resources, world.settings.eco) {
        BitmapFactory.decodeResource(resources, R.drawable.cortile, BitmapFactory.Options().apply {
            inSampleSize = if (world.settings.eco) 2 else 1
        }).asImageBitmap()
    }
    val field: @Composable BoxScope.() -> Unit = {
        Image(courtyard, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        val frame = scene
        Canvas(Modifier.fillMaxSize().semantics {
            contentDescription = frame.enemyName + ". " + frame.hint()
        }.pointerInput(playing) {
            if (playing) detectTapGestures { point ->
                destination = Point2(point.x / size.width * 720f, (point.y / size.height - .27f) * 520f / .68f).bounded()
            }
        }) {
            drawBattle(atlas, frame, world.adventure, world.settings.simplifyEffects)
        }
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(navy.copy(.94f), Color.Transparent)))
            .padding(start = 16.dp, end = 16.dp, top = 7.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(frame.enemyName, style = MaterialTheme.typography.titleMedium, fontFamily = Titles, color = ivory,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (frame.boss) Row(Modifier.padding(end = 6.dp).clearAndSetSemantics {
                    contentDescription = "Integrità ${frame.integrity} su tre"
                }) {
                    repeat(3) { i ->
                        Relic(RelicKind.ESSENCE, Modifier.size(19.dp).alpha(if (i < frame.integrity) 1f else .24f))
                    }
                }
                Text("${frame.enemyHp} / ${frame.enemyMax}", fontSize = 12.sp, color = ivory)
            }
            Meter(frame.enemyHp.toFloat() / frame.enemyMax, if (frame.stage == Stage.FRACTURE) gold else danger)
        }
        if (mode == Mode.READY || mode == Mode.FINISHED) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, navy.copy(.92f))))
                .padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val label = when {
                    mode == Mode.FINISHED -> "Riprova il salvataggio"
                    frame.tick > 0 -> "Riprendi"
                    else -> "Inizia lo scontro"
                }
                EnchantedButton(label, { if (mode == Mode.FINISHED) save() else play() })
            }
        }
    }
    Column(Modifier.fillMaxSize().background(navy)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (mode != Mode.FINISHED) pause() }) {
                Relic(RelicKind.HOURGLASS, Modifier.size(36.dp), "Sospensione astrale")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (!playing) { if (scene.training) "Allenamento" else "Cortile del Quadrante" }
                    else scene.notice(), color = if (scene.threat) danger else gold,
                    style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (!playing && scene.tick == 0) "Tocca il suolo per muoverti" else scene.hint(),
                    fontSize = 12.sp, color = ivory, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            IconButton(enabled = mode != Mode.FINISHED, onClick = { order(Order.AIM) }) {
                Relic(RelicKind.FOCUS, Modifier.size(36.dp).alpha(if (scene.locked) 1f else .45f),
                    if (scene.locked) "Disattiva aggancio" else "Aggancia bersaglio")
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight * 1.36f && maxWidth >= 540.dp) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    if (swap) controls(true) else joystick()
                    Column(Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth().weight(1f), content = field)
                        Resources(scene)
                    }
                    if (swap) joystick() else controls(true)
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().weight(1f), content = field)
                    Resources(scene)
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly) {
                        if (swap) controls(false)
                        joystick()
                        if (!swap) controls(false)
                    }
                }
            }
        }
    }
    if (mode == Mode.PAUSE || mode == Mode.LEAVE) {
        val leaving = mode == Mode.LEAVE
        val s = scene
        Dialog(onDismissRequest = ::dismissPause) {
            Column(Modifier.fillMaxWidth().heightIn(max = 630.dp).background(navy, CutCornerShape(13.dp))
                .border(1.dp, gold.copy(.48f), CutCornerShape(13.dp)).verticalScroll(rememberScrollState())
                .padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (leaving) "Ritirata" else "Sospensione astrale",
                    style = MaterialTheme.typography.headlineSmall, color = gold)
                if (leaving) {
                    Text(if (s.training) "L’allenamento termina senza costi né ricompense." else
                        "Rinunci al bottino. Restano le ferite e i consumi, senza altre penalità.", color = ivory)
                    Text("Vita ${s.hp} · Mana ${s.mana}\nCure ${s.healingPotions} · Pozioni di mana ${s.manaPotions}",
                        color = cyan)
                    EnchantedButton("Conferma ritirata", { order(Order.RETREAT) }, Modifier.fillMaxWidth())
                    TextButton(onClick = { mode = Mode.PAUSE }) { Text("Annulla") }
                } else {
                    Text(s.notice() + " · " + s.hint(), color = ivory)
                    if (s.training) Text("Allenamento · nessun costo o premio", color = cyan)
                    Text("Scegli un’azione da eseguire alla ripresa.", color = ivory)
                    val spell = s.spell
                    val spellTitle = if (spell == null) "Nessuna magia equipaggiata" else
                        "${spell.name} · ${spell.mana} MP · ${spell.resonance} R"
                    val choices = buildList {
                        add(Order.SPELL to spellTitle)
                        add(Order.HEAL to "Cura · +${min(25, s.maxHp - s.hp)} HP · ×${s.healingPotions}")
                        add(Order.MANA to "Mana · +${min(30, s.maxMana - s.mana)} MP · ×${s.manaPotions}")
                        if (s.hasNox) {
                            add(Order.HEAL_NOX to "Cura ${world.adventure.noxName} · ${ceil(s.noxHp).toInt()} HP")
                            add(Order.SHIELD to if (s.noxHp <= 12) "Protezione · il gufo morirà al colpo"
                                else "Protezione · −12 HP al gufo se colpito")
                        }
                        add(Order.STRIKE to "Attacca")
                        add(Order.GUARD to "Parata · 10 vigore")
                        add(Order.DODGE to "Schivata · 20 vigore")
                    }
                    for ((command, label) in choices) OutlinedButton(
                        enabled = Combat.available(s, command), modifier = Modifier.fillMaxWidth(),
                        onClick = { queued = command.takeUnless { queued == command }; advance = null }
                    ) {
                        Relic(command.relic(s), Modifier.size(28.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (queued == command) "✓ $label" else label)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("←" to Point2(-1f, 0f), "↑" to Point2(0f, -1f),
                            "↓" to Point2(0f, 1f), "→" to Point2(1f, 0f)).forEachIndexed { index, (arrow, delta) ->
                            TextButton(onClick = { queued = null; advance = delta },
                                modifier = Modifier.weight(1f).semantics {
                                    contentDescription = "Passo " + listOf("a sinistra", "in alto", "in basso", "a destra")[index]
                                }) { Text(arrow, color = if (advance == delta) cyan else ivory, fontSize = 20.sp) }
                        }
                    }
                    TextButton(onClick = { swap = !swap }) { Text("Inverti i comandi") }
                    EnchantedButton(if (queued == null && advance == null) "Riprendi" else "Esegui e riprendi",
                        ::play, Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { save(); exit() }, Modifier.fillMaxWidth()) { Text("Salva ed esci") }
                    TextButton(onClick = { mode = Mode.LEAVE }) { Text("Ritirata") }
                }
            }
        }
    }
}

@Composable
private fun Meter(value: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(5.dp).background(navy.copy(.8f), CircleShape)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0f, 1f))
            .background(Brush.horizontalGradient(listOf(color.copy(.65f), color)), CircleShape))
    }
}

@Composable
private fun Resources(scene: Battle) {
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        fun amount(i: Float) = i.roundToInt()
        @Composable fun RowScope.stat(label: String, value: Int, cap: Int, color: Color) {
            Column(Modifier.weight(1f)) {
                Text("$label $value", color = color, fontSize = 12.sp, maxLines = 1)
                Meter(value.toFloat() / cap, color)
            }
        }
        stat("HP", scene.hp, scene.maxHp, Color(0xFFFF987F))
        stat("MP", scene.mana, scene.maxMana, Color(0xFFA8BDFF))
        stat("Vig.", amount(scene.vigor), 100, cyan)
        stat("Ris.", amount(scene.resonance), 100, lilac)
    }
}

private fun Order?.relic(b: Battle): RelicKind = when (this) {
    Order.STRIKE -> RelicKind.WAND
    Order.SPELL -> when (b.spell?.element) {
        Element.ICE -> RelicKind.ICE
        Element.FIRE -> RelicKind.FIRE
        null -> RelicKind.ESSENCE
    }
    Order.HEAL, Order.HEAL_NOX -> RelicKind.HEALING
    Order.GUARD, Order.SHIELD -> RelicKind.SHIELD
    Order.DODGE -> RelicKind.FEATHER
    Order.MANA -> RelicKind.MANA
    else -> RelicKind.BOOK
}

@Composable
private fun CombatButtons(b: Battle, tall: Boolean, enabled: Boolean, use: (Order) -> Unit, pause: () -> Unit) {
    val commands = listOf(
        Order.STRIKE to "Colpo",
        Order.GUARD to "Parata",
        Order.DODGE to "Schiva",
        Order.SPELL to "Magia",
        Order.HEAL to "Cura ${b.healingPotions}",
        null to "Scelte"
    )
    val count = if (tall) 2 else 3
    Column(Modifier.width(if (tall) 142.dp else 198.dp).verticalScroll(rememberScrollState())
        .padding(4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (pair in commands.chunked(count)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for ((command, label) in pair) {
                    val active = if (command == null) b.outcome == Outcome.ACTIVE else enabled && Combat.available(b, command)
                    val accent = when (command) {
                        Order.STRIKE -> gold
                        Order.SPELL -> lilac
                        Order.HEAL -> danger
                        else -> cyan
                    }
                    val tint = if (active) accent else ivory.copy(.43f)
                    Surface(onClick = { if (command == null) pause() else use(command) },
                        enabled = active, shape = CutCornerShape(8.dp),
                        color = if (active) accent.copy(.11f) else ivory.copy(.04f),
                        modifier = Modifier.weight(1f).heightIn(min = 60.dp)
                            .border(1.dp, tint.copy(if (active) .52f else .16f), CutCornerShape(8.dp))) {
                        Column(Modifier.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Relic(command.relic(b), Modifier.size(36.dp).alpha(if (active) 1f else .57f))
                            Text(label, color = tint, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Joystick(stick: Point2, enabled: Boolean, move: (Point2) -> Unit) {
    Box(Modifier.size(112.dp).semantics { contentDescription = "Movimento. Trascina o usa i passi in Scelte." }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            fun point(at: Offset) {
                val v = Point2(at.x - size.width / 2f, at.y - size.height / 2f)
                move(if (v.length() < size.width * .08f) Point2.ZERO else v.unit())
            }
            detectDragGestures(onDragStart = ::point,
                onDragEnd = { move(Point2.ZERO) }, onDragCancel = { move(Point2.ZERO) }) { drag, _ ->
                point(drag.position)
                drag.consume()
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(Brush.radialGradient(listOf(cyan.copy(.02f), cyan.copy(.12f)), radius = r), r * .9f)
            drawCircle(cyan.copy(.5f), r * .9f, style = Stroke(1.dp.toPx()))
            drawCircle(gold.copy(.36f), r * .68f, style = Stroke(1f))
            for (i in 0..15) {
                val a = i * 2 * PI / 16
                val d = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(if (i % 4 == 0) gold else cyan.copy(.42f), center + d * r * .73f,
                    center + d * r * .89f, if (i % 4 == 0) 2.dp.toPx() else 1f)
            }
        }
        Relic(RelicKind.COMPASS, Modifier.align(Alignment.Center)
            .offset(x = (stick.x * 26).dp, y = (stick.y * 26).dp).size(50.dp))
    }
}
