package it.arcanum

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import it.arcanum.domain.*
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    private val open = MutableStateFlow<Key?>(null)
    private val shared = MutableStateFlow<String?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) accept(intent)
        setContent {
            val request by open.collectAsStateWithLifecycle()
            val incoming by shared.collectAsStateWithLifecycle()
            ArcanumTheme {
                Home(request, incoming, { shared.value = null }) { open.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        accept(intent)
    }

    private fun accept(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND) {
            shared.value = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.take(16_001)
            return
        }
        val id = intent.getStringExtra("taskId") ?: return
        val date = intent.getStringExtra("date") ?: return
        if (date.isEmpty() || runCatching { LocalDate.parse(date) }.isSuccess) open.value = Key(id, date)
    }
}

private val palette = darkColorScheme(
    background = Color(0xFF090F1B), onBackground = Color(0xFFF4EDDF),
    surface = Color(0xFF131F30), onSurface = Color(0xFFF4EDDF),
    surfaceVariant = Color(0xFF222C42), onSurfaceVariant = Color(0xFFBCC7D9),
    surfaceContainer = Color(0xFF1B2437), surfaceContainerHigh = Color(0xFF222C42),
    surfaceContainerHighest = Color(0xFF2C374F), surfaceContainerLow = Color(0xFF151C2B),
    primary = Color(0xFFEAC486), onPrimary = Color(0xFF281D09),
    primaryContainer = Color(0xFF55452C), onPrimaryContainer = Color(0xFFFFE6B7),
    secondary = Color(0xFF8CDBCC), onSecondary = Color(0xFF05231F),
    secondaryContainer = Color(0xFF283A46), onSecondaryContainer = Color(0xFFACE8DB),
    tertiary = Color(0xFFC6ABED), outline = Color(0xFF8793AA), outlineVariant = Color(0xFF394357),
    error = Color(0xFFFFAAA4), inverseSurface = Color(0xFFE7DBC2), inverseOnSurface = Color(0xFF090F1B),
    inversePrimary = Color(0xFF504019)
)
@Composable
internal fun ArcanumTheme(content: @Composable () -> Unit) {
    val serif = FontFamily(Font(R.font.noto_serif))
    val standard = Typography()
    MaterialTheme(
        colorScheme = palette,
        typography = standard.copy(
            headlineLarge = standard.headlineLarge.copy(fontFamily = Titles),
            headlineMedium = standard.headlineMedium.copy(fontFamily = Titles),
            headlineSmall = standard.headlineSmall.copy(fontFamily = serif),
            titleLarge = standard.titleLarge.copy(fontFamily = serif)
        ),
        content = content
    )
}

internal fun Throwable.feedback() = if (this is IllegalArgumentException || this is IllegalStateException) {
    message?.takeIf { it.length in 1..160 } ?: "Controlla i valori inseriti."
} else "Operazione non riuscita. Controlla lo spazio disponibile e riprova."

class ArcanumModel(app: Application) : AndroidViewModel(app) {
    val store = Store.get(app)
    val loadFailed = MutableStateFlow(false)
    val notices = MutableSharedFlow<Pair<String, Key?>>(extraBufferCapacity = 8)
    fun send(action: Action, after: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                var alreadyDone = false
                var supplyCount = 0
                val next = store.dispatchIf(action) { before ->
                    supplyCount = before.adventure.supplyCount
                    alreadyDone = action is Action.Complete && before.progressOf(action.key).status == Status.DONE
                    !alreadyDone
                }
                loadFailed.value = false
                after?.invoke()
                when (action) {
                    is Action.Complete -> if (!alreadyDone && next.progressOf(action.key).status == Status.DONE) {
                        val receiptId = next.progressOf(action.key).receiptId
                        val entry = next.entries.lastOrNull { it.id == receiptId &&
                            (it.type == EntryType.REWARD || it.type == EntryType.RESTORE) &&
                            next.entries.none { reverse -> reverse.type == EntryType.UNDO && reverse.reference == it.id }
                        }
                        val reward = entry?.let { "+${it.xp} XP · +${it.gold} oro · +${it.essence} essenza" }
                        val supplies = next.adventure.supplyCount > supplyCount
                        val task = next.tasks.firstOrNull { it.id == action.key.taskId }
                        val title = when {
                            task?.kind == Kind.EVENT -> "Appuntamento completato"
                            supplies -> "Scorte del giorno"
                            task?.kind == Kind.HABIT -> "Rituale completato"
                            else -> "Attività completata"
                        }
                        val progress = next.progressOf(action.key)
                        val canUndo = task == null || !task.binding || (!progress.late &&
                            (Engine.cutoff(task, progress.movedTo ?: action.key.date) ?: Long.MAX_VALUE) >= System.currentTimeMillis())
                        notices.emit((if (reward == null) title else "$title\n$reward") to action.key.takeIf { canUndo })
                    }
                    is Action.Undo -> notices.emit("Completamento annullato" to null)
                    is Action.Delete -> notices.emit("Voce eliminata" to null)
                    else -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loadFailed.value = store.state.value == null
                notices.emit(e.feedback() to null)
            }
        }
    }
}


