package it.arcanum

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.alpha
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
internal fun PageHeader(title: String, settings: () -> Unit, calendar: (() -> Unit)?, habits:(()->Unit)?=null) {
    Box(Modifier.fillMaxWidth()) {
        Painting(R.drawable.aetherion,Modifier.matchParentSize().alpha(.42f))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Ink.copy(.3f),Ink))))
        Row(Modifier.fillMaxWidth().padding(start=18.dp,end=8.dp,top=10.dp,bottom=8.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ArcLabel("Arcanum")
                Text(title,style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
            }
            if (habits!=null) TextButton(onClick=habits) {
                Relic(RelicKind.FEATHER,Modifier.size(23.dp))
                Text("Rituali",modifier=Modifier.padding(start=5.dp))
            }
            if (calendar!=null) IconButton(onClick=calendar) {
                Icon(Icons.Outlined.Today,"Apri la data di oggi in Agenda",tint=Parchment)
            }
            IconButton(onClick=settings) { Icon(Icons.Outlined.Settings,"Impostazioni",tint=Parchment) }
        }
    }
}

@Composable
internal fun SectionTitle(label: String, detail: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top=7.dp,bottom=1.dp),
        verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.semantics { heading() }, style=MaterialTheme.typography.titleLarge,color=Parchment)
        Box(Modifier.weight(1f).height(1.dp).background(giltLine))
        if (detail!=null) Text(detail,color=Brass,style=MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun Painting(id:Int,modifier:Modifier,alignment:Alignment =
    if(id==R.drawable.nox) BiasAlignment(0f,-.45f) else Alignment.CenterEnd) {
    val image = paintingBitmap(id)
    Box(modifier) {
        image?.let {
            Image(it,if(id==R.drawable.nox) "Ritratto di Elia e Nox" else null,
                Modifier.matchParentSize().testTag("painting-$id"),contentScale=ContentScale.Crop,alignment=alignment)
        }
    }
}

@Composable
internal fun XpRibbon(p:Profile,modifier:Modifier=Modifier) {
    val level=Engine.level(p.xp)
    val earned=p.xp-Engine.threshold(level)
    val next=Engine.threshold(level+1)-Engine.threshold(level)
    val fill by animateFloatAsState((earned.toFloat()/next.coerceAtLeast(1)).coerceIn(0f,1f),
        tween(530),label="Esperienza")
    Column(modifier,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("Liv. $level", color=Brass, fontSize=13.sp,fontWeight=FontWeight.Bold)
            Text("$earned / $next XP", color=Color(0xFFE0E6F3), fontSize=12.sp,lineHeight=16.sp)
        }
        Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF343E50),CircleShape)) {
            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().background(
                Brush.horizontalGradient(listOf(Color(0xFF9B5B29),Brass,Parchment)),CircleShape))
        }
    }
}

@Composable
internal fun ResourcesBar(w:World, modifier:Modifier=Modifier) {
    val p=w.profile
    Row(modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        listOf(Triple(RelicKind.GOLD,"Oro",p.gold.toString()),Triple(RelicKind.ESSENCE,"Essenza",p.essence.toString()),
            Triple(RelicKind.MANA,"Mana",p.mana.toString()),Triple(RelicKind.OWL,w.adventure.noxName,
                if(w.adventure.deathAt!=null) "†" else "${w.adventure.noxHp.toInt()} HP")).forEach { (art,label,amount) ->
            Row(Modifier.semantics(mergeDescendants=true){},verticalAlignment=Alignment.CenterVertically) {
                Relic(art,Modifier.size(29.dp),label)
                Spacer(Modifier.width(5.dp))
                Text(amount,color=Parchment,fontWeight=FontWeight.SemiBold,fontSize=14.sp,maxLines=1)
            }
        }
    }
}

