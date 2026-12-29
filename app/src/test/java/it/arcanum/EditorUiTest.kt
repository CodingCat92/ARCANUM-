package it.arcanum

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "it-rIT-w411dp-h891dp")
class EditorUiTest {
    // Register the empty Compose host only in Robolectric's package manager.
    // Neither application variant needs to ship a second, exported activity.
    @get:Rule(order = 0)
    val host: ExternalResource = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1) val ui = createComposeRule()

    @Test fun quickEntryNeedsOnlyATitleAndNeverCreatesAnObligation() {
        val blank = Task()
        var saved: Task? = null
        ui.setContent {
            ArcanumTheme { TaskEditor(World(), blank, { saved = it }, {}) }
        }
        ui.onNodeWithText("Salva attività").assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performTextInput("Leggere un capitolo")
        ui.onNodeWithText("Salva attività").assertIsEnabled().performClick()
        ui.runOnIdle {
            assertEquals(blank.copy(title = "Leggere un capitolo"), saved)
        }
    }

    @Test fun editFromDetailsChangesTitleAndKeepsChecklistProgress() {
        val task = Task(title = "Lezione", checklist = listOf("Preparare i fogli", "Fare gli esercizi"))
        val occurrence = Key(task.id, task.date)
        val now = System.currentTimeMillis()
        var state by mutableStateOf(World(tasks = listOf(task)))
        var editor by mutableStateOf<Task?>(null)
        ui.setContent {
            ArcanumTheme {
                val editing = editor
                if (editing == null) {
                    TaskDetails(state, occurrence,
                        { state = Engine.apply(state, it, now) }, { editor = it }, {})
                } else {
                    TaskEditor(state, editing, {
                        state = Engine.apply(state, Action.Save(it), now)
                        editor = null
                    }, { editor = null })
                }
            }
        }
        ui.onNodeWithText("Preparare i fogli").performScrollTo().performClick()
        ui.onNodeWithText("Modifica").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performTextReplacement("Lezione di musica")
        ui.onNodeWithText("Salva modifiche").performClick()
        ui.onNodeWithText("Lezione di musica").assertExists()
        ui.onNodeWithText("Preparare i fogli").assertIsOn()
        ui.runOnIdle {
            assertEquals(task.id, state.tasks.single().id)
            assertEquals(setOf(0), state.progressOf(occurrence).checked)
            assertTrue(state.entries.isEmpty())
        }
    }

    @Test fun acceptingAnObligationRequiresExplicitConfirmationOfThePenalty() {
        val task = Task(title = "Scrivere", date = LocalDate.now().plusDays(1).toString(), time = 18 * 60, grade = 3)
        var saved: Task? = null
        ui.setContent {
            ArcanumTheme { TaskEditor(World(), task, { saved = it }, {}) }
        }
        ui.onNodeWithText("Vincolante").performScrollTo().performClick()
        ui.onNodeWithText("Salva attività").performClick()
        ui.onNodeWithText("Conferma e salva").assertExists()
        ui.runOnIdle { assertNull(saved) }
        ui.onNodeWithText("Conferma e salva").performClick()
        ui.runOnIdle { assertEquals(task.copy(binding = true), saved) }
    }

    @Test fun eventAndHabitRequireConsentAfterShowingTheRisk() {
        val tomorrow = LocalDate.now().plusDays(1).toString()
        val visit = Task(title = "Visita", kind = Kind.EVENT, date = tomorrow, time = 540, duration = 90)
        val habit = Task(title = "Camminare", kind = Kind.HABIT, date = tomorrow, time = 540, repeat = Repeat.DAILY)
        var current by mutableStateOf(visit)
        var saved: Task? = null
        ui.setContent { ArcanumTheme { TaskEditor(World(), current, { saved = it }, {}) } }
        for (task in listOf(visit, habit)) {
            ui.runOnIdle { current = task; saved = null }
            val save = if (task == visit) "Salva appuntamento" else "Salva abitudine"
            ui.onNodeWithText("Vincolante").assertIsOff().performScrollTo().performClick()
            ui.onAllNodes(hasSetTextAction()).onLast().performScrollTo().performTextReplacement("15")
            ui.onNodeWithText(entrySummary(Engine.penalty(task))).assertExists()
            if (task == visit) {
                ui.onNodeWithText("Ricompensa prevista").assertDoesNotExist()
                ui.onNodeWithText("09:15", substring = true).assertExists()
            }
            ui.onNodeWithText(save).performClick()
            ui.onNodeWithText("Annulla").performClick()
            ui.runOnIdle { assertNull(saved) }
            ui.onNodeWithText(save).performClick()
            ui.onNodeWithText("Conferma e salva").performClick()
            ui.runOnIdle { assertEquals(task.copy(binding = true, grace = 15), saved) }
        }
    }

    @Test fun calendarAndTodayShareTheBindingEventWithoutGrantingAReward() {
        val day = LocalDate.now().plusDays(1)
        val event = Task(title = "Visita", kind = Kind.EVENT, date = day.toString(), time = 540, binding = true)
        val key = Key(event.id, event.date)
        val now = System.currentTimeMillis()
        var world by mutableStateOf(Engine.apply(World(), Action.Save(event), now))
        var agenda by mutableStateOf(false)
        val send: (Action) -> Unit = { world = Engine.apply(world, it, now) }
        ui.setContent {
            ArcanumTheme {
                if (agenda) CalendarPage(world, day, {}, {}, send, {})
                else Today(world, day, true, now, {}, send, {}, {}, {}, {}, {}, {}, {})
            }
        }
        repeat(2) {
            ui.onNodeWithContentDescription("Completa Visita").assertIsOff().performClick()
            ui.runOnIdle {
                assertEquals(Status.DONE, world.progressOf(key).status)
                assertTrue(world.entries.isEmpty())
                agenda = !agenda
            }
            ui.onNodeWithContentDescription("Riapri Visita").assertIsOn().performClick()
            ui.runOnIdle {
                assertEquals(Status.OPEN, world.progressOf(key).status)
                assertTrue(world.entries.isEmpty())
            }
        }
    }

    @Test fun reopeningABindingEventAfterItsDeadlineNeedsASecondTap() {
        val event = Task(title = "Visita", date = LocalDate.now().minusDays(1).toString(),
            kind = Kind.EVENT, time = 540, binding = true)
        val key = Key(event.id, event.date)
        val row = Item(event, key, Progress(key, status = Status.DONE), paused = false, future = false)
        val actions = mutableListOf<Action>()
        ui.setContent { ArcanumTheme { TaskLine(row, {}, { actions.add(it) }) } }
        ui.onNodeWithContentDescription("Riapri Visita").performClick()
        ui.onNodeWithText("Riaprire dopo il termine?").assertExists()
        ui.onNodeWithText("Annulla").performClick()
        ui.runOnIdle { assertTrue(actions.isEmpty()) }
        ui.onNodeWithContentDescription("Riapri Visita").performClick()
        ui.onNodeWithText("Riapri").performClick()
        ui.runOnIdle { assertEquals(listOf(Action.Undo(key)), actions) }
    }
}