@Composable
private fun Home(request: Key?, incoming: String?, consumeText: () -> Unit, consumed: () -> Unit) {
    val model: ArcanumModel = viewModel()
    val store = model.store
    val oracleState: OracleModel = viewModel()
    val current by store.state.collectAsStateWithLifecycle()
    val failed by model.loadFailed.collectAsStateWithLifecycle()
    val warning by store.schedulingFailed.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val owner = LocalLifecycleOwner.current
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = { scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(it) } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (!allowed) notify("Avvisi non autorizzati. Le scadenze restano in Agenda.")
        tick = System.currentTimeMillis()
        model.send(Action.Reconcile)
    }
    fun requestAlerts() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                tick = System.currentTimeMillis()
                model.send(Action.Reconcile)
                delay(60_000L - tick % 60_000L)
            }
        }
    }
    LaunchedEffect(model) {
        model.notices.collectLatest { (message, key) ->
            snack.currentSnackbarData?.dismiss()
            val result = snack.showSnackbar(message, if (key == null) null else "Annulla", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed && key != null) model.send(Action.Undo(key))
        }
    }

    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var oracle by rememberSaveable { mutableStateOf(false) }
    var inCombat by rememberSaveable { mutableStateOf(false) }
    var destination by rememberSaveable { mutableStateOf("map") }
    // Clear session data if we leave through a notification instead of the back button.
    LaunchedEffect(oracle) { if (!oracle) oracleState.clear() }
    val screenStates = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    fun navigate(next: Tab) {
        snack.currentSnackbarData?.dismiss()
        tab = next
        if (next == Tab.KINGDOM) destination = "map"
    }
    fun visit(where: String) {
        navigate(Tab.KINGDOM)
        destination = where
    }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    fun show(key: Key) { detail = Json.encodeToString(key) }
    fun edit(task: Task) { editing = Json { encodeDefaults = true }.encodeToString(task) }
    fun closeScreens() {
        detail = null
        editing = null
        settings = false
    }
    LaunchedEffect(request, current != null) {
        val target = request ?: return@LaunchedEffect
        val snapshot = current ?: return@LaunchedEffect
        if (snapshot.tasks.any { it.id == target.taskId && (target.date.isNotEmpty() || it.date.isEmpty()) }) {
            if (editing == null) {
                settings = false
                oracle = false
                inCombat = false
                show(target)
            } else notify("Termina la modifica per consultare i promemoria.")
        }
        consumed()
    }

    LaunchedEffect(incoming, current != null, inCombat, editing, detail, settings) {
        if (incoming != null && current != null && !inCombat && editing == null && detail == null && !settings) {
            oracle = true
        }
    }
    AudioHost(when {
        current == null || settings -> AudioScene.SILENT
        inCombat -> AudioScene.BATTLE
        editing != null || detail != null || oracle -> AudioScene.AGENDA
        tab == Tab.KINGDOM && destination == "story" -> AudioScene.STORY
        tab == Tab.KINGDOM -> AudioScene.KINGDOM
        tab == Tab.PROFILE -> AudioScene.PROFILE
        tab == Tab.MAGIC -> AudioScene.LAB
        else -> AudioScene.AGENDA
    })
    Surface(Modifier.fillMaxSize(), color = palette.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val world = current
            if (world == null) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (failed) {
                        Text("Impossibile aprire l’archivio locale")
                        Button(onClick = { model.send(Action.Reconcile) }) { Text("Riprova") }
                    } else CircularProgressIndicator()
                }
            } else {
                val today = LocalDate.now()
                val plain = world.settings.simple
                val initial = remember(editing) { editing?.let { Json.decodeFromString<Task>(it) } }
                val selected = remember(detail) { detail?.let { Json.decodeFromString<Key>(it) } }
                val onAction: (Action) -> Unit = { model.send(it) }
                fun create(kind: Kind) {
                    val whenDate = if (tab == Tab.CALENDAR) day else today.toString()
                    edit(Task(
                        date = whenDate, kind = kind, difficulty = world.profile.difficulty,
                        time = if (kind == Kind.EVENT) 9 * 60 else null,
                        duration = if (kind == Kind.EVENT) 60 else 0,
                        repeat = if (kind == Kind.HABIT) Repeat.DAILY else Repeat.NONE
                    ))
                }
                fun battle(training: Boolean) {
                    if (world.adventure.battle != null) {
                        inCombat = true
                    } else {
                        model.send(Action.StartExpedition(training)) {
                            inCombat = true
                        }
                    }
                }
                BackHandler(enabled = tab != Tab.TODAY) { navigate(Tab.TODAY) }
                when {
                    inCombat && world.adventure.battle != null -> CombatScreen(world, onAction) {
                        inCombat = false
                        visit("map")
                    }
                    inCombat -> LaunchedEffect(world.adventure.battle) {
                        if (store.state.value?.adventure?.battle == null) {
                            inCombat = false
                            visit(if (world.adventure.lastReport == null) "map" else "report")
                        }
                    }
                    initial != null -> TaskEditor(world, initial, { task ->
                        model.send(Action.Save(task)) {
                            if (world.settings.notifications && task.reminders.isNotEmpty()) requestAlerts()
                            closeScreens()
                            if (tab == Tab.CALENDAR && task.date.isNotEmpty()) day = task.date
                            if (task.date.isNotEmpty() && task.date != today.toString() && tab != Tab.CALENDAR) {
                                notify("Salvata in Agenda · " + LocalDate.parse(task.date).dayText())
                            }
                        }
                    }, { editing = null })
                    selected != null && world.tasks.any { it.id == selected.taskId } ->
                        TaskDetails(world, selected, onAction, ::edit) { detail = null }
                    oracle -> OracleScreen(world, store, incoming, consumeText, { oracle = false }, ::requestAlerts)
                    settings -> Preferences(world, store, tick, ::requestAlerts, onAction, notify, ::closeScreens)
                    else -> {
                        Scaffold(
                            containerColor = palette.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = { ArcNavigation(tab, ::navigate) },
                            floatingActionButton = {
                                if (tab == Tab.CALENDAR || tab == Tab.HABITS || (tab == Tab.TODAY && plain))
                                    FloatingActionButton(
                                        onClick = { create(if (tab == Tab.HABITS) Kind.HABIT else Kind.TASK) },
                                        containerColor = palette.primary, contentColor = palette.onPrimary,
                                        shape = androidx.compose.foundation.shape.CutCornerShape(13.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, if (tab == Tab.HABITS) "Nuova abitudine" else "Nuova attività")
                                    }
                            }
                        ) { inner ->
                            Column(Modifier.padding(inner).fillMaxSize()) {
                                if (warning) TextButton(onClick = { settings = true }) {
                                    Text("Problema con gli avvisi · Verifica impostazioni", color = palette.error)
                                }
                                screenStates.SaveableStateProvider(tab.name) {
                                    val calendar = { navigate(Tab.CALENDAR); day = today.toString() }
                                    val gear = { settings = true }
                                    when (tab) {
                                        Tab.TODAY -> Today(world, today, plain, tick, ::show, onAction, ::create,
                                            { navigate(Tab.PROFILE) }, calendar, gear, { navigate(Tab.HABITS) },
                                            ::visit, { battle(true) }, { oracle = true })
                                        Tab.CALENDAR -> {
                                            PageHeader("Agenda", gear, calendar) { navigate(Tab.HABITS) }
                                            CalendarPage(world, LocalDate.parse(day), { day = it.toString() },
                                                ::show, onAction, ::create)
                                        }
                                        Tab.HABITS -> {
                                            PageHeader("Rituali", gear, calendar)
                                            Habits(world, today, ::show, onAction, ::create)
                                        }
                                        Tab.PROFILE -> Character(world, ::show, gear, onAction, { navigate(Tab.MAGIC) })
                                        Tab.MAGIC -> MagicScreen(world,onAction) { visit("map") }
                                        Tab.KINGDOM -> Kingdom(world, destination, { destination = it }, onAction,
                                            ::battle, ::navigate)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            SnackbarHost(snack, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 78.dp)) { notice ->
                if (notice.visuals.actionLabel == null || current?.settings?.simple == true) {
                    Snackbar(notice)
                } else {
                    Snackbar(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = androidx.compose.foundation.shape.CutCornerShape(12.dp),
                        containerColor = palette.surfaceVariant, contentColor = Parchment,
                        action = { TextButton(onClick = notice::performAction) { Text("Annulla") } }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Relic(RelicKind.CHEST, Modifier.size(44.dp))
                            Text(notice.visuals.message)
                        }
                    }
                }
            }
        }
    }
}
