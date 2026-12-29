package it.arcanum

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import kotlinx.coroutines.*

/** Deliberately memory-only. Neither the device credential nor the draft goes into a Bundle. */
internal class OracleModel : ViewModel() {
    var request by mutableStateOf("")
    var selected by mutableStateOf(emptySet<String>())
    var session by mutableStateOf<PlanSession?>(null)
    var answer by mutableStateOf("")
    var preview by mutableStateOf<PlanPreview?>(null)
    var connected by mutableStateOf(false)
    var pending by mutableStateOf(false)
    var server by mutableStateOf("")
    var token by mutableStateOf("")
    var message by mutableStateOf("")
    var consent by mutableStateOf(false)
    var busy by mutableStateOf(false)

    fun reset() {
        session = null
        answer = ""
        preview = null
        consent = false
        pending = false
        message = ""
    }

    fun clear() {
        reset()
        selected = emptySet()
        request = ""
        connected = false
        server = ""
        token = ""
    }
}

@Composable
internal fun OracleScreen(
    world: World, store: Store, incoming: String?, consume: () -> Unit,
    close: () -> Unit, requestAlerts: () -> Unit
) {
    val model: OracleModel = viewModel()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var confirmExit by remember { mutableStateOf(false) }
    val session = model.session
    val preview = model.preview
    fun leave() {
        if (model.busy) return
        if (session != null) confirmExit = true
        else { model.clear(); close() }
    }
    BackHandler { leave() }
    if (confirmExit) AlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text("Chiudere la richiesta?") },
        text = { Text(if (model.pending) "La condivisione resterà sul server fino alla scadenza. Puoi tornare indietro e revocarla ora."
            else "La proposta in corso verrà scartata. L’agenda resterà invariata.") },
        confirmButton = { TextButton(onClick = { model.clear(); close() }) { Text("Chiudi richiesta") } },
        dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Torna indietro") } }
    )
    fun perform(block: suspend () -> Unit) {
        if (model.busy) return
        focus.clearFocus()
        model.busy = true
        model.message = ""
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { model.message = e.feedback() }
            finally { model.busy = false }
        }
    }
    fun verify(text: String) {
        val active = session ?: error("Prepara prima una richiesta.")
        require(!model.pending) { "Recupera il piano dal GPT o revoca prima la condivisione." }
        model.consent = false
        model.preview = active.preview(world,text,System.currentTimeMillis())
    }
    LaunchedEffect(incoming) {
        if (incoming != null) {
            when {
                session == null -> model.message = "Nessuna richiesta attiva. Preparane una e inviala a ChatGPT da qui."
                model.busy || preview != null -> model.message = "Concludi la verifica in corso prima di ricevere un’altra proposta."
                incoming.toByteArray().size > 16_000 -> model.message = "Risposta troppo lunga. Chiedi un piano più breve."
                else -> {
                    model.answer = incoming
                    model.message = "Risposta ricevuta. Verifica prima di applicare."
                }
            }
            consume()
        }
    }
    LaunchedEffect(session, preview) { scroll.scrollTo(0) }
    Surface(Modifier.fillMaxSize(), color = Ink, contentColor = Parchment) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::leave, enabled = !model.busy) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Indietro", tint = Brass)
            }
            Text("Oracolo", fontFamily = Titles, color = Parchment, fontSize = 23.sp, modifier = Modifier.weight(1f))
            ArcLabel("ChatGPT", Modifier.padding(end = 14.dp))
        }
        if (model.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (model.message.isNotBlank()) {
            Text(model.message, color = Sea, modifier = Modifier.fillMaxWidth().background(Color(0xFF132D36))
                .padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = 70.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.fillMaxWidth().height(if (session == null) 158.dp else 110.dp)) {
                Painting(R.drawable.livia,Modifier.matchParentSize(),androidx.compose.ui.BiasAlignment(0f,-.5f))
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                    Ink.copy(.12f),Ink.copy(.12f),Ink.copy(.92f)))))
                Text(when {
                    preview != null -> "Controlla il piano"
                    session != null -> "La tua richiesta"
                    else -> "Pianifica con ChatGPT"
                }, fontFamily = Titles, fontSize = 22.sp, color = Parchment,
                    modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 17.dp, vertical = 7.dp))
            }
            val inset = Modifier.padding(horizontal = 16.dp)
            if (session == null) {
                Frame(inset) {
                    EditorHint("Scrivi cosa vorresti fare. Per modificare impegni esistenti, scegli le voci da includere.")
                    OutlinedTextField(model.request,{ model.request = it.take(1600) },
                        label={ Text("La tua richiesta") }, minLines=3,maxLines=6,
                        placeholder={ Text("Organizza tre sessioni di studio e sposta la lezione a venerdì.") },
                        modifier=Modifier.fillMaxWidth().semantics { contentDescription = "Richiesta a ChatGPT" })
                    if (world.tasks.any { !it.archived }) OracleSelection(world,model)
                    EditorHint("Invierai la richiesta e, per le voci selezionate, titolo, orari, fuso, vincoli, priorità, avvisi, obiettivi ed eccezioni recenti. Note, checklist e dati di gioco restano sul telefono.")
                    EnchantedButton("Prepara richiesta", {
                        perform { model.session = PlanSession.open(world,model.selected,model.request,System.currentTimeMillis()) }
                    },Modifier.fillMaxWidth(),!model.busy && model.request.isNotBlank())
                    EditorHint("Potrai leggere il contenuto prima di condividerlo.")
                }
            } else if (preview == null) {
                var expanded by remember(session) { mutableStateOf(false) }
                Frame(inset) {
                    Text(model.request, color=Parchment, style=MaterialTheme.typography.titleLarge)
                    EditorRow("Dati da condividere", "${session.selection.size} impegni · Richiesta valida 30 minuti", expanded, RelicKind.BOOK) {
                        expanded = !expanded
                    }
                    if (expanded) SelectionContainer { Text(session.prompt, fontSize=13.sp) }
                    EditorHint("Copia e incolla in ChatGPT oppure scegli ChatGPT dal menu Condividi. Poi torna qui e incolla la risposta JSON. Puoi anche condividerla con ARCANUM come testo.")
                    EnchantedButton("Condividi richiesta", {
                        perform {
                            val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, session.prompt)
                            context.startActivity(Intent.createChooser(share,"Invia la richiesta a ChatGPT"))
                        }
                    },Modifier.fillMaxWidth(), !model.busy)
                    OutlinedButton(onClick = {
                        perform {
                            val data = ClipData.newPlainText("Richiesta ARCANUM",session.prompt)
                            if (android.os.Build.VERSION.SDK_INT >= 33) {
                                data.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
                            }
                            checkNotNull(context.getSystemService(ClipboardManager::class.java)).setPrimaryClip(data)
                            model.message = "Richiesta copiata. Incollala in ChatGPT."
                        }
                    },modifier=Modifier.fillMaxWidth(),enabled=!model.busy) { Text("Copia richiesta") }
                }
                Frame(inset) {
                    ArcLabel("Risposta")
                    OutlinedTextField(model.answer, { model.answer = it.take(16_001) },
                        label = { Text("Risposta JSON di ChatGPT") }, maxLines = 5, minLines = 2,
                        modifier = Modifier.fillMaxWidth())
                    EnchantedButton("Verifica proposta", { perform { verify(model.answer) } },
                        Modifier.fillMaxWidth(), !model.busy && model.answer.isNotBlank())
                }
                Frame(inset) {
                    EditorRow("Collegamento diretto", "GPT personale o assistente via API", model.connected, RelicKind.ORRERY) {
                        model.connected = !model.connected
                    }
                    if (model.connected) Connection(model,session,::perform,::verify)
                }
                TextButton(onClick = { model.reset() },enabled = !model.pending && !model.busy,modifier=inset) {
                    Text("Modifica richiesta")
                }
            } else {
                preview.lines.forEach { line -> Frame(inset) { PlanItem(line) } }
                Frame(inset) {
                    EditorHint("Il piano sarà salvato in una sola operazione. Controlla eventuali sovrapposizioni e la modifica delle serie.")
                    if (preview.requiresConsent) EditorToggle("Accetto i vincoli",model.consent,
                        "Ho controllato gli orari e le conseguenze per ogni scadenza.") { model.consent = it }
                    EnchantedButton("Applica modifiche", {
                        perform {
                            store.applyPlan(preview, model.consent)
                            val alert = world.settings.notifications && preview.lines.any { it.task.reminders.isNotEmpty() }
                            val count = preview.lines.size
                            model.reset()
                            model.selected = emptySet()
                            model.request = ""
                            model.message = if (count == 1) "Modifica salvata nell’agenda." else "$count modifiche salvate nell’agenda."
                            if (alert) requestAlerts()
                        }
                    }, Modifier.fillMaxWidth(), !model.busy && (!preview.requiresConsent || model.consent))
                    TextButton(onClick={ model.preview = null; model.consent = false; model.message = "" },enabled=!model.busy) {
                        Text("Torna alla richiesta")
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun OracleSelection(world: World, model: OracleModel) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    EditorRow("Impegni da condividere", "${model.selected.size} selezionati su 30", expanded, RelicKind.CALENDAR) {
        expanded = !expanded
    }
    if (!expanded) return
    OutlinedTextField(query,{ query = it; page = 0 }, singleLine=true, label={ Text("Cerca per titolo") })
    val options = remember(world.tasks,query) {
        world.tasks.filter { !it.archived && it.title.contains(query.trim(),ignoreCase=true) }.sortedBy { it.date }
    }
    options.drop(page*8).take(8).forEach { task ->
        EditorToggle(task.title,task.id in model.selected,"${task.kind.label} · ${task.scheduleText()}") {
            if (!it) model.selected -= task.id
            else if (model.selected.size < 30) model.selected += task.id
        }
    }
    if(options.isEmpty()) EditorHint("Nessuna voce corrispondente.")
    Row {
        if(page>0) TextButton(onClick={page--}) { Text("Precedenti") }
        if(options.size>(page+1)*8) TextButton(onClick={page++}) { Text("Successivi") }
    }
}

@Composable
private fun Connection(model: OracleModel, session: PlanSession,
    perform: (suspend () -> Unit) -> Unit, verify: (String) -> Unit) {
    EditorHint("Facoltativo. Richiede il tuo servizio ARCANUM in HTTPS. Il token dispositivo rimane in memoria finché usi l’Oracolo. Non inserire una chiave OpenAI.")
    OutlinedTextField(model.server, { model.server = it.trim().take(400) }, enabled = !model.pending && !model.busy,
        label={ Text("Indirizzo HTTPS del servizio") },singleLine=true,modifier=Modifier.fillMaxWidth())
    OutlinedTextField(model.token,{ model.token = it.trim().take(256) },enabled= !model.pending && !model.busy,
        label={ Text("Token dispositivo") },singleLine=true,visualTransformation=PasswordVisualTransformation(),
        modifier=Modifier.fillMaxWidth())
    val ready = model.server.isNotBlank() && model.token.isNotBlank() && !model.busy
    fun client() = PlannerClient(model.server,model.token)
    if (!model.pending) {
        EditorHint("L’assistente invia i dati selezionati a OpenAI tramite il servizio. Possono esserci costi API.")
        EnchantedButton("Chiedi all’assistente", {
            perform {
                require(System.currentTimeMillis() < session.expires) { "Sessione scaduta. Prepara una nuova richiesta." }
                model.answer = client().ask(session.id,session.prompt)
                verify(model.answer)
            }
        },Modifier.fillMaxWidth(),ready)
        EditorHint("Con un GPT configurato, condividi la selezione sul servizio per 30 minuti, poi chiedi al GPT di consultarla e proporre un piano.")
        OutlinedButton(onClick={
            perform {
                require(System.currentTimeMillis() < session.expires) { "Sessione scaduta. Prepara una nuova richiesta." }
                client().share(session.id,session.prompt)
                model.pending = true
                model.message = "Condivisione attiva. Apri il tuo GPT e chiedi il piano."
            }
        },enabled=ready) { Text("Condividi con il mio GPT") }
    } else {
        EnchantedButton("Recupera proposta", {
            perform {
                val client = client()
                val plan = client.fetch(session.id)
                if (plan == null) model.message = "Il GPT non ha ancora depositato una proposta."
                else {
                    model.answer = plan
                    client.revoke(session.id)
                    model.pending = false
                    verify(plan)
                }
            }
        },Modifier.fillMaxWidth(),ready)
        TextButton(onClick={
            perform {
                client().revoke(session.id)
                model.pending = false
                model.message = "Condivisione revocata sul servizio."
            }
        },enabled=ready) { Text("Revoca condivisione") }
    }
}

@Composable
private fun PlanItem(line: PlanLine) {
    val task = line.task
    val old = line.old
    val move = line.action as? Action.Move
    ArcLabel(when {
        move != null -> "Sposta un’occorrenza"
        old == null -> "Crea · ${task.kind.label}"
        old.repeat != Repeat.NONE -> "Modifica l’intera serie"
        else -> "Modifica · ${task.kind.label}"
    })
    fun Task.description() = buildList {
        add(scheduleText() + " · " + zone)
        if (kind == Kind.EVENT) add("$duration min")
        if (kind == Kind.HABIT) add("Obiettivo $goal $unit")
        add("Priorità $priority" + if (project.isNotBlank()) " · Progetto $project" else "")
        if (reminders.isNotEmpty()) add("Avvisi · " + reminders.joinToString { reminderLabel(it) })
        add(if(binding) "Vincolante · ${graceText()}" else "Facoltativo")
    }.joinToString("\n")
    if (old != null && move == null) EditorHint("Prima · ${old.title}\n${old.description()}")
    Text(task.title, color = Parchment, style=MaterialTheme.typography.titleLarge)
    if (move != null) {
        Text("Da ${line.fromDate} a ${move.date} · ${task.time?.asTime() ?: "senza ora"} · ${task.zone}", color = Parchment)
    } else Text(task.description(), color = Parchment)
    if (task.binding) {
        val deadline = if (move != null) task.deadlineLabel(move.date) else task.copy(bindingSince=null).deadlineLabel()
        if (task.kind == Kind.EVENT) EditorHint("Fa fede l’inizio dell’appuntamento. Nessun premio.")
        if (move != null || task.repeat == Repeat.NONE) deadline?.let { Text("Completa entro $it",color = Brass) }
        if (move == null && task.repeat != Repeat.NONE) EditorHint("L’impegno si ripete a partire dalla conferma. Valgono l’orario e la grazia indicati.")
        Text("Penalità per ogni scadenza mancata", color=Brass)
        Text(entrySummary(Engine.penalty(task)),color=MaterialTheme.colorScheme.error)
    }
}
