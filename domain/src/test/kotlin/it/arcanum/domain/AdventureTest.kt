package it.arcanum.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import kotlin.random.Random

class AdventureTest {
    private val now = Instant.parse("2026-03-28T12:00:00Z").toEpochMilli()
    private val day = 86_400_000L
    private val book = Task(id = "book", title = "Leggere un capitolo", date = "2026-03-28",
        zone = "Europe/Rome", grade = 3, created = now)
    private val start = World(profile = Profile(zone = book.zone), tasks = listOf(book))
    private val key = Key(book.id, book.date)
    private val fire = Spell("Filo di brace", Element.FIRE, Form.DART, Rune.POWER)
    private fun World.applyAt(action: Action, at: Long = now): World = Engine.apply(this, action, at)
    private fun World.reload(): World = Json.decodeFromString<World>(Json.encodeToString(this)).also { Engine.validate(it) }
    private fun read() = start.applyAt(Action.Complete(key))
    private fun World.begin(id: String) = applyAt(Action.StartExpedition(id = id))
    private fun World.win() = applyAt(Action.SaveBattle(adventure.battle!!.copy(
        tick = 2_000, wave = 2, enemyHp = 0, outcome = Outcome.VICTORY
    )))
    private fun World.defeat(boss: Boolean = true) = applyAt(Action.SaveBattle(adventure.battle!!.copy(
        tick = 1_000, wave = if (boss) 2 else 1, hp = 0, outcome = Outcome.DEFEAT
    )))

    @Test fun academyFirstJourneyMatchesTheLedgerInTheDesign() {
        val w = read()
        assertTrue(w.hasRealCompletion)
        assertEquals(8, w.adventure.noxXp)
        assertEquals(listOf(2, 1, 1), with(w.adventure) { listOf(dew, sage, flower) })
        val spell = w.applyAt(Action.Craft(fire))
        assertEquals(24, spell.profile.gold)
        assertEquals(10, spell.profile.essence)
        assertEquals(fire, spell.adventure.equipped)
        val ready = spell.applyAt(Action.Brew(Potion.MANA))
        assertEquals(8, ready.profile.gold)
        assertEquals(listOf(1, 1, 0), with(ready.adventure) { listOf(dew, sage, flower) })
        val arena = ready.begin("demo")
        val casting = Combat.act(arena.adventure.battle!!.copy(resonance = 42f), Order.SPELL)
        val afterSpell = arena.applyAt(Action.SaveBattle(casting))
        assertEquals(74, afterSpell.profile.mana)
        val potion = Combat.act(casting, Order.MANA)
        val fought = afterSpell.reload().applyAt(Action.SaveBattle(potion))
        assertEquals(100, fought.profile.mana)
        assertEquals(0, fought.adventure.manaPotions)
        val won = fought.win().reload()
        assertEquals(listOf(52, 83, 25), with(won.profile) { listOf(xp, gold, essence) })
        assertTrue(won.adventure.lastReport!!.firstVictory)
        assertTrue(won.adventure.hasPage)
        assertNull(won.adventure.battle)
        assertEquals(0, won.battleXpAvailable(now))
        assertEquals(1, won.adventure.victories)
    }

    @Test fun oldProfilesGrantTheOpeningOnceAndOnlyOneSupplyPerCivilDay() {
        val task2 = book.copy(id = "b")
        val task3 = book.copy(id = "c")
        val initial = read().copy(tasks = listOf(book, task2, task3))
        val legacy = initial.copy(adventure = Adventure())
        val oldJson = Json.encodeToString(legacy)
        assertFalse(oldJson.contains("\"adventure\""))
        val restored = Json.decodeFromString<World>(oldJson).applyAt(Action.Reconcile)
        assertEquals(initial, restored)
        val two = restored.applyAt(Action.Complete(Key("b", book.date)))
        assertEquals(2, two.adventure.dew)
        assertEquals(16, two.adventure.noxXp)
        val next = two.applyAt(Action.Complete(Key("c", book.date)), now + day)
        assertEquals(4, next.adventure.dew)
        assertEquals(24, next.adventure.noxXp)
        assertEquals(next, next.reload().applyAt(Action.Reconcile, now + 2 * day))
    }

