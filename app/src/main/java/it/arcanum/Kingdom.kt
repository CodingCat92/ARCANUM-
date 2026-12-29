package it.arcanum

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import it.arcanum.domain.*
import kotlin.math.*

@Composable
internal fun Kingdom(w:World, scene:String, move:(String)->Unit, send:(Action)->Unit,
    battle:(Boolean)->Unit, navigate:(Tab)->Unit) {
    val audio = rememberAudio()
    val back = { move("map") }
    BackHandler(enabled=scene!="map",onBack=back)
    val a = w.adventure
    when(scene) {
        "story" -> Story(w,send,back,{navigate(Tab.TODAY)}, {move("court")})
        "court" -> Courtyard(w,send,back,battle,navigate)
        "report" -> Report(w,back,{ move("story") },{move("court")},{navigate(Tab.PROFILE)})
        else -> {
            fun travel(place:Place) {
                audio.play(AudioCue.CONFIRM)
                send(Action.Visit(place))
                when(place) {
                    Place.HALL -> move("story")
                    Place.LAB -> navigate(Tab.MAGIC)
                    Place.COURTYARD -> move("court")
                }
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide=maxWidth>maxHeight*1.25f
                val legend: @Composable ()->Unit = {
                    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,Ink.copy(.94f),Ink)))
                        .padding(horizontal=17.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        val msg = when {
                            a.battle!=null -> "La battaglia ti aspetta"
                            a.hasPage && a.pageChoice==null -> "Riporta la pagina a Livia"
                            !a.prologueSeen -> "Incontra Livia nella Sala degli Indici"
                            !w.hasRealCompletion -> "Completa un impegno in Oggi"
                            a.hasPage -> "Il primo nome è tornato sul Registro"
                            a.equipped==null -> "Forgia la tua prima magia"
                            else -> "Spezza il sigillo del Custode"
                        }
                        Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                            Relic(RelicKind.COMPASS,Modifier.size(46.dp))
                            Column(Modifier.weight(1f)) {
                                ArcLabel(if (a.hasPage) "Capitolo I   ·   Epilogo" else "La pagina mancante")
                                Text(msg,color=Parchment,style=MaterialTheme.typography.titleMedium)
                            }
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                            EnchantedButton(if(a.battle==null) "Allenamento" else "Riprendi", {battle(true)}, Modifier.weight(1f))
                            if(a.lastReport!=null) TextButton(onClick={move("report")}) { Text("Ultimo esito") }
                            else TextButton(onClick={travel(Place.COURTYARD)}) { Text("Spedizione") }
                        }
                    }
                }
                if(wide) Row(Modifier.fillMaxSize()) {
                    Atlas(w,Modifier.weight(1f).fillMaxHeight(),::travel)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp)) {
                        Text("Aetherion",fontFamily=Titles,fontSize=24.sp,color=Parchment)
                        legend()
                        Place.entries.forEach { place ->
                            TextButton(onClick={travel(place)}) { Text(place.nameInMap()) }
                        }
                    }
                } else Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().weight(1f)) { Atlas(w,Modifier.fillMaxSize(),::travel) }
                    legend()
                }
            }
        }
    }
}

private fun Place.nameInMap()=when(this) {
    Place.HALL -> "Sala degli Indici"
    Place.LAB -> "Laboratorio"
    Place.COURTYARD -> "Cortile del Quadrante"
}

