package it.arcanum

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import it.arcanum.domain.*
import java.time.LocalDate
import kotlinx.coroutines.*

@Composable
internal fun Preferences(
    world: World, store: Store, tick: Long, grant: () -> Unit, send: (Action) -> Unit,
    notify: (String) -> Unit, close: () -> Unit
) {
    val context = LocalContext.current
    val s = world.settings
    val p = world.profile
    val today = LocalDate.now()
    var dialog by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable(p.name) { mutableStateOf(p.name) }
    var start by rememberSaveable { mutableStateOf(today.toString()) }
    var end by rememberSaveable { mutableStateOf(today.plusDays(6).toString()) }
    val scope = rememberCoroutineScope()
    val systemEnabled = remember(tick) { context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true }
    val exact = remember(tick) { Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true }
    fun update(next: Settings) = send(Action.Configure(p.name, p.difficulty, next))
    fun launch(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure { notify("Apri le impostazioni di Android per ARCANUM.") }
    }
    BackHandler { close() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = close) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Indietro") }
            Text("Impostazioni", style = MaterialTheme.typography.headlineSmall)
        }
        LazyColumn(contentPadding = Spacing, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                EditorHeading("Personaggio")
                EditorPane {
                    OutlinedTextField(name, { name = it.take(50) }, label = { Text("Nome") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (name != p.name) Button(onClick = {
                        send(Action.Configure(name, p.difficulty, s))
                    }, enabled = name.isNotBlank()) { Text("Salva nome") }
                    EditorChoice("Difficoltà", p.difficulty, Difficulty.entries, { it.title() }) {
                        send(Action.Configure(p.name, it, s))
                    }
                    EditorHint("Si applica ai nuovi vincoli. Premi invariati. Penalità dal 50% di Adepto al 150% di Hardcore, con Arcimago al 100%.")
                    EditorChoice("Grafica", s.eco, listOf(false, true), { if (it) "Eco" else "Standard" }) {
                        update(s.copy(eco = it))
                    }
                    EditorHint(if (s.eco) "Fondale del Cortile più leggero e meno effetti. I segnali di pericolo restano visibili."
                        else "Fondale dettagliato, luci e particelle. Obiettivo di 30 fotogrammi al secondo.")
                    EditorToggle("Movimento ridotto", s.reducedMotion, "Limita scintille e animazioni di scena.") {
                        update(s.copy(reducedMotion = it))
                    }
                    EditorToggle("Modalità essenziale", s.simple, "Nascondi l’illustrazione e le risorse in Oggi.") {
                        update(s.copy(simple = it))
                    }
                }
            }
            item { AudioPanel() }
            item {
                EditorHeading("Avvisi locali")
                EditorPane {
                    EditorToggle("Promemoria", s.notifications,
                        if (!s.notifications) "Disattivati" else if (!systemEnabled) "Bloccati da Android"
                        else if (s.exact && exact) "Allarmi esatti autorizzati" else "Consegna approssimativa") {
                        update(s.copy(notifications = it))
                        if (it) grant()
                    }
                    if (s.notifications) {
                        if (!systemEnabled && Build.VERSION.SDK_INT >= 33) {
                            TextButton(onClick = grant) { Text("Consenti notifiche") }
                        }
                        EditorRow("Canali e autorizzazioni", "Impostazioni di Android") {
                            launch(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName))
                        }
                        EditorToggle("Allarmi esatti", s.exact, "Solo quando è importante rispettare l’orario.") {
                            update(s.copy(exact = it))
                        }
                        if (s.exact && !exact && Build.VERSION.SDK_INT >= 31) {
                            TextButton(onClick = {
                                launch(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    ("package:" + context.packageName).toUri()))
                            }) { Text("Autorizza allarmi esatti") }
                        }
                        EditorToggle("Fascia di silenzio", s.quietStart != null,
                            "Gli avvisi vengono rinviati alla fine della fascia.") {
                            update(s.copy(quietStart = if (it) 1320 else null, quietEnd = if (it) 480 else null))
                        }
                        s.quietStart?.let { from ->
                            EditorRow("Inizio", from.asTime()) { dialog = "quietStart" }
                            EditorRow("Fine", s.quietEnd?.asTime()) { dialog = "quietEnd" }
                        }
                    }
                }
            }
            item {
                EditorHeading("Sospensioni")
                EditorPane {
                    EditorHint("Sospendi i vincoli durante un’assenza. Le date incluse non danno premi né penalità. I movimenti già registrati restano validi.")
                    EditorRow("Dal", LocalDate.parse(start).dayText("d MMMM yyyy")) { dialog = "start" }
                    EditorRow("Al", LocalDate.parse(end).dayText("d MMMM yyyy")) { dialog = "end" }
                    FilledTonalButton(onClick = { send(Action.Suspend(Pause(start, end))) },
                        enabled = start >= today.toString() && end >= start && Pause(start, end) !in world.pauses) {
                        Text("Sospendi tutti gli impegni")
                    }
                    world.pauses.filter { it.end >= today.toString() }.forEach { pause ->
                        HorizontalDivider()
                        val which = world.tasks.find { it.id == pause.taskId }?.title ?: "Tutti gli impegni"
                        EditorHint(which + " · " + LocalDate.parse(pause.start).dayText() + " – " +
                            LocalDate.parse(pause.end).dayText("d MMMM yyyy"))
                        TextButton(onClick = { send(Action.Resume(pause)) }) { Text("Termina sospensione") }
                    }
                }
            }
            item {
                EditorHeading("Dati locali")
                EditorPane {
                    BackupControls(store, notify)
                    EditorHint("L’archivio rimane sul dispositivo. Disinstallare l’app elimina i dati locali. Conserva una copia separata.")
                    TextButton(onClick = { dialog = "erase" }) {
                        Text("Cancella tutti i dati locali", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item {
                EditorHint("ARCANUM · The Art of Becoming\nVersione 0.3.0 · Risonanza")
                TextButton(onClick = { dialog = "license" }) { Text("Crediti e licenza del carattere") }
            }
        }
    }
    when (dialog) {
        "license" -> {
            val resources = androidx.compose.ui.platform.LocalResources.current
            val license = remember(resources) {
                listOf(R.raw.cinzel_license, R.raw.noto_license).joinToString("\n\n") { id ->
                    resources.openRawResource(id).bufferedReader().use { it.readText() }
                }
            }
            AlertDialog(onDismissRequest = { dialog = "" },
                title = { Text("Crediti") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("Aetherion · Scene, personaggi e illustrazioni generate con OpenAI per ARCANUM.\n")
                        Text("Cinzel e Noto Serif · SIL Open Font License\n")
                        Text(license, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = "" }) { Text("Chiudi") } })
        }
        "start" -> PickDate(LocalDate.parse(start), {
            start = it.toString()
            if (start > end) end = start
            dialog = ""
        }) { dialog = "" }
        "end" -> PickDate(LocalDate.parse(end), { end = it.toString(); dialog = "" }) { dialog = "" }
        "quietStart", "quietEnd" -> {
            val first = dialog == "quietStart"
            EditorDeadlineTime(if (first) s.quietStart else s.quietEnd, {
                val new = if (first) s.copy(quietStart = it) else s.copy(quietEnd = it)
                if (new.quietStart == new.quietEnd) notify("Gli orari devono essere diversi.") else update(new)
                dialog = ""
            }) { dialog = "" }
        }
        "erase" -> EditorConfirm("Cancellare il profilo?",
            "Eliminerai tutte le attività, la cronologia e i progressi. Questa operazione è irreversibile.",
            "Cancella tutto", { dialog = "" }) {
            dialog = ""
            scope.launch {
                try { store.erase(); AudioEngine.get(context).configure(AudioMix()); close(); notify("Archivio locale cancellato") }
                catch (e: Exception) { notify(e.feedback()) }
            }
        }
    }
}

