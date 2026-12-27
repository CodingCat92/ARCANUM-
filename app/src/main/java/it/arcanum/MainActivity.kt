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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) accept(intent)
        setContent {
            val request by open.collectAsStateWithLifecycle()
            ArcanumTheme {
                Home(request) { open.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        accept(intent)
    }

    private fun accept(intent: Intent) {
        val id = intent.getStringExtra("taskId") ?: return
        val date = intent.getStringExtra("date") ?: return
        if (date.isEmpty() || runCatching { LocalDate.parse(date) }.isSuccess) open.value = Key(id, date)
    }
}

private val palette = darkColorScheme(
    background = Color(0xFF101522), onBackground = Color(0xFFF4EDDF),
    surface = Color(0xFF182132), onSurface = Color(0xFFF4EDDF),
    surfaceVariant = Color(0xFF222C42), onSurfaceVariant = Color(0xFFBCC7D9),
    surfaceContainer = Color(0xFF1B2437), surfaceContainerHigh = Color(0xFF222C42),
    surfaceContainerHighest = Color(0xFF2C374F), surfaceContainerLow = Color(0xFF151C2B),
    primary = Color(0xFFE7C486), onPrimary = Color(0xFF281D09),
    primaryContainer = Color(0xFF55452C), onPrimaryContainer = Color(0xFFFFE6B7),
    secondary = Color(0xFF8CDBCC), onSecondary = Color(0xFF05231F),
    secondaryContainer = Color(0xFF283A46), onSecondaryContainer = Color(0xFFACE8DB),
    tertiary = Color(0xFFC6ABED), outline = Color(0xFF8793AA), outlineVariant = Color(0xFF394357),
    error = Color(0xFFFFAAA4), inverseSurface = Color(0xFFE7DBC2), inverseOnSurface = Color(0xFF101522),
    inversePrimary = Color(0xFF504019)
)
@Composable
internal fun ArcanumTheme(content: @Composable () -> Unit) {
    val serif = FontFamily(Font(R.font.noto_serif))
    val standard = Typography()
    MaterialTheme(
        colorScheme = palette,
        typography = standard.copy(
            headlineLarge = standard.headlineLarge.copy(fontFamily = serif),
            headlineMedium = standard.headlineMedium.copy(fontFamily = serif),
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
                val next = store.dispatchIf(action) { before ->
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
                        val reward = entry?.let { " · +${it.xp} XP · +${it.gold} oro" }.orEmpty()
                        notices.emit("Completata$reward" to action.key)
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

private enum class Tab(val title: String) { TODAY("Oggi"), CALENDAR("Agenda"), HABITS("Rituali"), PROFILE("Profilo") }

@Composable
private fun Home(request: Key?, consumed: () -> Unit) {
    val model: ArcanumModel = viewModel()
    val store = model.store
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
                show(target)
            } else notify("Termina la modifica per consultare i promemoria.")
        }
        consumed()
    }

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
                BackHandler(enabled = tab != Tab.TODAY) { tab = Tab.TODAY }
                when {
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
                    settings -> Preferences(world, store, tick, ::requestAlerts, onAction, notify, ::closeScreens)
                    else -> {
                        Scaffold(
                            containerColor = palette.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                NavigationBar(
                                    containerColor = palette.surface,
                                    windowInsets = WindowInsets(0, 0, 0, 0)
                                ) {
                                    val icons = listOf(Icons.Outlined.WbSunny, Icons.Outlined.CalendarMonth,
                                        Icons.Outlined.Autorenew, Icons.Outlined.PersonOutline)
                                    Tab.entries.forEachIndexed { index, item ->
                                        NavigationBarItem(
                                            selected = tab == item,
                                            onClick = { tab = item },
                                            icon = { Icon(icons[index], null) },
                                            label = { Text(item.title) },
                                            colors = NavigationBarItemDefaults.colors(
                                                indicatorColor = palette.primaryContainer,
                                                selectedIconColor = palette.onPrimaryContainer,
                                                selectedTextColor = palette.primary
                                            )
                                        )
                                    }
                                }
                            },
                            floatingActionButton = {
                                if (tab != Tab.PROFILE) FloatingActionButton(
                                    onClick = { create(if (tab == Tab.HABITS) Kind.HABIT else Kind.TASK) },
                                    containerColor = palette.primary, contentColor = palette.onPrimary
                                ) {
                                    Icon(Icons.Outlined.Add, if (tab == Tab.HABITS) "Nuova abitudine" else "Nuova attività")
                                }
                            }
                        ) { inner ->
                            Column(Modifier.padding(inner).fillMaxSize()) {
                                PageHeader(
                                    tab.title, { settings = true },
                                    if (tab == Tab.PROFILE) null else { { tab = Tab.CALENDAR; day = today.toString() } }
                                )
                                if (warning) TextButton(onClick = { settings = true }) {
                                    Text("Problema con gli avvisi · Verifica impostazioni", color = palette.error)
                                }
                                when (tab) {
                                    Tab.TODAY -> Today(world, today, plain, tick, ::show, onAction, ::create,
                                        { tab = Tab.PROFILE }, { tab = Tab.CALENDAR; day = today.toString() })
                                    Tab.CALENDAR -> CalendarPage(world, LocalDate.parse(day), { day = it.toString() },
                                        ::show, onAction, ::create)
                                    Tab.HABITS -> Habits(world, today, ::show, onAction, ::create)
                                    Tab.PROFILE -> Character(world, ::show, { settings = true })
                                }
                            }
                        }
                    }
                }
            }
            SnackbarHost(snack, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 78.dp))
        }
    }
}
