package it.arcanum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import it.arcanum.domain.*
import java.time.*
import java.time.format.DateTimeFormatter

internal fun Int.signed() = if (this > 0) "+$this" else toString()

private enum class Dossier(val title:String){
    STATS("Statistiche"), PACK("Zaino"), PET("Famiglio"), LOG("Registro")
}

private fun Stat.benefit(p:Profile):String {
    val demo=Combat.start(World(profile=p),"preview")
    return when(this) {
        Stat.WISDOM -> "Accresce il mana massimo e la potenza magica. Ora hai ${p.maxMana} MP massimi e ${demo.power} di potenza."
        Stat.DISCIPLINE -> "Rinforza la difesa contro gli attacchi fisici. Difesa attuale ${demo.defense}."
        Stat.FOCUS -> "A ogni punto di Concentrazione ottieni 2 MP massimi. Limite attuale ${p.maxMana} MP."
        Stat.VITALITY -> "Ogni punto aumenta di 5 la salute massima e contribuisce alla difesa. Salute massima ${p.maxHp} HP."
        Stat.CREATIVITY -> "Amplia il potere delle formule che puoi forgiare e contribuisce alla potenza magica. Budget attuale ${p.budget}."
        Stat.COURAGE -> "Aumenta la probabilità di colpo critico. Probabilità attuale ${(demo.crit / 100.0).display()}%."
        Stat.BALANCE -> "Riduce i danni magici. Resistenza attuale ${demo.resistance}."
        Stat.EMPATHY -> "Riduce i danni da corruzione al gufo del ${minOf(50.0,Engine.stat(p.growth[this]?:0)*.5).display()}%."
    }
}

@Composable
private fun StatTile(stat:Stat,p:Profile,modifier:Modifier,select:()->Unit) {
    val points=p.growth[stat]?:0
    val level=Engine.stat(points)
    val part=points.toLong()-(level.toLong()*(level-1)-90)
    val needed=2*level
    val edge=CutCornerShape(8.dp)
    Column(modifier.clip(edge).background(Brush.linearGradient(listOf(Color(0xFF253246),Color(0xFF0F1929))))
        .border(.75.dp,Brass.copy(.41f),edge).clickable(onClickLabel="Effetti di ${stat.label}",onClick=select)
        .padding(9.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Relic(stat.art,Modifier.size(46.dp))
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.End) {
                Text("$level",fontFamily=Titles,fontSize=24.sp,lineHeight=25.sp,color=Parchment)
                Text("$part / $needed PC",color=Sea,fontSize=11.sp,lineHeight=15.sp)
            }
        }
        Text(stat.label,style=MaterialTheme.typography.titleMedium,color=Parchment,fontSize=15.sp,lineHeight=19.sp)
        Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0xFF394657),CircleShape)){
            Box(Modifier.fillMaxHeight().fillMaxWidth((part.toFloat()/needed).coerceIn(0f,1f)).background(Sea,CircleShape))
        }
    }
}