    @Test fun undoAfterBrewingCannotDuplicateIngredientsOrOwlXp() {
        val w = read().applyAt(Action.Brew(Potion.MANA))
        val undone = w.applyAt(Action.Undo(key))
        assertFalse(undone.hasRealCompletion)
        assertEquals(0, undone.adventure.noxXp)
        assertEquals(0, undone.adventure.flower)
        assertEquals(1, undone.adventure.manaPotions)
        val restored = undone.reload().applyAt(Action.Complete(key), now + day)
        assertEquals(w.adventure, restored.adventure)
        assertEquals(w.profile, restored.profile)
    }

    @Test fun allEightSpellsAreComposedAndPaidOnce() {
        val expected = listOf(
            listOf(22, 88, 14, 26, 40), listOf(18, 72, 11, 18, 35),
            listOf(26, 104, 16, 29, 45), listOf(22, 88, 14, 21, 40),
            listOf(23, 92, 14, 27, 41), listOf(19, 76, 12, 19, 36),
            listOf(27, 108, 17, 30, 46), listOf(23, 92, 14, 22, 41)
        )
        var world = start.copy(profile = start.profile.copy(gold = 2_000, essence = 500))
        var i = 0
        for (element in Element.entries) for (form in Form.entries) for (rune in Rune.entries) {
            val spell = Spell("Formula " + i, element, form, rune)
            assertEquals(expected[i++], with(spell) { listOf(q, gold, essence, mana, resonance) })
            val old = world.profile
            val action = Action.Craft(spell)
            world = world.applyAt(action)
            assertEquals(world, world.applyAt(action))
            assertEquals(old.gold - spell.gold, world.profile.gold)
            assertEquals(old.essence - spell.essence, world.profile.essence)
            assertEquals(spell, world.adventure.equipped)
        }
        val equipped = world.applyAt(Action.Equip("Formula 0")).applyAt(Action.RenameSpell("Formula 0", "Flamma"))
        assertEquals(8, equipped.adventure.spells.size)
        assertEquals("Flamma", equipped.adventure.equipped!!.name)
        assertEquals(world.profile, equipped.profile)
        assertThrows(IllegalArgumentException::class.java) { equipped.applyAt(Action.Craft(fire)) }
        assertThrows(IllegalArgumentException::class.java) { equipped.applyAt(Action.RenameSpell("Flamma", "formula 1")) }
    }

    @Test fun incompatibleOrUnaffordableCraftingIsRejectedBeforeSpending() {
        val moon = Spell("Luna di vetro", Element.ICE, Form.SPHERE, Rune.POWER)
        assertThrows(IllegalArgumentException::class.java) { start.applyAt(Action.Craft(moon)) }
        val low = start.copy(profile = start.profile.copy(gold = 112, growth = mapOf(Stat.CREATIVITY to -70)))
        assertEquals(24, low.profile.budget)
        assertThrows(IllegalArgumentException::class.java) { low.applyAt(Action.Craft(moon)) }
        assertThrows(IllegalArgumentException::class.java) { start.applyAt(Action.Brew(Potion.HEALING)) }
        assertThrows(IllegalArgumentException::class.java) { start.applyAt(Action.UsePotion(Potion.HEALING)) }
        assertEquals(2, start.adventure.healingPotions)
    }

    @Test fun bothPotionsAreAtomicAndReplayedActionsNeverConsumeTwice() {
        val brewing = Action.Brew(Potion.HEALING)
        val w = read().applyAt(brewing).applyAt(Action.Brew(Potion.MANA))
        assertEquals(w, w.reload().applyAt(brewing))
        assertEquals(3, w.adventure.healingPotions)
        assertEquals(1, w.adventure.manaPotions)
        assertEquals(86, w.profile.gold)
        val injured = w.copy(profile = w.profile.copy(mana = 99), adventure = w.adventure.copy(hp = 22, noxHp = 10.0))
        val cure = Action.UsePotion(Potion.HEALING, forNox = true)
        val healed = injured.applyAt(cure).applyAt(Action.UsePotion(Potion.MANA))
            .applyAt(Action.UsePotion(Potion.HEALING)).applyAt(cure)
        assertEquals(35.0, healed.adventure.noxHp, 0.0)
        assertEquals(47, healed.adventure.hp)
        assertEquals(100, healed.profile.mana)
        assertEquals(1, healed.adventure.healingPotions)
        assertEquals(0, healed.adventure.manaPotions)
    }