@Composable
private fun StoryBanner(w:World, profile:()->Unit, settings:()->Unit, visit:(String)->Unit, practice:()->Unit) {
    val a=w.adventure
    val isNew=!a.prologueSeen
    val headline=when {
        a.battle!=null -> if (a.battle?.training == true) "Allenamento" else "Il Cortile del Quadrante"
        a.hasPage -> "Il Primo Nome"
        !isNew && w.hasRealCompletion -> "La sfida del Custode"
        else -> "La pagina mancante"
    }
    val chapter=when {
        a.battle!=null -> "Scontro sospeso"
        a.hasPage -> "Capitolo I   ·   Epilogo"
        else -> "Capitolo I   ·   Aetherion"
    }
    val location=if(a.hasPage || isNew) "story" else if(w.hasRealCompletion) "court" else "map"
    val line=when {
        a.battle!=null -> "Il tempo si è fermato. Riprendi da dove eri."
        a.hasPage -> if(a.pageChoice==null) "Livia ti aspetta nella Sala degli Indici." else "Il nome di Livia è salvo. La pagina ricorda la tua scelta."
        isNew -> "Una parola è sparita da ogni libro dell’Accademia."
        !w.hasRealCompletion -> "Completa un impegno per riaccendere la prima riga del Registro."
        a.equipped==null -> "Il portale è aperto. Puoi forgiare una magia o sfidare il Custode."
        else -> "Hai preparato ${a.equippedName}. Il Custode ti attende."
    }
    Box(Modifier.fillMaxWidth().heightIn(min=346.dp)) {
        Painting(R.drawable.aetherion,Modifier.matchParentSize(), BiasAlignment(.84f,0f))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Ink.copy(.97f), .19f to Ink.copy(.26f), .38f to Color.Transparent, .56f to Ink.copy(.47f),.86f to Ink.copy(.95f),1f to Ink)))
        Atmosphere(Modifier.matchParentSize(),w.settings.simplifyEffects)
        Column(Modifier.fillMaxWidth().padding(horizontal=17.dp)) {
            Row(Modifier.fillMaxWidth().padding(top=11.dp),verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable(onClickLabel="Apri personaggio",onClick=profile),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                    Painting(R.drawable.nox,Modifier.size(58.dp).border(1.5.dp,Brass,CircleShape).padding(3.dp)
                        .clip(CircleShape))
                    Column(Modifier.weight(1f)) {
                        Text(w.profile.name, color=Parchment, fontFamily=Titles, maxLines=1,overflow=TextOverflow.Ellipsis,
                            fontSize=20.sp,fontWeight=FontWeight.SemiBold)
                        XpRibbon(w.profile,Modifier.width(152.dp))
                    }
                }
                IconButton(onClick=settings,modifier=Modifier.background(Ink.copy(.62f),CircleShape)
                    .border(.75.dp,Brass.copy(.6f),CircleShape)) {
                    Icon(Icons.Outlined.Settings,"Impostazioni",tint=Parchment)
                }
            }
            Spacer(Modifier.height(98.dp))
            ArcLabel(chapter, Modifier.background(Ink.copy(.64f),CutCornerShape(4.dp)).padding(horizontal=7.dp,vertical=3.dp))
            Text(headline, color=Color(0xFFFFEAD0),fontFamily=Titles,fontSize=27.sp,lineHeight=31.sp,
                fontWeight=FontWeight.SemiBold,style=LocalTextStyle.current.copy(shadow=Shadow(Color.Black,Offset(1f,2f),8f)))
            Text(line,color=Color(0xFFE2E6EB),fontSize=14.sp,lineHeight=19.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                EnchantedButton(if(a.battle!=null) "Riprendi" else if(isNew) "Inizia la storia" else if(a.hasPage) "La pagina" else "Prosegui",
                    { if(a.battle!=null) practice() else visit(location) },Modifier.weight(1f))
                Row(Modifier.heightIn(min=48.dp).clip(CutCornerShape(8.dp)).background(Ink.copy(.68f))
                    .border(.8.dp,Bronze,CutCornerShape(8.dp)).clickable {
                        if(a.battle==null) practice() else visit("map")
                    }.padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Relic(if(a.battle==null) RelicKind.SWORDS else RelicKind.CASTLE,Modifier.size(28.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if(a.battle==null) "Allenamento" else "Mappa",color=Parchment,fontSize=14.sp)
                }
            }
            ResourcesBar(w,Modifier.padding(top=14.dp,bottom=3.dp).clickable(onClick=profile))
            Ornament(Modifier.padding(top=6.dp))
        }
    }
}

