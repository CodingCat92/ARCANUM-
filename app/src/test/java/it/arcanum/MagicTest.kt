package it.arcanum

import it.arcanum.domain.*
import it.arcanum.domain.Element
import org.junit.Assert.*
import org.junit.Test

class MagicTest {
    @Test fun eightDistinctFormulasHaveNamesAndPrices() {
        val spells = Element.entries.flatMap { element -> Form.entries.flatMap { form ->
            Rune.entries.map { rune -> formula(element, form, rune) }
        } }
        assertEquals(8, spells.distinctBy { it.name }.size)
        assertEquals(8, spells.distinctBy { Triple(it.element, it.form, it.rune) }.size)
        val fire = spells.single { it.name == "Filo di brace" }
        assertEquals(listOf(22, 88, 14, 26, 40), listOf(fire.q, fire.gold, fire.essence, fire.mana, fire.resonance))
        val ice = spells.single { it.name == "Luna di vetro" }
        assertNotNull(World().forgeRestriction(ice))
        val rich = Profile(gold = 200)
        assertNull(World(profile = rich).forgeRestriction(ice))
        assertNotNull(World(profile = rich.copy(growth = mapOf(Stat.CREATIVITY to -70))).forgeRestriction(ice))
    }

    @Test fun recipePreviewTracksIndividualIngredients() {
        val world = World(adventure = Adventure(dew = 1, flower = 1))
        assertNotNull(world.recipeIssue(Potion.HEALING))
        assertNull(world.recipeIssue(Potion.MANA))
        assertNotNull(world.copy(profile = Profile(gold = 15)).recipeIssue(Potion.MANA))
        assertNotNull(world.copy(adventure = Adventure(flower = 1)).recipeIssue(Potion.MANA))
    }
}