    @Test fun trainingIsFreeAndCannotAdvanceTheStory() {
        assertThrows(IllegalArgumentException::class.java) { start.begin("early") }
        val practice = start.applyAt(Action.StartExpedition(training = true)).win()
        assertEquals(start.profile, practice.profile)
        assertTrue(practice.entries.isEmpty())
        assertFalse(practice.adventure.hasPage)
        assertTrue(practice.adventure.lastReport!!.training)
        assertThrows(IllegalArgumentException::class.java) { practice.applyAt(Action.ChoosePage(PageChoice.GUARDIAN)) }
    }

    @Test fun repeatedVictoryRespectsTheRollingAllowanceAndSingleNarrativeItem() {
        val before = read().applyAt(Action.Prologue(skip = true)).begin("first")
        val oldBattle = before.adventure.battle!!
        val won = before.win()
        assertEquals(won, won.applyAt(Action.SaveBattle(oldBattle.copy(outcome = Outcome.RETREAT))))
        assertEquals(won, won.begin("first"))
        val again = won.begin("second").win()
        assertEquals(2, again.adventure.victories)
        assertEquals(52, again.profile.xp)
        assertFalse(again.adventure.lastReport!!.firstVictory)
        assertEquals(0, again.battleXpAvailable(now + 7 * day))
        val atLibrary = again.applyAt(Action.Visit(Place.HALL)).applyAt(Action.ChoosePage(PageChoice.REGISTER))
        assertEquals(PageChoice.REGISTER, atLibrary.reload().adventure.pageChoice)
        assertThrows(IllegalArgumentException::class.java) { atLibrary.applyAt(Action.ChoosePage(PageChoice.GUARDIAN)) }
    }

    @Test fun saveRetreatAndStaleFramesPreserveCostsAndExternalGains() {
        val initial = read().begin("return")
        val original = initial.adventure.battle!!
        val hit = original.copy(tick = 80, hp = 40, noxHp = 88.0, mana = 74)
        val checkpoint = initial.applyAt(Action.SaveBattle(hit)).reload()
        assertEquals(checkpoint, checkpoint.applyAt(Action.SaveBattle(original)))
        assertThrows(IllegalArgumentException::class.java) { checkpoint.applyAt(Action.Craft(fire)) }
        val next = checkpoint.applyAt(Action.Save(book.copy(id = "later")))
            .applyAt(Action.Complete(Key("later", book.date)))
        val end = next.applyAt(Action.SaveBattle(Combat.act(hit, Order.RETREAT)))
        assertEquals(82, end.profile.mana)
        assertEquals(40, end.adventure.hp)
        assertEquals(88.0, end.adventure.noxHp, 0.0)
        assertEquals(Outcome.RETREAT, end.adventure.lastReport!!.outcome)
        assertEquals(next.profile, end.profile)
    }

    @Test fun bossAndCommonHaveSeparateSinglePenaltiesAndVisibleRisk() {
        val w = read()
        assertEquals(8.0, w.lossRisk(true), 0.001)
        val protected = w.applyAt(Action.Protect)
        assertEquals(2.4, protected.lossRisk(true), 0.001)
        val safe = (1..100).map(Int::toString).first { Random(it.hashCode()).nextDouble(100.0) > 8 }
        val defeat = protected.begin(safe).defeat()
        assertEquals(39, defeat.profile.xp)
        assertEquals(96, defeat.profile.gold)
        assertEquals(10.0, defeat.profile.corruption, 0.0)
        assertEquals(70, defeat.adventure.wandDurability)
        assertEquals(15, defeat.adventure.repairCost)
        assertFalse(defeat.adventure.ward)
        assertThrows(IllegalArgumentException::class.java) { defeat.begin("another") }
        val recovered = defeat.applyAt(Action.Rest).applyAt(Action.Repair)
        assertEquals(50, recovered.adventure.hp)
        assertEquals(100, recovered.adventure.wandDurability)
        val common = w.begin("minor").defeat(boss = false)
        assertEquals(3.0, common.profile.corruption, 0.0)
        assertEquals(90, common.adventure.wandDurability)
        assertEquals(40, common.profile.xp)
        assertEquals(107, common.profile.gold)
    }