@Composable
internal fun EmptyState(icon: ImageVector, title: String, text: String, action: String? = null, onClick: () -> Unit = {}) {
    Frame {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Relic(if(icon==Icons.Outlined.Autorenew) RelicKind.HOURGLASS else RelicKind.BOOK,Modifier.size(45.dp))
            Text(title,style=MaterialTheme.typography.titleLarge)
        }
        EditorHint(text)
        if(action!=null) EnchantedButton(action, onClick)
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
    val cutoff = Engine.cutoff(task, row.date)
    var confirmReopen by remember(key, done) { mutableStateOf(false) }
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
            task.archived -> add(if (event) "Archiviato" else "Archiviata")
            done -> add((if (event) "Completato" else "Completata") + if (p.late) " in ritardo" else "")
            paused -> add(if (event) "Sospeso" else "Sospesa")
            p.status == Status.FAILED -> add("Scadenza mancata")
            cutoff != null -> {
                val deadline = Instant.ofEpochMilli(cutoff).atZone(ZoneId.of(task.zone))
                val stamp = if (deadline.toLocalDate().toString() == row.date) "HH:mm" else "d MMM HH:mm"
                add("Vincolante entro " + deadline.format(DateTimeFormatter.ofPattern(stamp, Italian)))
            }
            task.binding -> add("Fuori vincolo")
            !event && !habit && task.project.isBlank() -> add("Grado ${task.grade}")
        }
    }.joinToString("  ·  ")
    if (confirmReopen && done) {
        EditorConfirm("Riaprire dopo il termine?",
            task.title + "\nIl termine è trascorso. La riapertura applica la penalità prevista." +
                (if (event) "" else " Le ricompense ricevute verranno stornate.") +
                "\n\n" + entrySummary(Engine.penalty(task)),
            "Riapri", { confirmReopen = false }
        ) {
            confirmReopen = false
            send(Action.Undo(key))
        }
    }
    Row(
        Modifier.fillMaxWidth().clip(CutCornerShape(9.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF1E2C3D),Color(0xFF111D2D))))
            .border(.75.dp,if(done) Sea.copy(.45f) else Brass.copy(.32f),CutCornerShape(9.dp))
            .clickable(onClickLabel = "Apri dettagli") { open(key) }
            .padding(start = 4.dp, end = 11.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            task.archived || paused || p.status == Status.FAILED ->
                Icon(if (paused) Icons.Outlined.PauseCircle else Icons.Outlined.Info,
                    null, Modifier.padding(12.dp), tint = colors.onSurfaceVariant)
            event && cutoff == null && !done -> Relic(RelicKind.CALENDAR,Modifier.padding(9.dp).size(30.dp))
            future && !done -> Icon(Icons.Outlined.Schedule, "Periodo futuro", Modifier.padding(12.dp),
                tint = colors.onSurfaceVariant)
            habit && !done -> IconButton(onClick = { send(Action.Count(key, 1)) }) {
                Icon(Icons.Outlined.AddCircleOutline, "Aggiungi uno a ${task.title}", tint = colors.secondary)
            }
            else -> Checkbox(checked = done, enabled = !future,
                onCheckedChange = { checked ->
                    when {
                        checked -> send(Action.Complete(key))
                        cutoff != null && !p.late && System.currentTimeMillis() > cutoff -> confirmReopen = true
                        else -> send(Action.Undo(key))
                    }
                },
                modifier = Modifier.semantics { contentDescription = if (done) "Riapri ${task.title}" else "Completa ${task.title}" })
        }
        if (!event) Relic(task.stat.art, Modifier.size(34.dp).padding(end = 3.dp), task.stat.label)
        else if (cutoff != null || done) Relic(RelicKind.CALENDAR, Modifier.size(34.dp), "Appuntamento")
        Column(Modifier.weight(1f).padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(task.title, style = MaterialTheme.typography.titleMedium,
                color = if (done) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else null)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall,
                color = when {
                    p.status == Status.FAILED -> colors.error
                    !done && !paused && cutoff != null -> Brass
                    else -> colors.onSurfaceVariant
                })
            if (habit) LinearProgressIndicator(progress = { (p.count.toFloat() / task.goal).coerceIn(0f, 1f) },
                color = colors.secondary, modifier = Modifier.fillMaxWidth())
        }
        if (!event && !done && !paused && !task.archived && p.status == Status.OPEN && !p.imported) {
            Text(listOf("", "I", "II", "III", "IV", "V")[task.grade],fontFamily=Titles,color=Brass,
                modifier=Modifier.padding(horizontal=4.dp),fontSize=14.sp)
        }
        if (task.reminders.isNotEmpty() && !done) Icon(Icons.Outlined.NotificationsNone, "Promemoria",
            Modifier.size(18.dp), tint = colors.primary)
        Icon(Icons.Outlined.ChevronRight, null, tint = colors.onSurfaceVariant)
    }
}