@Composable
private fun Atlas(w:World, modifier:Modifier, go:(Place)->Unit) {
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var dx by rememberSaveable { mutableFloatStateOf(0f) }
    var dy by rememberSaveable { mutableFloatStateOf(0f) }
    var list by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier.clipToBounds()) {
        val widthPx=constraints.maxWidth.toFloat()
        val heightPx=constraints.maxHeight.toFloat()
        val density=LocalDensity.current
        val gesture=rememberTransformableState { change, pan,_ ->
            zoom=(zoom*change).coerceIn(1f,2.4f)
            val limit=(zoom-1f)/2f
            dx=(dx+pan.x/widthPx).coerceIn(-limit,limit)
            dy=(dy+pan.y/heightPx).coerceIn(-limit,limit)
        }
        Box(Modifier.fillMaxSize().transformable(gesture)) {
            Painting(R.drawable.atlas,Modifier.matchParentSize().graphicsLayer {
                scaleX=zoom;scaleY=zoom;translationX=dx*widthPx;translationY=dy*heightPx
            },Alignment.Center)
            val wide=widthPx/heightPx>1.15f
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Ink.copy(.84f), .18f to Color.Transparent, .79f to Color.Transparent,1f to Ink)))
            Atmosphere(Modifier.matchParentSize(),w.settings.simplifyEffects)
            val active = when {
                w.adventure.battle!=null -> Place.COURTYARD
                !w.adventure.prologueSeen || w.adventure.hasPage -> Place.HALL
                w.hasRealCompletion && w.adventure.equipped==null -> Place.LAB
                else -> Place.COURTYARD
            }
            val ratio = max(widthPx/1024f,heightPx/1536f)
            for (p in Place.entries) {
                val (x,y) = when(p) {
                    Place.HALL -> .51f to .262f
                    Place.LAB -> .223f to .481f
                    Place.COURTYARD -> .724f to .657f
                }
                val xx=((x-.5f)*1024f*ratio/widthPx+.5f).coerceIn(.24f,.72f)
                val yy=((y-.5f)*1536f*ratio/heightPx+.5f).coerceIn(if(wide).29f else .24f,.75f)
                val cx=(.5f+(xx-.5f)*zoom+dx)*widthPx
                val cy=(.5f+(yy-.5f)*zoom+dy)*heightPx
                if(cx !in 0f..widthPx || cy !in 0f..heightPx) continue
                val glyph=when(p) { Place.HALL->RelicKind.WISDOM;Place.LAB->RelicKind.MANA;Place.COURTYARD->RelicKind.SWORDS }
                val border=if (active==p) Sea else Brass
                Column(Modifier.align(Alignment.Center)
                    .offset { IntOffset((cx-widthPx/2).roundToInt(),(cy-heightPx/2).roundToInt()) }
                    .clip(CutCornerShape(8.dp)).clickable(role=Role.Button) { go(p) },
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.size(if (wide) 32.dp else 44.dp).clip(CircleShape).background(Ink.copy(.93f))
                        .border(1.3.dp,border,CircleShape).padding(5.dp)) {
                        Relic(glyph,Modifier.fillMaxSize())
                    }
                    Text(p.nameInMap(),modifier=Modifier.clip(CutCornerShape(6.dp)).background(Ink.copy(.94f))
                        .border(.8.dp,border,CutCornerShape(6.dp)).padding(horizontal=9.dp,vertical=4.dp),
                        fontSize=if(wide) 11.sp else 13.sp,lineHeight=17.sp,color=Parchment,
                        fontWeight=FontWeight.Bold,maxLines=2,textAlign=TextAlign.Center)
                }
            }
        }
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={list=true},modifier=Modifier.background(Ink.copy(.72f),CircleShape)) {
                Icon(Icons.AutoMirrored.Outlined.List,"Elenco luoghi",tint=Parchment)
            }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                ArcLabel("Il Regno")
                Text("Aetherion",fontFamily=Titles,fontWeight=FontWeight.Bold,fontSize=25.sp,lineHeight=30.sp,
                    color=Parchment,style=LocalTextStyle.current.copy(shadow=Shadow(Color.Black,blurRadius=6f)))
            }
            IconButton(onClick={ zoom=if(zoom>1f) 1f else 1.65f; dx=0f;dy=0f },
                modifier=Modifier.background(Ink.copy(.72f),CircleShape)) {
                Icon(if(zoom>1f) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn,
                    if(zoom>1f)"Ripristina mappa" else "Ingrandisci mappa",tint=Parchment)
            }
        }
    }
    if(list) AlertDialog(onDismissRequest={list=false},title={Text("Luoghi di Aetherion")},text={
        Column {
            for(p in Place.entries) TextButton(onClick={list=false;go(p)}) {Text(p.nameInMap())}
        }
    },confirmButton={TextButton(onClick={list=false}){Text("Chiudi")}})
}

