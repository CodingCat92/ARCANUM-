package it.arcanum.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CombatTest {
    private val fire = Spell("Filo di brace", Element.FIRE, Form.DART, Rune.POWER)
    private val mage = Battle("test", spell = fire, crit = 0)
    private val boss = mage.copy(wave = 2, enemyHp = 360, stage = Stage.RECOVERY, remaining = 55)
    private fun advance(start: Battle, steps: Int, move: Point2 = Point2.ZERO): Battle {
        var b = start
        repeat(steps) { b = Combat.step(b, move) }
        return b
    }

    private fun impact(start: Battle, magic: Boolean = true, critical: Boolean = false): Battle {
        val shot = Bolt(start.enemy, Point2.ZERO, magic, critical)
        return Combat.step(start.copy(bolts = listOf(shot)))
    }

    @Test fun demoUsesTemporaryEquipmentWithoutChangingTheProfile() {
        val world = World(adventure = Adventure(hp = 12, healingPotions = 0, manaPotions = 0))
        val demo = Combat.start(world, "d", true)
        assertTrue(demo.training)
        assertEquals(fire, demo.spell)
        assertEquals(2, demo.manaPotions)
        assertEquals(100, demo.hp)
        assertEquals(12, Combat.start(world, "d").hp)
    }

    @Test fun fireWeaknessFractureAndCriticalUseOneDefenseAndOffensiveCap() {
        assertEquals(48, 360 - impact(boss).enemyHp)
        assertEquals(32, 360 - impact(boss.copy(phase = 2)).enemyHp)
        val broken = boss.copy(stage = Stage.FRACTURE, integrity = 0)
        assertEquals(72, 360 - impact(broken).enemyHp)
        assertEquals(112, 360 - impact(broken, critical = true).enemyHp)
    }

    @Test fun lastSegmentStartsFourSecondsOfFractureAndDefersPhaseChange() {
        val cracked = impact(boss.copy(integrity = 1, enemyHp = 250))
        assertEquals(202, cracked.enemyHp)
        assertEquals(1, cracked.phase)
        assertEquals(240, cracked.remaining)
        val next = advance(cracked, 239)
        assertEquals(Stage.FRACTURE, next.stage)
        val changed = Combat.step(next)
        assertEquals(Stage.CHANGE, changed.stage)
        assertEquals(2, changed.phase)
        assertEquals(3, changed.integrity)
        assertTrue(changed.immune)
    }

    @Test fun noActionPaysTwiceAndNoPotionIsWasted() {
        val charged = boss.copy(resonance = 40f, manaPotions = 1)
        assertEquals(charged, Combat.act(charged, Order.MANA))
        assertEquals(charged, Combat.act(charged, Order.HEAL))
        val fired = Combat.act(charged, Order.SPELL)
        assertEquals(74, fired.mana)
        assertEquals(0f, fired.resonance)
        assertEquals(fired, Combat.act(fired, Order.SPELL))
        val refilled = Combat.act(fired, Order.MANA)
        assertEquals(100, refilled.mana)
        assertEquals(0, refilled.manaPotions)
        assertEquals(1, refilled.bolts.size)
    }

    @Test fun walkingEvadesLungeAndTheTargetNeverTracks() {
        val warning = advance(mage, 68)
        assertEquals(Stage.WARNING, warning.stage)
        val side = Point2(-warning.line.y, warning.line.x)
        val moved = advance(warning, 20, side)
        assertEquals(warning.target, moved.target)
        assertFalse(moved.threat)
        assertEquals(100, advance(moved, 52).hp)
        val dodged = advance(Combat.act(warning, Order.DODGE), 72)
        assertTrue(dodged.resonance >= 5f)
        assertEquals(100, dodged.hp)
        assertTrue(advance(warning, 72).hp < 100)
    }

    @Test fun perfectDefenseAddsOneSegmentOfDamageAndOneReward() {
        val strike = boss.copy(stage = Stage.WARNING, target = mage.player, remaining = 6)
        val parried = advance(Combat.act(strike, Order.GUARD), 6)
        assertEquals(2, parried.integrity)
        assertEquals(100, parried.hp)
        assertEquals(90f, parried.vigor)
        assertTrue(parried.resonance in 15f..16f)
        assertFalse(Combat.available(strike.copy(vigor = 9f), Order.GUARD))
        assertTrue(Combat.available(strike.copy(vigor = 0f), Order.STRIKE))
    }

    @Test fun noxCanFallOnlyAfterOptingIntoProtectionAndCannotBeRevivedByPotions() {
        val danger = boss.copy(noxHp = 8.5, stage = Stage.WARNING, target = mage.player, remaining = 1)
        assertEquals(8.5, Combat.step(danger).noxHp, 0.0)
        val guarded = Combat.step(Combat.act(danger, Order.SHIELD))
        assertEquals(0.0, guarded.noxHp, 0.0)
        assertEquals(100, guarded.hp)
        assertFalse(Combat.available(guarded, Order.HEAL_NOX))
    }

    @Test fun saveDuringProjectileFlightPreservesDeterministicReplay() {
        val start = advance(Combat.act(boss, Order.STRIKE), 4)
        assertTrue(start.bolts.isNotEmpty())
        val saved = Json.decodeFromString<Battle>(Json.encodeToString(start))
        assertEquals(start, saved)
        assertEquals(advance(start, 180), advance(saved, 180))
        val retreat = Combat.act(start, Order.RETREAT)
        assertEquals(Outcome.RETREAT, retreat.outcome)
        assertEquals(retreat, Combat.step(retreat))
    }

    @Test fun twoWavesAndAllPhasesCanBeBeatenWithNoMagic() {
        var b = mage.copy(spell = null, mana = 0, nox = false)
        val phases = mutableSetOf<Int>()
        repeat(6_000) {
            if (b.outcome == Outcome.ACTIVE) {
                if (b.boss) phases.add(b.phase)
                if (b.threat && b.remaining == 8) b = Combat.act(b, Order.GUARD)
                b = Combat.step(Combat.act(b, Order.STRIKE))
            }
        }
        assertEquals(setOf(1, 2, 3), phases)
        assertEquals(Outcome.VICTORY, b.outcome)
        assertEquals(0, b.mana)
        assertEquals(Outcome.DEFEAT, advance(mage, 6_000).outcome)
    }

    @Test fun ritualAndSweepHaveDifferentSafeAreas() {
        val hub = Point2(360f, 260f)
        val sweep = boss.copy(enemy = hub, stage = Stage.WARNING, hazard = Hazard.SWEEP, phase = 2)
        assertTrue(Combat.hits(sweep, hub + Point2(150f,0f)))
        assertFalse(Combat.hits(sweep, hub - Point2(150f,0f)))
        val ritual = sweep.copy(hazard = Hazard.RITUAL, target = hub, phase = 3)
        assertFalse(Combat.hits(ritual, hub + Point2(150f,0f)))
        assertTrue(Combat.hits(ritual, hub))
        assertEquals(Stage.RECOVERY, impact(ritual, magic = false).stage)
    }

    @Test fun brokenWandKeepsBaseStrikeAndServiceWandRestoresSpells() {
        val adventure = Adventure(wandDurability = 0, spells = listOf(fire), equippedName = fire.name)
        val real = Combat.start(World(adventure = adventure), "broken")
        assertNull(real.spell)
        assertTrue(Combat.available(real, Order.STRIKE))
        val recovered = Combat.start(World(adventure = adventure.copy(serviceWand = true)), "service")
        assertEquals(fire, recovered.spell)
    }

    @Test fun everyWarningPermitsWalkingToSafetyAtCornersWithoutManaOrVigor() {
        val corners = listOf(Point2(34f,42f), Point2(686f,42f), Point2(34f,478f), Point2(686f,478f))
        val directions = listOf(Point2(-1f,0f), Point2(1f,0f), Point2(0f,-1f), Point2(0f,1f))
        for (corner in corners) {
            for (hazard in Hazard.entries) {
                val warning = boss.copy(
                    player = corner, target = corner, enemy = corner + (Point2(360f,260f) - corner).unit() * 120f,
                    mana = 0, vigor = 0f, stage = Stage.WARNING, hazard = hazard, remaining = hazard.ticks
                )
                assertTrue(warning.threat)
                assertTrue("$corner / $hazard", directions.any {
                    advance(warning, hazard.ticks, it).hp == warning.hp
                })
            }
        }
    }
}