@Composable
private fun BackupControls(store: Store, notify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Uri?>(null) }
    var prompt by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf<World?>(null) }
    var personal by remember { mutableStateOf(true) }
    var payload by remember { mutableStateOf<ByteArray?>(null) }
    fun perform(block: suspend () -> Unit) {
        checking = true
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify(e.feedback())
            } finally {
                checking = false
            }
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val bytes = payload
        payload = null
        if (uri != null && bytes != null) perform {
            withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Destinazione non disponibile.")
                stream.use { it.write(bytes) }
            }
            notify("Copia cifrata salvata")
        } else if (uri != null) notify("Esportazione interrotta. Crea una nuova copia.")
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { source = uri; prompt = true }
    }
    if (checking) LinearProgressIndicator(Modifier.fillMaxWidth())
    OutlinedButton(enabled = !checking, onClick = { source = null; prompt = true },
        modifier = Modifier.fillMaxWidth()) { Text("Esporta copia cifrata") }
    OutlinedButton(enabled = !checking, onClick = { pick.launch(arrayOf("*/*")) },
        modifier = Modifier.fillMaxWidth()) { Text("Ripristina da un file") }
    if (prompt) {
        var password by remember { mutableStateOf("") }
        var confirmation by remember { mutableStateOf("") }
        val uri = source
        val exporting = uri == null
        val options = KeyboardOptions(keyboardType = KeyboardType.Password)
        AlertDialog(
            onDismissRequest = { prompt = false },
            title = { Text(if (exporting) "Proteggi la copia" else "Verifica archivio") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (exporting) "Scegli una password di almeno 8 caratteri. Senza di essa non potrai recuperare il file."
                        else "La password serve a verificare la copia prima di decidere quali dati recuperare.")
                    OutlinedTextField(password, { password = it }, singleLine = true,
                        keyboardOptions = options, visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Password") })
                    if (exporting) OutlinedTextField(confirmation, { confirmation = it }, singleLine = true,
                        keyboardOptions = options, visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Ripeti password") })
                }
            },
            dismissButton = { TextButton(onClick = { prompt = false }) { Text("Annulla") } },
            confirmButton = {
                Button(enabled = password.isNotBlank() && (!exporting || password.length >= 8 && password == confirmation),
                    onClick = {
                        val secret = password
                        prompt = false
                        perform {
                            if (uri == null) {
                                payload = withContext(Dispatchers.IO) { Backup.encode(store.read(), secret) }
                                create.launch("Arcanum-${LocalDate.now()}.arcanum")
                            } else {
                                personal = true
                                verified = withContext(Dispatchers.IO) {
                                    val stream = context.contentResolver.openInputStream(uri)
                                        ?: error("Impossibile leggere la copia.")
                                    stream.use { Backup.read(it, secret) }
                                }
                            }
                        }
                    }) { Text(if (exporting) "Scegli posizione" else "Verifica") }
            }
        )
    }
    verified?.let { imported ->
        AlertDialog(
            onDismissRequest = { verified = null }, title = { Text("Copia verificata") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${imported.profile.name} · ${imported.tasks.size} voci · ${imported.entries.size} movimenti")
                    EditorToggle("Solo agenda", personal) { personal = it }
                    Text(if (personal) "Aggiungi gli impegni mancanti. Conserva le voci locali e la progressione attuale."
                        else "Attenzione. L’intero archivio locale, inclusi profilo e movimenti, verrà sostituito. Le modifiche successive alla copia andranno perse.")
                }
            },
            dismissButton = { TextButton(onClick = { verified = null }) { Text("Annulla") } },
            confirmButton = {
                Button(onClick = {
                    verified = null
                    perform {
                        store.restore(imported, personal)
                        store.dispatch(Action.Reconcile)
                        notify("Ripristino completato")
                    }
                }) { Text(if (personal) "Aggiungi" else "Sostituisci tutto") }
            }
        )
    }
}