@Composable
internal fun Today(
    world: World, today: LocalDate, plain: Boolean, tick: Long, open: (Key) -> Unit,
    send: (Action) -> Unit, create: (Kind) -> Unit, profile: () -> Unit, calendar: () -> Unit,
    settings:()->Unit, habits:()->Unit, visit:(String)->Unit, practice:()->Unit, oracle:()->Unit = {}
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
    val inset=PaddingValues(horizontal=17.dp)
    LazyColumn(contentPadding=PaddingValues(bottom=96.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        if (!plain) item { StoryBanner(world,profile,settings,visit,practice) }
        else item { PageHeader("Oggi",settings,calendar,habits) }
        item {
            Row(Modifier.fillMaxWidth().padding(inset),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(onClick=calendar)) {
                    if(!plain) Text("Oggi",fontFamily=Titles,fontSize=24.sp,lineHeight=28.sp,color=Parchment)
                    Text(today.dayText("EEEE d MMMM"),color=Brass,fontSize=14.sp)
                }
                if (!plain) {
                    TextButton(onClick=habits) {
                        Relic(RelicKind.FEATHER,Modifier.size(22.dp))
                        Text("Rituali",modifier=Modifier.padding(start=5.dp))
                    }
                    IconButton(onClick={create(Kind.TASK)},modifier=Modifier.background(Brass,CutCornerShape(10.dp))) {
                        Icon(Icons.Outlined.Add,"Nuova attività",tint=Ink)
                    }
                }
            }
        }
        val activePause = world.pauses.lastOrNull { it.taskId == null && today.toString() in it.start..it.end }
        if (activePause != null) item { Box(Modifier.padding(inset)) { EditorHint("Sospensione fino al " + LocalDate.parse(activePause.end).dayText()) } }
        if (events.isNotEmpty()) {
            item { Box(Modifier.padding(inset)) { SectionTitle("Appuntamenti") } }
            items(events) { Box(Modifier.padding(inset)) { TaskLine(it, open, send) } }
        }
        if (tasks.isNotEmpty()) item { Box(Modifier.padding(inset)) { SectionTitle("Attività", "$done su ${tasks.size}") } }
        if (tasks.isEmpty() && events.isEmpty()) item {
            Frame(Modifier.padding(inset)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Relic(RelicKind.WISDOM, Modifier.size(66.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if(plain) "Agenda vuota" else "Il tuo primo impegno",color=Parchment,
                            style=MaterialTheme.typography.titleLarge)
                        EditorHint(if(plain) "Aggiungi un impegno o un’abitudine." else
                            "Completa un’attività per ottenere esperienza, oro e ingredienti.")
                    }
                }
                EnchantedButton("Crea attività", { create(Kind.TASK) },Modifier.fillMaxWidth())
            }
        }
        items(tasks.sortedBy { it.p.status == Status.DONE }) { Box(Modifier.padding(inset)) { TaskLine(it, open, send) } }
        item {
            Row(Modifier.fillMaxWidth().padding(inset), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { create(Kind.EVENT) }) { Text("+ Appuntamento") }
                TextButton(onClick = { create(Kind.HABIT) }) { Text("+ Abitudine") }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(inset).clip(Shape).clickable(onClick=oracle)
                .padding(9.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Relic(RelicKind.FOCUS,Modifier.size(45.dp))
                Column(Modifier.weight(1f)) {
                    ArcLabel("Oracolo")
                    Text("Pianifica con ChatGPT", style=MaterialTheme.typography.titleLarge,color=Parchment)
                }
                Icon(Icons.Outlined.ChevronRight,null,tint=Brass)
            }
        }
        if (overdue.isNotEmpty()) {
            item { Box(Modifier.padding(inset)) { SectionTitle("Da recuperare", overdue.size.toString()) } }
            items(overdue) { Box(Modifier.padding(inset)) { TaskLine(it, open, send, showDate = true) } }
        }
        if (!plain) item {
            Row(Modifier.fillMaxWidth().padding(inset).clip(Shape).clickable { visit("map") }.padding(9.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Relic(RelicKind.COMPASS,Modifier.size(45.dp))
                Column(Modifier.weight(1f)) {
                    ArcLabel("Mappa del Regno")
                    Text("Esplora Aetherion",style=MaterialTheme.typography.titleLarge)
                }
                Icon(Icons.Outlined.ChevronRight,null,tint=Brass)
            }
        }
        val failed = day.filter { it.p.status == Status.FAILED }
        if (failed.isNotEmpty()) item {
            TextButton(onClick = profile) { Text("Vedi le conseguenze nel registro") }
        }
    }
}