@Composable
internal fun Character(world:World,open:(Key)->Unit,settings:()->Unit,send:(Action)->Unit,magic:()->Unit) {
    val p=world.profile
    val a=world.adventure
    val history=remember(world.entries){world.entries.asReversed()}
    val names=remember(world.tasks){world.tasks.associateBy { it.id }}
    var page by rememberSaveable { mutableStateOf(Dossier.STATS) }
    var selected by rememberSaveable { mutableStateOf<Stat?>(null) }
    val inset=PaddingValues(horizontal=15.dp)
    LazyColumn(contentPadding=PaddingValues(bottom=32.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item {
            Box(Modifier.fillMaxWidth().heightIn(min=224.dp)) {
                Painting(R.drawable.aetherion,Modifier.matchParentSize().alpha(.7f))
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Ink.copy(.36f),Ink.copy(.6f),Ink))))
                Atmosphere(Modifier.matchParentSize(),world.settings.simplifyEffects)
                Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Painting(R.drawable.nox,Modifier.size(95.dp).border(1.dp,Brass,CircleShape).padding(4.dp)
                            .clip(CircleShape))
                        Column(Modifier.weight(1f)) {
                            ArcLabel(p.difficulty.title())
                            Text(p.name,fontFamily=Titles,fontWeight=FontWeight.Bold,color=Parchment,
                                maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=21.sp,lineHeight=26.sp)
                            XpRibbon(p)
                        }
                        IconButton(onClick=settings,modifier=Modifier.background(Ink.copy(.77f),CircleShape)) {
                            Icon(Icons.Outlined.Settings,"Impostazioni",tint=Parchment)
                        }
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Relic(RelicKind.VITALITY,Modifier.size(24.dp))
                        Text("${a.hp}/${p.maxHp} HP",color=Color(0xFFFFBBA9),fontSize=14.sp)
                        Spacer(Modifier.weight(1f))
                        Text("Corruzione ${p.corruption.display()}%",color=Color(0xFFCFC5EE),fontSize=14.sp)
                    }
                    ResourcesBar(world)
                    Ornament()
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Dossier.entries.forEach { option ->
                            val current=option==page
                            Column(Modifier.weight(if(option==Dossier.STATS)1.22f else 1f)
                                .selectable(current, role=Role.Tab,onClick={page=option})
                                .heightIn(min=44.dp),horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.Center) {
                                Text(option.title,color=if(current) Brass else Color(0xFFC5D0DF),
                                    fontSize=14.sp,fontWeight=if(current)FontWeight.Bold else FontWeight.Normal)
                                Spacer(Modifier.height(6.dp))
                                if(current) Box(Modifier.fillMaxWidth().height(1.dp).background(giltLine))
                            }
                        }
                    }
                }
            }
        }
        if(a.chronosRemaining>0) item {
            Frame(Modifier.padding(inset)) {
                Text("Chronos I",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.titleLarge)
                EditorHint("−25% XP per impegni con orario. Completa puntualmente altri ${a.chronosRemaining} impegni con orario per sciogliere la maledizione.")
            }
        }
        when(page) {
            Dossier.STATS -> {
                items(Stat.entries.chunked(2)) { row ->
                    Row(Modifier.fillMaxWidth().padding(inset),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        row.forEach { stat -> StatTile(stat,p,Modifier.weight(1f)){selected=stat} }
                    }
                }
                item {
                    Frame(Modifier.padding(inset)) {
                        ArcLabel("Cronache dell’Accademia")
                        Text("${p.xp} XP totali  ·  Livello massimo ${p.bestLevel}")
                        val done = world.progress.count { it.status == Status.DONE }
                        val activity = if (done == 1) "1 impegno completato" else "$done impegni completati"
                        val wins = if (a.victories == 1) "1 vittoria" else "${a.victories} vittorie"
                        EditorHint("$activity  ·  $wins nel Cortile")
                        if(a.hasPage) Text("Pagina del Primo Nome  ·  "+when(a.pageChoice){
                            PageChoice.GUARDIAN -> "Al Custode"
                            PageChoice.REGISTER -> "Nel Registro"
                            null -> "Da affidare"
                        },color=Sea)
                        EditorRow("Difficoltà · ${p.difficulty.title()}","Modifica nome e preferenze",onClick=settings)
                    }
                }
            }
            Dossier.PACK -> item { Pack(world,send,magic) }
            Dossier.PET -> item { Companion(world,send) }
            Dossier.LOG -> {
                if(history.isEmpty()) item {
                    Box(Modifier.padding(inset)){EmptyState(Icons.Outlined.History,"Nessun movimento","Qui troverai ogni ricompensa, spesa e perdita.")}
                }
                items(history,key={it.id}) { entry ->
                    val task=names[entry.key.taskId]
                    val date=Instant.ofEpochMilli(entry.at).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm",Italian))
                    val title=when(entry.type) {
                        EntryType.MAGIC -> "Laboratorio"
                        EntryType.EXPEDITION -> "Cortile del Quadrante"
                        EntryType.ECLIPSE -> "Eclissi"
                        else -> task?.title?:"Voce eliminata"
                    }
                    Frame(Modifier.padding(inset).clickable(enabled=task!=null){open(entry.key)}) {
                        EditorHint("$date  ·  ${entry.reason}")
                        Text(title,style=MaterialTheme.typography.titleMedium)
                        Text(entrySummary(entry),color=if(entry.xp<0 || entry.gold<0 || entry.corruption>0)
                            MaterialTheme.colorScheme.error else Sea)
                    }
                }
            }
        }
    }
    selected?.let { stat ->
        AlertDialog(onDismissRequest={selected=null},icon={Relic(stat.art,Modifier.size(106.dp))},
            title={Text("${stat.label}  ·  ${Engine.stat(p.growth[stat]?:0)}")},
            text={Text(stat.benefit(p)+"\n\nPer allenarla, sceglila in Progressione quando crei un’attività. Ogni completamento aggiunge punti crescita.")},
            confirmButton={TextButton(onClick={selected=null}){Text("Chiudi")}})
    }
}

