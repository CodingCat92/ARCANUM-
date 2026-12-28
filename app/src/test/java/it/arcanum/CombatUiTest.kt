package it.arcanum

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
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
class CombatUiTest {
    @get:Rule(order = 0)
    val host: ExternalResource = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1) val ui = createComposeRule()

    @Test fun trainingWaitsForConsentAndRetreatRequiresConfirmation() {
        val initial = Combat.start(World(), "ui", training = true)
        val world = World(adventure = Adventure(battle = initial))
        val saves = mutableListOf<Battle>()
        ui.setContent {
            MaterialTheme {
                CombatScreen(world, { if (it is Action.SaveBattle) saves.add(it.battle) }, {})
            }
        }
        ui.onNodeWithText("Inizia lo scontro").assertIsDisplayed()
        ui.onNodeWithText("Scelte").performClick()
        ui.onNodeWithText("Ritirata").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(initial, saves.single()) }
        ui.onNodeWithText("Conferma ritirata").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(Outcome.RETREAT, saves.last().outcome) }
    }

    @Test @Config(qualifiers = "it-rIT-w891dp-h411dp-land")
    fun restoredBattleIsFrozenAndCanBeSavedFromLandscape() {
        val restored = Combat.start(World(), "resumed", true).copy(
            tick = 1500, wave = 2, phase = 2, stage = Stage.WARNING,
            hazard = Hazard.SWEEP, remaining = 17, mana = 74
        )
        var exit = false
        var latest: Battle? = null
        ui.setContent {
            MaterialTheme {
                CombatScreen(World(adventure = Adventure(battle = restored), settings = Settings(eco = true)),
                    { if (it is Action.SaveBattle) latest = it.battle }, { exit = true })
            }
        }
        ui.onNodeWithText("Riprendi").assertIsDisplayed()
        ui.onNodeWithContentDescription("Sospensione astrale").performClick()
        ui.onNodeWithText("Salva ed esci").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(restored, latest)
            assertTrue(exit)
        }
    }

    @Test fun coverFreezesRunningBattleUntilConsent() {
        val initial = Combat.start(World(), "clock", true)
        val world = World(adventure = Adventure(battle = initial))
        val saves = mutableListOf<Battle>()
        val owner = ui.runOnIdle {
            object : LifecycleOwner {
                override val lifecycle = LifecycleRegistry(this)
            }.apply { lifecycle.currentState = Lifecycle.State.RESUMED }
        }
        ui.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                MaterialTheme {
                    CombatScreen(world, { if (it is Action.SaveBattle) saves.add(it.battle) }, {})
                }
            }
        }
        ui.mainClock.autoAdvance = false
        ui.onNodeWithText("Inizia lo scontro").performClick()
        ui.mainClock.advanceTimeBy(300)
        ui.onNodeWithText("Colpo").performClick()
        ui.mainClock.advanceTimeBy(500)
        ui.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        ui.mainClock.advanceTimeBy(64)
        val saved = ui.runOnIdle {
            assertEquals(1, saves.last().casts)
            assertTrue(saves.last().tick > 0)
            saves.last()
        }
        ui.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        ui.mainClock.advanceTimeBy(5000)
        ui.onNodeWithText("Riprendi").assertIsDisplayed()
        ui.onNodeWithContentDescription("Sospensione astrale").performClick()
        ui.mainClock.advanceTimeBy(64)
        ui.runOnIdle { assertEquals(saved, saves.last()) }
        ui.mainClock.autoAdvance = true
    }
}
