package it.arcanum

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import it.arcanum.domain.*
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
        val task = Task(title = "Scrivere", time = 18 * 60, grade = 3)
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
}
