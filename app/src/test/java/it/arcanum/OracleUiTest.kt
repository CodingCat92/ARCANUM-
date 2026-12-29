package it.arcanum

import android.content.ClipboardManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import it.arcanum.domain.Kind
import it.arcanum.domain.World
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "it-rIT-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OracleUiTest {
    @get:Rule(order = 0)
    val host: ExternalResource = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1) val ui = createAndroidComposeRule<ComponentActivity>(
        // Queue Room emissions on the Compose test clock so IO cannot re-enter layout.
        effectContext = StandardTestDispatcher()
    )

    private fun visibleButton(label: String): SemanticsNodeInteraction {
        val button = ui.onNodeWithText(label)
        if (!button.isDisplayed()) {
            ui.onNode(hasScrollAction() and hasAnyDescendant(hasText(label)))
                .performTouchInput { swipeUp() }
            ui.mainClock.advanceTimeBy(1_000)
        }
        return button.assertIsDisplayed()
    }

    private fun tap(label: String) {
        ui.waitUntil(15_000) {
            ui.onAllNodes(hasText(label) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        visibleButton(label).performClick()
    }

    private fun capturePreview() = ui.runOnIdle {
        val view = ui.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        try {
            view.draw(Canvas(bitmap))
            val folder = File("build/reports/screens").apply { mkdirs() }
            File(folder, "oracolo.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun incomingEventRequiresBothConsentAndApplyBeforeRoomChanges() {
        val db = Room.inMemoryDatabaseBuilder(ui.activity, ArcanumDb::class.java).build()
        try {
            val store = Store(db) {}
            val empty = runBlocking { store.read() }
            assertEquals(World(), empty)
            var incoming by mutableStateOf<String?>(null)
            var requestedAlerts = false
            ui.setContent {
                val current by store.state.collectAsState()
                ArcanumTheme {
                    OracleScreen(current ?: empty, store, incoming, { incoming = null }, {}, { requestedAlerts = true })
                }
            }

            val prompt = "Pianifica una prova musicale la sera del 10 settembre 2031."
            ui.onNodeWithContentDescription("Richiesta a ChatGPT").performScrollTo().performTextInput(prompt)
            tap("Prepara richiesta")
            tap("Copia richiesta")
            val copied = ui.runOnIdle {
                val clipboard = checkNotNull(ui.activity.getSystemService(ClipboardManager::class.java))
                checkNotNull(clipboard.primaryClip).getItemAt(0).text.toString()
            }
            assertTrue(copied.contains(prompt))
            val sessionField = Regex(
                """(?i)"session"\s*:\s*"([a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12})["]"""
            )
            val session = checkNotNull(sessionField.find(copied)) { "Sessione v4 assente dalla richiesta" }.groupValues[1]
            ui.runOnIdle {
                incoming = """{"session":"$session","changes":[{"op":"new","kind":"EVENT","title":"Prova orchestra","date":"2031-09-10","time":"20:15","duration":75,"binding":true}]}"""
            }
            tap("Verifica proposta")
            ui.waitUntil(15_000) {
                ui.onAllNodesWithText("Accetto i vincoli").fetchSemanticsNodes().isNotEmpty()
            }
            ui.onAllNodesWithText("Prova orchestra", substring = true).onFirst().assertExists()
            visibleButton("Applica modifiche").assertIsNotEnabled()
            ui.onNodeWithText("Accetto i vincoli").assertIsOff()
            assertEquals(empty, runBlocking { Store(db) {}.read() })
            capturePreview()

            tap("Accetto i vincoli")
            ui.onNodeWithText("Accetto i vincoli").assertIsOn()
            ui.onNodeWithText("Applica modifiche").assertIsEnabled()
            assertEquals(empty, runBlocking { Store(db) {}.read() })
            tap("Applica modifiche")
            ui.waitUntil(15_000) { store.state.value?.tasks?.size == 1 }
            ui.runOnIdle {
                assertNull(incoming)
                assertFalse(requestedAlerts)
            }
            val saved = runBlocking { Store(db) {}.read() }
            val event = saved.tasks.single()
            assertEquals(Kind.EVENT, event.kind)
            assertEquals("Prova orchestra", event.title)
            assertEquals("2031-09-10", event.date)
            assertEquals(20 * 60 + 15, event.time)
            assertEquals(75, event.duration)
            assertTrue(event.binding)
            assertNotNull(event.bindingSince)
            assertTrue(saved.entries.isEmpty())
        } finally {
            db.close()
        }
    }
}