    @Test fun wandLossIsFinalAndServiceWandRequiresARealAction() {
        val risky = (1..1000).map(Int::toString).first { Random(it.hashCode()).nextDouble(100.0) < 8 }
        val lost = read().begin(risky).defeat().reload()
        assertTrue(lost.adventure.wandLost)
        assertFalse(lost.adventure.serviceWand)
        assertThrows(IllegalArgumentException::class.java) { lost.applyAt(Action.Repair) }
        val recovered = lost.applyAt(Action.Save(book.copy(id = "new")))
            .applyAt(Action.Complete(Key("new", book.date)))
        assertTrue(recovered.adventure.serviceWand)
        assertTrue(recovered.adventure.wandLost)
    }

    @Test fun chronosAffectsOnlyTimedActionsAndLiftsOnThreeDistinctSuccesses() {
        val missed = book.copy(id = "missed", time = 10 * 60, binding = true)
        val timely = List(3) { book.copy(id = it.toString(), time = 18 * 60) }
        var state = start.copy(tasks = listOf(book, missed) + timely, profile = start.profile.copy(corruption = 15.0))
            .applyAt(Action.Reconcile)
        assertEquals(3, state.adventure.chronosRemaining)
        assertEquals(27, Engine.preview(state, timely.first(), now).xp)
        assertEquals(36, Engine.preview(state, book, now).xp)
        for (task in timely) state = state.applyAt(Action.Complete(Key(task.id, task.date)))
        assertEquals(0, state.adventure.chronosRemaining)
        val undone = state.applyAt(Action.Undo(Key("0", book.date)))
        assertEquals(1, undone.adventure.chronosRemaining)
        assertEquals(0, undone.applyAt(Action.Complete(Key("0", book.date))).adventure.chronosRemaining)
    }

    @Test fun owlDamageUsesElapsedDaysAndGlobalPausesAndDeathPersists() {
        val p = start.profile.copy(corruption = 75.0, growth = mapOf(Stat.EMPATHY to 290))
        val cursed = start.copy(profile = p, adventure = Adventure(noxTickAt = now))
        val week = cursed.applyAt(Action.Reconcile, now + 7 * day)
        assertEquals(68.5, week.adventure.noxHp, 0.001)
        val dying = cursed.copy(adventure = cursed.adventure.copy(noxHp = 4.5))
        val paused = dying.applyAt(Action.Suspend(Pause("2026-03-29", "2026-03-29")))
        assertEquals(4.5, paused.applyAt(Action.Reconcile, now + day).adventure.noxHp, 0.0)
        val saved = dying.applyAt(Action.UsePotion(Potion.HEALING, true)).applyAt(Action.Reconcile, now + day)
        assertEquals(25.0, saved.adventure.noxHp, 0.0)
        val expedition = read().copy(profile = p, adventure = dying.adventure).begin("offline")
        val resumed = expedition.applyAt(Action.Reconcile, now + day).reload()
        val resumedBattle = requireNotNull(resumed.adventure.battle)
        assertFalse(resumedBattle.hasNox)
        assertFalse(Combat.available(resumedBattle, Order.SHIELD))
        val dead = dying.applyAt(Action.Reconcile, now + day).reload()
        assertEquals(now + day, dead.adventure.deathAt)
        assertEquals(dead, dead.applyAt(Action.Reconcile, now + 8 * day))
        assertThrows(IllegalArgumentException::class.java) {
            dead.applyAt(Action.UsePotion(Potion.HEALING, true), now + day)
        }
    }