@Composable
private fun MapBack(back:()->Unit) {
    Row(Modifier.padding(10.dp).heightIn(min=48.dp).clip(CutCornerShape(8.dp)).background(Ink.copy(.86f))
        .clickable(onClick=back).padding(horizontal=11.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack,null,tint=Brass)
        Text(" Mappa",color=Parchment,fontFamily=Titles)
    }
}

@Composable
private fun Story(w:World,send:(Action)->Unit,back:()->Unit,today:()->Unit,court:()->Unit) {
    val a=w.adventure
    var line by rememberSaveable { mutableIntStateOf(if (a.prologueSeen) 2 else 0) }
    var choice by rememberSaveable { mutableStateOf<PageChoice?>(null) }
    val words=when {
        a.pageChoice==PageChoice.REGISTER -> "Ora chiunque aprirà il Registro potrà leggere il mio nome. E il tuo, sulla riga accanto. Grazie, ${w.profile.name}."
        a.pageChoice==PageChoice.GUARDIAN -> "Hai affidato il mio nome a chi aveva dimenticato il suo. Da stanotte il Custode veglia anche sulle nostre storie."
        a.hasPage -> "Qui c’è scritto Livia. Non ricordavo più il suono del mio nome… Conserverai la pagina nel Registro o la lascerai al Custode?"
        line==0 -> "Guarda. Da ogni libro è sparita la stessa parola. Proprio qui, fra queste due macchie d’inchiostro, c’era il mio nome."
        line==1 -> "Il Custode ha dimenticato chi deve lasciar passare. Solo un gesto nel tuo mondo può ridare luce a questa pagina."
        !w.hasRealCompletion -> "Scegli una cosa che vuoi davvero fare oggi. Quando l’avrai fatta, segnala nel Registro. Il primo tratto d’inchiostro riaprirà il Cortile."
        else -> "Vedi come brilla la prima riga? Il varco è aperto. Cerca il quadrante, spezza il sigillo del Custode e riportami la pagina."
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide=maxWidth>maxHeight
        val art: @Composable (Modifier)->Unit={ mod ->
            Box(mod) {
                Painting(R.drawable.livia,Modifier.matchParentSize(),BiasAlignment(0f,-.5f))
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color.Transparent, .43f to Color.Transparent,.78f to Ink.copy(.97f),1f to Ink)))
                Atmosphere(Modifier.matchParentSize(),w.settings.simplifyEffects)
            }
        }
        art(if (wide) Modifier.fillMaxHeight().fillMaxWidth(.43f) else Modifier.fillMaxSize())
        Column(Modifier.align(if(wide) Alignment.CenterEnd else Alignment.BottomCenter)
            .fillMaxWidth(if(wide).57f else 1f).fillMaxHeight(if(wide)1f else .54f)
            .verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if(!wide) Spacer(Modifier.height(20.dp))
            ArcLabel("Sala degli Indici     ·     ${if(a.hasPage) "Epilogo" else "I"}")
            Text("Livia",color=Parchment,fontFamily=Titles,fontSize=31.sp,lineHeight=35.sp)
            Crossfade(words,animationSpec=tween(if(w.settings.simplifyEffects)0 else 340),label="Dialogo") {
                Text("«$it»",fontFamily=MaterialTheme.typography.titleLarge.fontFamily,fontSize=18.sp,lineHeight=26.sp,
                    color=Color(0xFFFFF0D8),style=LocalTextStyle.current.copy(shadow=Shadow(Color.Black,blurRadius=8f)))
            }
            Ornament()
            when {
                a.pageChoice!=null -> EnchantedButton("Torna al Regno",back,Modifier.fillMaxWidth())
                a.hasPage -> {
                    EnchantedButton("Conserva nel Registro",{choice=PageChoice.REGISTER},Modifier.fillMaxWidth())
                    OutlinedButton(onClick={choice=PageChoice.GUARDIAN},Modifier.fillMaxWidth()) { Text("Affida al Custode") }
                }
                line<2 -> {
                    EnchantedButton("Continua",{line++},Modifier.fillMaxWidth())
                    TextButton(onClick={ send(Action.Prologue(true));back() }){ Text("Salta il prologo") }
                }
                else -> {
                    EnchantedButton(if(w.hasRealCompletion)"Verso il Cortile" else "Apri Oggi",{
                        send(Action.Prologue())
                        if(w.hasRealCompletion) court() else today()
                    },Modifier.fillMaxWidth())
                    TextButton(onClick={line=0}) {Text("Rileggi il prologo")}
                }
            }
        }
        MapBack(back)
    }
    choice?.let { selected ->
        AlertDialog(onDismissRequest={choice=null},title={Text("Il destino della pagina")},text={
            Text((if(selected==PageChoice.REGISTER)"Il nome resterà nel Registro." else "Il Custode proteggerà il nome.")+
                " Questa scelta conclude il capitolo ed è definitiva.")
        },confirmButton={TextButton(onClick={send(Action.ChoosePage(selected));choice=null}) {Text("Conferma scelta")}},
            dismissButton={TextButton(onClick={choice=null}) {Text("Ci ripenso")}})
    }
}

