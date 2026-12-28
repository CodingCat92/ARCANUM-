package it.arcanum

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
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
class CombatScreenTest {
    @get:Rule(order = 0)
    val host: ExternalResource = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1) val ui = createComposeRule()
    private val saved = mutableStateOf(Combat.start(World(), "restore"))
    private val writes = mutableListOf<Battle>()
    private lateinit var back: OnBackPressedDispatcher

    private fun open() {
        ui.setContent {
            back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            MaterialTheme {
                CombatScreen(World(adventure = Adventure(battle = saved.value)),
                    { if (it is Action.SaveBattle) writes.add(it.battle) }, {})
            }
        }
        ui.onNodeWithText("Scelte").performClick()
    }

    @Test fun delayedCheckpointReplacesRejectedRetreat() {
        open()
        ui.onNodeWithText("Ritirata").performScrollTo().performClick()
        ui.onNodeWithText("Conferma ritirata").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(Outcome.RETREAT, writes.last().outcome)
            saved.value = saved.value.copy(tick = 48, remaining = 20)
        }
        ui.onNodeWithText("Riprendi").assertIsDisplayed()
        ui.onNodeWithText("Scelte").performClick()
        ui.runOnIdle { assertEquals(saved.value, writes.last()) }
    }

    @Test fun reconciliationRemovesPendingProtectionAndCannotReviveNox() {
        open()
        ui.onNodeWithText("Protezione", substring = true).performScrollTo().performClick()
        ui.onNodeWithText("Esegui e riprendi").assertExists()
        ui.runOnIdle { saved.value = saved.value.copy(noxHp = 0.0) }
        ui.onNodeWithText("Protezione", substring = true).assertDoesNotExist()
        ui.onNodeWithText("Esegui e riprendi").assertDoesNotExist()
        ui.onNodeWithText("Salva ed esci").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(0.0, writes.last().noxHp, 0.0)
            assertFalse(writes.last().protectedByNox)
        }
    }

    @Test fun dismissingTheMenuCancelsTheQueuedAction() {
        open()
        ui.onNodeWithText("Protezione", substring = true).performScrollTo().performClick()
        ui.runOnIdle { back.onBackPressed() }
        ui.onNodeWithText("Inizia lo scontro").assertIsDisplayed()
        ui.mainClock.autoAdvance = false
        // Invoke the button directly while Android is still dismissing the dialog window.
        ui.onNodeWithText("Inizia lo scontro").performSemanticsAction(SemanticsActions.OnClick) { click ->
            assertTrue(click())
        }
        // SHIELD dispatches SaveBattle synchronously if the old order is still queued.
        ui.runOnIdle {
            assertTrue(writes.isNotEmpty())
            assertFalse(writes.any { it.protectedByNox })
            back.onBackPressed()
        }
        ui.mainClock.autoAdvance = true
    }
}