    @Test fun eclipseHitsOnceUntilRecoveryBelowSixty() {
        val missed = book.copy(time = 10 * 60, binding = true)
        val w = start.copy(profile = start.profile.copy(xp = 200, corruption = 95.0),
            tasks = listOf(missed)).applyAt(Action.Reconcile)
        assertFalse(w.adventure.episodeArmed)
        assertEquals(85.0, w.adventure.noxHp, 0.0)
        assertEquals(80, w.adventure.wandDurability)
        assertEquals(2, w.entries.count { it.type == EntryType.ECLIPSE })
        assertEquals(w, w.reload().applyAt(Action.Reconcile))
        val rich = w.copy(profile = w.profile.copy(gold = 200, essence = 60))
        val recovered = rich.applyAt(Action.Purify).applyAt(Action.Purify).applyAt(Action.Purify)
        assertEquals(55.0, recovered.profile.corruption, 0.0)
        assertTrue(recovered.adventure.episodeArmed)
    }

    @Test fun delayedFramesCannotHealNoxOrRestoreAShieldAfterAnOfflineTick() {
        val p = start.profile.copy(corruption = 75.0, growth = mapOf(Stat.EMPATHY to 290))
        val weak = read().copy(profile = p, adventure = Adventure(hp = 80, noxHp = 60.0, noxTickAt = now))
            .begin("late")
        val before = requireNotNull(weak.adventure.battle)
        val resumed = weak.applyAt(Action.Reconcile, now + day).reload()
        val stale = Combat.act(before, Order.SHIELD)
        val accepted = resumed.applyAt(Action.SaveBattle(stale), now + day)
        assertEquals(55.5, accepted.adventure.noxHp, 0.0)
        assertFalse(accepted.adventure.battle!!.protectedByNox)
        val hero = accepted.applyAt(Action.SaveBattle(Combat.act(stale, Order.HEAL)), now + day)
        assertEquals(100, hero.adventure.hp)
        assertEquals(55.5, hero.adventure.noxHp, 0.0)
        val potion = Combat.act(requireNotNull(hero.adventure.battle), Order.HEAL_NOX)
        val healed = hero.applyAt(Action.SaveBattle(potion), now + day).reload()
        assertEquals(80.5, healed.adventure.noxHp, 0.0)
        assertEquals(0, healed.adventure.healingPotions)
        assertEquals(healed, healed.applyAt(Action.SaveBattle(potion), now + day))
    }

    @Test fun staleLaterTickCannotRestoreADeadCompanion() {
        val weak = read().copy(profile = start.profile.copy(corruption = 75.0),
            adventure = Adventure(noxHp = 2.0, noxTickAt = now)).begin("last")
        val stale = Combat.act(requireNotNull(weak.adventure.battle), Order.SHIELD)
        val resumed = weak.applyAt(Action.Reconcile, now + day)
        val state = resumed.applyAt(Action.SaveBattle(stale.copy(tick = 10)), now + day).reload()
        assertEquals(0.0, state.adventure.noxHp, 0.0)
        assertEquals(now + day, state.adventure.deathAt)
        val battle = requireNotNull(state.adventure.battle)
        assertFalse(battle.hasNox || battle.protectedByNox)
        assertFalse(Combat.available(battle, Order.HEAL_NOX))
    }

    @Test fun invalidSimulationFramesAreRejectedWhenValidatingSaves() {
        val w = read().begin("check")
        val b = requireNotNull(w.adventure.battle)
        for (invalid in listOf(
            b.copy(integrity = 4), b.copy(remaining = 0), b.copy(stage = Stage.WARNING, remaining = 73),
            b.copy(flash = -1), b.copy(hurt = 23), b.copy(vigor = 110f), b.copy(resonance = -1f),
            b.copy(player = Point2.ZERO), b.copy(enemy = Point2.ZERO), b.copy(noxHp = 0.0, protectedByNox = true)
        )) {
            assertThrows(IllegalArgumentException::class.java) {
                Engine.validate(w.copy(adventure = w.adventure.copy(battle = invalid)))
            }
        }
    }
}