@Composable
private fun Courtyard(w:World,send:(Action)->Unit,back:()->Unit,battle:(Boolean)->Unit,navigate:(Tab)->Unit) {
    val a=w.adventure
    val p=w.profile
    val eligible=w.hasRealCompletion
    val factor=when(p.difficulty){ Difficulty.ADEPT->.5; Difficulty.MAGISTER->.75; Difficulty.ARCHMAGE->1.0; Difficulty.HARDCORE->1.5 }
    fun risk(boss:Boolean):String {
        val xp=min(100+20*(Engine.level(p.xp)-1),(p.xp*(if(boss)3.0 else 1.0)*factor/100).toInt())
        val coins=(p.gold*(if(boss)15.0 else 5.0)*factor/100).toInt()
        val corrosion=((if(boss)10 else 3)*factor).display()
        val wear=((if(boss)30 else 10)*factor).roundToInt()
        return "−$xp XP  ·  −$coins oro  ·  +$corrosion corruzione\n−$wear durabilità  ·  ${w.lossRisk(boss).display()}% di perdita"
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(223.dp)) {
            Painting(R.drawable.court_scene,Modifier.matchParentSize(),Alignment.Center)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Transparent,Ink))))
            Atmosphere(Modifier.matchParentSize(),w.settings.simplifyEffects)
            MapBack(back)
            Text("Cortile del Quadrante",color=Parchment,fontFamily=Titles,fontSize=25.sp,lineHeight=30.sp,
                modifier=Modifier.align(Alignment.BottomCenter).padding(10.dp))
        }
        Column(Modifier.padding(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(a.battle!=null) {
                EnchantedButton("Riprendi lo scontro",{battle(false)},Modifier.fillMaxWidth())
                EditorHint("L’equipaggiamento resta bloccato fino alla fine dello scontro.")
            } else {
                Frame {
                    ArcLabel("Prova libera")
                    Text("Tocca il suolo per muoverti. Evita la traiettoria o para quando il segnale si chiude. La clessidra ferma il tempo.")
                    EditorHint("Magia e pozioni in prestito. Nessuna perdita, nessun premio.")
                    EnchantedButton("Allenamento",{battle(true)},Modifier.fillMaxWidth())
                }
                SectionTitle("Spedizione",p.difficulty.title())
                if(!eligible) {
                    EditorHint("Completa un’attività reale o un’abitudine per riaccendere il Registro e aprire la spedizione.")
                    EnchantedButton("Apri Oggi",{navigate(Tab.TODAY)},Modifier.fillMaxWidth())
                } else {
                    Frame {
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Relic(RelicKind.WAND,Modifier.size(46.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${a.hp}/${p.maxHp} HP  ·  ${p.mana} MP",color=Parchment)
                                Text(a.equippedName?:"Nessun incantesimo",color=Sea)
                                EditorHint("${a.healingPotions} cure · ${a.manaPotions} pozioni di mana")
                            }
                            TextButton(onClick={navigate(Tab.MAGIC)}) {Text("Magia")}
                        }
                        if(a.equipped!=null && (a.equipped!!.q>p.budget || (!a.serviceWand && (a.wandLost || a.wandDurability==0))))
                            EditorHint("Non puoi lanciare la magia. Controlla la bacchetta e la Creatività.")
                        if(a.deathAt==null) {
                            EditorToggle("Porta ${a.noxName}",a.bringNox,"${a.noxHp.display()} HP · A zero il gufo muore. La scelta vale per la spedizione.") {
                                send(Action.Customize(a.noxName,a.cloak,a.plumage,it))
                            }
                        }
                        TextButton(onClick={navigate(Tab.PROFILE)}) {Text("Equipaggiamento e protezioni")}
                    }
                    Frame {
                        ArcLabel("Rischio in caso di sconfitta")
                        Text("I   Raschiatore",color=Parchment)
                        EditorHint(risk(false))
                        Text("II   Custode d’Ossidiana",color=Parchment)
                        EditorHint(risk(true))
                        EditorHint(if(a.ward)"Protezione attiva. Si consuma alla prima sconfitta."
                            else "Perdita riferita alla bacchetta. Conta solo l’ondata in cui cadi. Le ferite e i consumi restano anche se ti ritiri.")
                        Text("Margine di battaglia · ${w.battleXpAvailable(System.currentTimeMillis())} XP",
                            color=Sea,style=MaterialTheme.typography.labelLarge)
                        if(a.hp==0) EnchantedButton("Riposa in Accademia",{send(Action.Rest)},Modifier.fillMaxWidth())
                        else EnchantedButton("Accetta e combatti",{battle(false)},Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun Report(w:World,back:()->Unit,story:()->Unit,court:()->Unit,profile:()->Unit) {
    val result=w.adventure.lastReport
    if(result==null) {LaunchedEffect(Unit){back()};return}
    val won=result.outcome==Outcome.VICTORY
    val sound = rememberAudio()
    var announced by rememberSaveable(result.id) { mutableStateOf(false) }
    LaunchedEffect(result.id) {
        if(won && !announced && System.currentTimeMillis() - result.at in 0..5000L) {
            announced = true
            sound.play(AudioCue.VICTORY)
        }
    }
    val lost=result.outcome==Outcome.DEFEAT
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(265.dp)) {
            Painting(if(won) R.drawable.aetherion else R.drawable.court_scene,Modifier.matchParentSize(),Alignment.CenterEnd)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Ink))))
            Atmosphere(Modifier.matchParentSize(),w.settings.simplifyEffects)
            MapBack(back)
            Relic(if(won) RelicKind.CHEST else if(lost) RelicKind.KNIGHT else RelicKind.COMPASS,
                Modifier.align(Alignment.BottomCenter).size(128.dp))
        }
        Column(Modifier.fillMaxWidth().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            ArcLabel(if(result.training) "Allenamento" else "Spedizione    ·    Ondata ${result.wave}")
            Text(if(won)"Vittoria" else if(lost)"Sconfitta" else "Ritirata",fontFamily=Titles,fontSize=31.sp,color=Parchment)
            Ornament()
            when {
                result.training -> Text("Prova conclusa. Le risorse, la salute e il Registro sono rimasti intatti.")
                won -> {
                    Text("+${result.xp} XP   ·   +${result.gold} oro   ·   +${result.essence} essenza",color=Sea)
                    if(result.firstVictory) Text("La Pagina del Primo Nome si è staccata dal sigillo. Riconosci la grafia di Livia.")
                    EnchantedButton("Torna da Livia",story,Modifier.fillMaxWidth())
                }
                lost -> {
                    Text("${result.xp} XP   ·   ${result.gold} oro   ·   +${result.corruption.display()} corruzione")
                    Text(if(result.lostWand)"Bacchetta perduta. Completa un nuovo impegno per riceverne una di servizio."
                    else "Bacchetta · −${result.durabilityLost} durabilità")
                    EnchantedButton("Recupera nel Profilo",profile,Modifier.fillMaxWidth())
                }
                else -> Text("Conservi le ferite e i consumi. Nessun bottino.")
            }
            if (!result.training && w.adventure.deathAt!=null) Text("${w.adventure.noxName} è caduto.",color=MaterialTheme.colorScheme.error)
            TextButton(onClick=court){Text("Torna al Cortile")}
        }
    }
}
