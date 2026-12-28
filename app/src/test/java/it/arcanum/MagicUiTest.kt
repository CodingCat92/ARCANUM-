package it.arcanum

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import it.arcanum.domain.*
import it.arcanum.domain.Element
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
class MagicUiTest {
    @get:Rule(order = 0)
    val host: ExternalResource = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1) val ui = createComposeRule()

    private var world by mutableStateOf(World(
        settings = Settings(reducedMotion = true),
        adventure = Adventure(dew = 2, sage = 1, flower = 1)
    ))

    private fun open() {
        ui.setContent {
            ArcanumTheme {
                MagicScreen(world, { world = Engine.apply(world, it, System.currentTimeMillis()) }, {})
            }
        }
    }

    private fun tap(text: String) {
        ui.onNodeWithText(text).performScrollTo().performClick()
    }

    @Test fun selectRunesCreateAndRenameWithoutPayingTwice() {
        open()
        tap("Ghiaccio")
        tap("Sfera")
        ui.onNodeWithText("Forgia incantesimo").assertIsNotEnabled()
        tap("Efficienza")
        tap("Forgia incantesimo")
        ui.onNodeWithText("Dai un nome alla magia").assertIsDisplayed()
        ui.onNode(hasSetTextAction()).performTextReplacement("Bozza")
        tap("Annulla")
        ui.runOnIdle {
            assertTrue(world.adventure.spells.isEmpty())
            assertEquals(100, world.profile.gold)
        }
        ui.onNodeWithText("Efficienza").assertIsSelected()
        tap("Forgia incantesimo")
        ui.onNode(hasSetTextAction()).performTextReplacement("Alba")
        tap("Conferma creazione")
        ui.runOnIdle {
            assertEquals(Spell("Alba", Element.ICE, Form.SPHERE, Rune.EFFICIENCY), world.adventure.equipped)
            assertEquals(8, world.profile.gold)
        }
        tap("Grimorio")
        tap("Rinomina")
        ui.onNode(hasSetTextAction()).performTextReplacement("Alba boreale")
        tap("Salva nome")
        ui.runOnIdle {
            assertEquals("Alba boreale", world.adventure.equippedName)
            assertEquals(1, world.adventure.spells.size)
            assertEquals(8, world.profile.gold)
        }
    }

    @Test fun brewingConsumesIngredientsAndHealingIsLimitedToMissingHealth() {
        world = world.copy(adventure = world.adventure.copy(hp = 90))
        open()
        tap("Alchimia")
        tap("Prepara pozione")
        ui.runOnIdle {
            assertEquals(90, world.profile.gold)
            assertEquals(1, world.adventure.dew)
            assertEquals(0, world.adventure.sage)
            assertEquals(3, world.adventure.healingPotions)
        }
        ui.onNodeWithText("Prepara pozione").assertIsNotEnabled()
        tap("Bevi")
        ui.runOnIdle {
            assertEquals(100, world.adventure.hp)
            assertEquals(2, world.adventure.healingPotions)
        }
        ui.onNodeWithText("Bevi").assertDoesNotExist()
    }
}
