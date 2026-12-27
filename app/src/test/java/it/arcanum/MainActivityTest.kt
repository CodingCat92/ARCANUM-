package it.arcanum

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "it-rIT-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun awaitNode(matcher: SemanticsMatcher) {
        ui.waitUntil(15_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun capture(name: String) {
        if (name != "agenda") {
            ui.waitUntil(15_000) {
                ui.onAllNodes(hasTestTag("painting-${R.drawable.aetherion}"), useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        }
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder = File("build/reports/screens").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    @Test fun createCompleteAndReopenFromToday() {
        val title = "Leggere un capitolo"
        awaitNode(hasContentDescription("Nuova attività"))
        ui.onNodeWithContentDescription("Nuova attività").performClick()
        ui.onNode(hasSetTextAction()).performTextInput(title)
        ui.onNodeWithText("Salva attività").performClick()
        awaitNode(hasContentDescription("Completa $title"))
        val store = Store.get(ui.activity)
        runBlocking {
            store.dispatch(Action.Save(Task(title = "Lezione di disegno", kind = Kind.EVENT,
                time = 10 * 60, duration = 60)))
            store.dispatch(Action.Save(Task(title = "Passeggiata", kind = Kind.HABIT,
                repeat = Repeat.DAILY, goal = 30, unit = "minuti", time = 18 * 60)))
        }
        awaitNode(hasText("Passeggiata"))
        awaitNode(hasContentDescription("Ritratto di Elia e Nox"))
        capture("oggi")
        ui.onNodeWithContentDescription("Completa $title").performClick()
        awaitNode(hasContentDescription("Riapri $title"))
        assertTrue(store.state.value!!.profile.xp > 0)
        ui.onNodeWithContentDescription("Riapri $title").performClick()
        awaitNode(hasContentDescription("Completa $title"))
        assertEquals(0, store.state.value!!.profile.xp)
        assertEquals(listOf(EntryType.REWARD, EntryType.UNDO), store.state.value!!.entries.map { it.type })
        ui.mainClock.advanceTimeBy(5_000)
        ui.onNodeWithText("Agenda").performClick()
        ui.onNodeWithText("Mese").performClick()
        capture("agenda")
        ui.onNodeWithText("Rituali").performClick()
        ui.onNodeWithText("Ultimi sette giorni").assertExists()
        ui.onNodeWithText("Profilo").performClick()
        ui.onNodeWithText("Statistiche").assertExists()
        awaitNode(hasContentDescription("Ritratto di Elia e Nox"))
        capture("profilo")
    }
}