@Composable
private fun Pack(w:World,send:(Action)->Unit,magic:()->Unit) {
    val p=w.profile
    val a=w.adventure
    val ready=a.battle==null
    Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(!ready) EditorHint("Concludi lo scontro per cambiare la dotazione.")
        Frame {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Relic(RelicKind.WAND,Modifier.size(82.dp))
                Column(Modifier.weight(1f)) {
                    Text(if(a.serviceWand)"Bacchetta di servizio" else "Bacchetta astrale",style=MaterialTheme.typography.titleLarge,color=Parchment)
                    EditorHint(if(a.wandLost)"Bacchetta originale perduta" else "Durabilità ${a.wandDurability} / 100")
                    Text(a.equippedName?:"Magia non equipaggiata",color=Sea)
                }
            }
            if(a.ward) EditorHint("Protezione attiva fino alla prossima sconfitta.")
            if(a.wandLost || a.wandDurability==0) EditorHint(if(a.serviceWand)
                "La bacchetta di servizio permette di usare la magia." else "Completa una nuova attività per ricevere una bacchetta di servizio.")
            if(!a.wandLost && a.wandDurability<100)
                OutlinedButton(onClick={send(Action.Repair)}, enabled=ready && p.gold>=a.repairCost) { Text("Ripara · ${a.repairCost} oro") }
            if(!a.ward && !a.wandLost && a.wandDurability>0)
                OutlinedButton(onClick={send(Action.Protect)}, enabled=ready && p.essence>=10) { Text("Proteggi · 10 essenza") }
            EditorHint("Rischio di perdita contro il Custode · ${w.lossRisk(true).display()}%")
        }
        Frame {
            ArcLabel("Scorte")
            val stock=listOf(Triple(RelicKind.HEALING,"Cura",a.healingPotions),Triple(RelicKind.MANA,"Mana",a.manaPotions),
                Triple(RelicKind.DEW,"Rugiada",a.dew),Triple(RelicKind.SAGE,"Salvia",a.sage),Triple(RelicKind.FLOWER,"Vetroluna",a.flower))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                stock.forEach { (art,name,count) ->
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                        Relic(art,Modifier.size(46.dp))
                        Text(name,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text("× $count",color=Brass)
                    }
                }
            }
            if(a.hp<p.maxHp && a.healingPotions>0) OutlinedButton(onClick={send(Action.UsePotion(Potion.HEALING))},enabled=ready) { Text("Bevi una cura · +25 HP") }
            if(p.mana<p.maxMana && a.manaPotions>0) OutlinedButton(onClick={send(Action.UsePotion(Potion.MANA))},enabled=ready) { Text("Bevi una pozione · +30 MP") }
            if(a.hp<p.maxHp/2) EnchantedButton("Riposa in Accademia",{send(Action.Rest)},Modifier.fillMaxWidth(),ready)
            if(p.corruption>0) OutlinedButton(onClick={send(Action.Purify)},enabled=ready && p.gold>=40 && p.essence>=10) {
                Text("Purifica fino a 15 punti · 40 oro e 10 essenza")
            }
            EnchantedButton("Apri il laboratorio",magic,Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Companion(w:World,send:(Action)->Unit) {
    val a=w.adventure
    val ready=a.battle==null
    var name by rememberSaveable(a.noxName){ mutableStateOf(a.noxName) }
    var cloak by rememberSaveable(a.cloak){ mutableIntStateOf(a.cloak) }
    var plumage by rememberSaveable(a.plumage){ mutableIntStateOf(a.plumage) }
    var accompanying by rememberSaveable(a.bringNox){ mutableStateOf(a.bringNox) }
    Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Frame {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Relic(RelicKind.OWL,Modifier.size(104.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.noxName,style=MaterialTheme.typography.headlineSmall,color=Parchment)
                    Text("Liv. ${a.noxLevel}  ·  ${a.noxXp} XP",color=Brass)
                    Text("${a.noxHp.display()} / ${a.noxMaxHp} HP",color=Sea)
                }
            }
            if(a.deathAt!=null) {
                Text("In memoria di ${a.noxName}",color=Brass)
                EditorHint("Il tuo gufo è caduto. Puoi proseguire da solo.")
            } else {
                EditorHint("Il gufo riceve il 20% dell’esperienza dei tuoi impegni. A partire dal 40% di corruzione perde salute ogni giorno.")
                if(a.noxHp<a.noxMaxHp && a.healingPotions>0)
                    OutlinedButton(onClick={send(Action.UsePotion(Potion.HEALING,true))},enabled=ready){Text("Somministra una cura")}
                OutlinedTextField(name,{name=it.take(28)},label={Text("Nome del gufo")},enabled=ready,singleLine=true)
                EditorToggle("Porta in spedizione",accompanying,"Se ti protegge rischia la vita."){accompanying=it}
                EditorChoice("Piumaggio",plumage,listOf(0,1,2),{listOf("Avorio","Miele","Ametista")[it]}){plumage=it}
            }
            EditorChoice("Mantello",cloak,listOf(0,1,2),{listOf("Notte","Cremisi","Indaco")[it]}){cloak=it}
            val atlas = paintingBitmap(R.drawable.duel)
            Box(Modifier.fillMaxWidth().height(170.dp).clip(CutCornerShape(10.dp))) {
                Painting(R.drawable.cortile,Modifier.matchParentSize().alpha(.64f))
                Canvas(Modifier.matchParentSize()) {
                    if(atlas!=null) costume(atlas,cloak,plumage,a.deathAt==null && accompanying)
                }
            }
            val changed=cloak!=a.cloak || plumage!=a.plumage || name.trim()!=a.noxName || accompanying!=a.bringNox
            EnchantedButton(if(changed)"Salva modifiche" else "Aspetto salvato",{
                send(Action.Customize(name,cloak,plumage,accompanying))
            },Modifier.fillMaxWidth(),ready && name.isNotBlank() && changed)
        }
    }
}
