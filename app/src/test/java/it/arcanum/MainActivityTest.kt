package it.arcanum

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import it.arcanum.domain.*
import it.arcanum.domain.Repeat
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "it-rIT-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>(
        // Queue Room emissions on the Compose test clock so IO cannot re-enter layout.
        effectContext = StandardTestDispatcher()
    )

    private fun awaitNode(matcher: SemanticsMatcher) {
        ui.waitUntil(15_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun capture(name: String) {
        val art = when (name) {
            "regno" -> R.drawable.atlas
            "livia" -> R.drawable.livia
            "magia", "alchimia" -> R.drawable.laboratorio
            "cortile" -> R.drawable.court_scene
            "famiglio" -> R.drawable.cortile
            "arena", "duello" -> null
            else -> R.drawable.aetherion
        }
        if (art != null) {
            ui.waitUntil(15_000) {
                ui.onAllNodes(hasTestTag("painting-$art"), useUnmergedTree = true)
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

    @Test fun journeyFromPrologueToTraining() {
        val title = "Leggere un capitolo"
        awaitNode(hasContentDescription("Nuova attività"))
        awaitNode(hasContentDescription("Ritratto di Elia e Nox"))
        capture("ingresso")
        ui.onNodeWithText("Inizia la storia").performClick()
        awaitNode(hasText("Continua"))
        capture("livia")
        repeat(2) { ui.onNodeWithText("Continua").performScrollTo().performClick() }
        ui.onNodeWithText("Apri Oggi").performScrollTo().performClick()
        awaitNode(hasContentDescription("Nuova attività"))
        ui.onNodeWithContentDescription("Nuova attività").performClick()
        ui.onNode(hasSetTextAction()).performTextInput(title)
        ui.onNodeWithText("Salva attività").performClick()
        awaitNode(hasContentDescription("Completa $title"))
        val store = Store.get(ui.activity)
        ui.onNodeWithContentDescription("Completa $title").performClick()
        awaitNode(hasContentDescription("Riapri $title"))
        assertTrue(store.state.value!!.profile.xp > 0)
        ui.onNodeWithContentDescription("Riapri $title").performClick()
        awaitNode(hasContentDescription("Completa $title"))
        assertEquals(0, store.state.value!!.profile.xp)
        assertEquals(listOf(EntryType.REWARD, EntryType.UNDO), store.state.value!!.entries.map { it.type })
        ui.onNodeWithContentDescription("Completa $title").performClick()
        awaitNode(hasContentDescription("Riapri $title"))
        assertTrue(store.state.value!!.hasRealCompletion)
        ui.mainClock.advanceTimeBy(5_000)
        runBlocking {
            store.dispatch(Action.Save(Task(title = "Lezione di disegno", kind = Kind.EVENT,
                time = 10 * 60, duration = 60)))
            store.dispatch(Action.Save(Task(title = "Passeggiata", kind = Kind.HABIT,
                repeat = Repeat.DAILY, goal = 30, unit = "minuti", time = 18 * 60)))
        }
        awaitNode(hasText("Lezione di disegno"))
        awaitNode(hasContentDescription("Ritratto di Elia e Nox"))
        capture("oggi")
        ui.onNodeWithText("Agenda").performClick()
        ui.onNodeWithText("Mese").performClick()
        capture("agenda")
        ui.onNodeWithText("Rituali").performClick()
        ui.onNodeWithText("Ultimi sette giorni").assertExists()
        ui.onNodeWithText("Profilo").performClick()
        ui.onNodeWithText("Statistiche").assertExists()
        awaitNode(hasContentDescription("Ritratto di Elia e Nox"))
        capture("profilo")
        ui.onNodeWithText("Zaino").performClick()
        capture("zaino")
        ui.onNodeWithText("Famiglio").performClick()
        capture("famiglio")
        ui.onNodeWithText("Magia").performClick()
        capture("magia")
        ui.onNodeWithText("Alchimia").performClick()
        capture("alchimia")
        ui.onNodeWithText("Regno").performClick()
        capture("regno")
        ui.onNodeWithText("Spedizione").performClick()
        capture("cortile")
        ui.onNodeWithText("Allenamento").performScrollTo().performClick()
        awaitNode(hasText("Inizia lo scontro"))
        capture("arena")
        ui.mainClock.autoAdvance = false
        ui.onNodeWithText("Inizia lo scontro").performClick()
        ui.mainClock.advanceTimeBy(500)
        ui.onNodeWithText("Colpo").performClick()
        ui.mainClock.advanceTimeBy(170)
        capture("duello")
        ui.onNodeWithContentDescription("Sospensione astrale").performClick()
        ui.mainClock.advanceTimeBy(120)
        ui.mainClock.autoAdvance = true
        // Scroll the pause dialog with a gesture. A queued scroll action must be
        // allowed to complete on the test clock before checking the next frame.
        ui.onNode(hasScrollAction() and hasAnyDescendant(hasText("Ritirata")))
            .performTouchInput { swipeUp() }
        ui.mainClock.advanceTimeBy(1_000)
        ui.onNodeWithText("Ritirata").assertIsDisplayed().performClick()
        ui.onNodeWithText("Conferma ritirata").assertIsDisplayed().performClick()
        awaitNode(hasText("Torna al Cortile"))
        val adventure = store.state.value!!.adventure
        assertNull(adventure.battle)
        assertTrue(adventure.prologueSeen)
        assertEquals(Outcome.RETREAT, adventure.lastReport?.outcome)
        assertTrue(adventure.lastReport!!.training)
    }
}
