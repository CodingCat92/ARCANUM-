package it.arcanum.domain

import kotlinx.serialization.Serializable
import kotlin.math.*

enum class Outcome { ACTIVE, VICTORY, RETREAT, DEFEAT }
enum class Stage { ADVANCE, WARNING, RECOVERY, FRACTURE, CHANGE, REST }
enum class Hazard(val label: String, val ticks: Int) {
    LUNGE("Affondo", 72), SWEEP("Spazzata", 108), RITUAL("Rituale", 120)
}
enum class Order { STRIKE, SPELL, GUARD, DODGE, HEAL, MANA, HEAL_NOX, SHIELD, AIM, RETREAT }

@Serializable
data class Point2(val x: Float, val y: Float) {
    operator fun plus(v: Point2) = Point2(x + v.x, y + v.y)
    operator fun minus(v: Point2) = Point2(x - v.x, y - v.y)
    operator fun times(scale: Float) = Point2(x * scale, y * scale)
    fun length() = hypot(x, y)
    fun unit() = if (length() < 0.001f) ZERO else this * (1f / length())
    fun dot(v: Point2) = x * v.x + y * v.y
    fun bounded() = Point2(x.coerceIn(34f, 686f), y.coerceIn(42f, 478f))
    companion object { val ZERO = Point2(0f, 0f) }
}

@Serializable
data class Bolt(
    val pos: Point2, val velocity: Point2, val magic: Boolean,
    val critical: Boolean, val age: Int = 0
)

/** All combat clocks are in 1/60 s steps. No wall time or renderer state enters a save. */
@Serializable
data class Battle(
    val id: String, val training: Boolean = false, val tick: Int = 0,
    val outcome: Outcome = Outcome.ACTIVE, val wave: Int = 1, val phase: Int = 1,
    val hp: Int = 100, val maxHp: Int = 100, val mana: Int = 100, val maxMana: Int = 100,
    val nox: Boolean = true, val noxHp: Double = 100.0, val noxMax: Int = 100,
    val healingPotions: Int = 2, val manaPotions: Int = 0, val spell: Spell? = null,
    val power: Int = 20, val defense: Int = 20, val resistance: Int = 15,
    val crit: Int = 850, val damagePercent: Int = 100,
    val player: Point2 = Point2(218f, 400f), val enemy: Point2 = Point2(480f, 104f),
    val enemyHp: Int = 60, val stage: Stage = Stage.ADVANCE, val remaining: Int = 68,
    val hazard: Hazard = Hazard.LUNGE, val target: Point2 = Point2.ZERO,
    val cycle: Int = 0, val integrity: Int = 3, val immune: Boolean = false,
    val exposed: Boolean = false, val protectedByNox: Boolean = false,
    val vigor: Float = 100f, val resonance: Float = 0f, val regenDelay: Int = 0,
    val cooldown: Int = 0, val guard: Int = 0, val dash: Int = 0,
    val dashVector: Point2 = Point2.ZERO, val evading: Boolean = false,
    val aim: Point2 = Point2(0f, -1f), val locked: Boolean = true, val walking: Boolean = false,
    val bolts: List<Bolt> = emptyList(), val casts: Int = 0, val effect: String = "",
    val effectTime: Int = 0, val flash: Int = 0, val hurt: Int = 0
) {
    val boss: Boolean get() = wave == 2
    val hasNox: Boolean get() = nox && noxHp > 0
    val enemyMax: Int get() = if (boss) 360 else 60
    val enemyName: String get() = if (boss) "Custode d’Ossidiana" else "Raschiatore"
    val threat: Boolean get() = stage == Stage.WARNING && Combat.hits(this, player)
    val line: Point2 get() = (target - enemy).unit().let { if (it == Point2.ZERO) Point2(0f,1f) else it }
}

object Combat {
    const val LANE = 44f
    const val DISK = 115f
    const val ARC = 224f
    private const val GUARD = 42

    fun start(world: World, id: String, training: Boolean = false): Battle {
        val a = world.adventure
        val p = world.profile
        fun stat(s: Stat) = Engine.stat(p.growth[s] ?: 0)
        val focus = training || a.serviceWand || (!a.wandLost && a.wandDurability > 0)
        val spell = a.equipped?.takeIf { focus && it.q <= p.budget }
        val demo = Spell("Filo di brace", Element.FIRE, Form.DART, Rune.POWER)
        return Battle(
            id = id, training = training,
            hp = if (training) p.maxHp else a.hp.coerceAtMost(p.maxHp), maxHp = p.maxHp,
            mana = if (training) p.maxMana else p.mana, maxMana = p.maxMana,
            nox = training || a.bringNox, noxHp = if (training) a.noxMaxHp.toDouble() else a.noxHp,
            noxMax = a.noxMaxHp, healingPotions = if (training) 2 else a.healingPotions,
            manaPotions = if (training) 2 else a.manaPotions,
            spell = if (training) spell ?: demo else spell,
            power = (3 * stat(Stat.WISDOM) + stat(Stat.CREATIVITY)) / 2,
            defense = (6 * stat(Stat.DISCIPLINE) + 4 * stat(Stat.VITALITY)) / 5,
            resistance = (12 * stat(Stat.BALANCE) + 3 * stat(Stat.WISDOM)) / 10,
            crit = min(4000, 500 + 35 * stat(Stat.COURAGE)),
            damagePercent = when (p.difficulty) {
                Difficulty.ADEPT -> 80
                Difficulty.MAGISTER -> 95
                Difficulty.ARCHMAGE -> 100
                Difficulty.HARDCORE -> 125
            }
        )
    }

    /** The warning and hit test share the same locked geometry. */
    fun hits(b: Battle, point: Point2): Boolean {
        val v = point - b.enemy
        return when (b.hazard) {
            Hazard.LUNGE -> v.dot(b.line) >= 0f && abs(v.x * b.line.y - v.y * b.line.x) <= LANE
            Hazard.SWEEP -> v.length() <= ARC && (if (b.enemy.x < 360f) v.x else -v.x) <= v.length() * .5f
            Hazard.RITUAL -> (point - b.target).length() <= DISK
        }
    }

    private fun Battle.note(text: String) = copy(effect = text, effectTime = 52)
    private fun Battle.raise(points: Int) = copy(resonance = min(100f, resonance + points))
    private fun Battle.crack(): Battle {
        if (!boss || immune || stage == Stage.FRACTURE) return this
        if (integrity > 1) return copy(integrity = integrity - 1)
        return copy(stage = Stage.FRACTURE, integrity = 0, remaining = 240, exposed = false,
            evading = false).note("Frattura runica")
    }

    fun available(b: Battle, order: Order): Boolean {
        if (b.outcome != Outcome.ACTIVE) return false
        if (order == Order.RETREAT || order == Order.AIM) return true
        if (b.stage == Stage.REST || b.stage == Stage.CHANGE) return false
        return when (order) {
            Order.GUARD -> b.vigor >= 10f && b.guard <= 0 && b.dash == 0
            Order.DODGE -> b.vigor >= 20f && b.dash == 0 && b.guard <= 0
            Order.STRIKE -> b.cooldown == 0
            Order.SPELL -> b.cooldown == 0 && b.spell != null &&
                b.mana >= b.spell.mana && b.resonance >= b.spell.resonance
            Order.HEAL -> b.hp < b.maxHp && b.healingPotions > 0
            Order.HEAL_NOX -> b.hasNox && b.noxHp < b.noxMax && b.healingPotions > 0
            Order.MANA -> b.mana < b.maxMana && b.manaPotions > 0
            Order.SHIELD -> b.hasNox && !b.protectedByNox
        }
    }

    private fun dodgeDirection(b: Battle): Point2 {
        val side = Point2(-b.line.y, b.line.x)
        val other = side * -1f
        fun room(d: Point2) = ((b.player + d * 168f).bounded() - b.player).length()
        return if (room(side) > room(other)) side else other
    }

    fun act(b: Battle, order: Order, direction: Point2 = Point2.ZERO): Battle {
        if (!available(b, order)) return b
        return when (order) {
            Order.RETREAT -> b.copy(outcome = Outcome.RETREAT)
            Order.AIM -> b.copy(locked = !b.locked)
            Order.HEAL -> b.copy(healingPotions = b.healingPotions - 1,
                hp = min(b.hp + 25, b.maxHp)).note("Cura")
            Order.HEAL_NOX -> b.copy(healingPotions = b.healingPotions - 1,
                noxHp = min(b.noxHp + 25, b.noxMax.toDouble())).note("Gufo curato")
            Order.MANA -> b.copy(manaPotions = b.manaPotions - 1,
                mana = min(b.mana + 30, b.maxMana)).note("Mana recuperato")
            Order.SHIELD -> b.copy(protectedByNox = true).note("Protezione attiva")
            Order.GUARD -> b.copy(guard = GUARD, vigor = b.vigor - 10, regenDelay = 54)
            Order.DODGE -> b.copy(dash = 14, vigor = b.vigor - 20, regenDelay = 54,
                dashVector = if (direction.length() > .1f) direction.unit() else dodgeDirection(b),
                evading = b.evading || b.threat)
            Order.STRIKE, Order.SPELL -> {
                val magic = order == Order.SPELL
                val spell = b.spell.takeIf { magic }
                val dir = if (b.locked) (b.enemy - b.player).unit() else b.aim
                val critical = kotlin.random.Random(b.id.hashCode() xor (b.casts * 7919)).nextInt(10_000) < b.crit
                val speed = if (spell?.form == Form.SPHERE) 12f else 17f
                val projectile = Bolt(b.player, dir * speed, magic, critical)
                b.copy(casts = b.casts + 1, cooldown = if (magic) 44 else 25,
                    bolts = b.bolts + projectile, mana = b.mana - (spell?.mana ?: 0),
                    resonance = b.resonance - (spell?.resonance ?: 0))
            }
        }
    }

    private fun Battle.change(): Battle {
        val next = if (enemyHp <= 120) 3 else if (enemyHp <= 240) 2 else 1
        if (!boss || next <= phase || stage == Stage.FRACTURE) return this
        return copy(stage = Stage.CHANGE, remaining = 66, phase = next, cycle = 0,
            exposed = false, evading = false).note("Fase $next")
    }

    private fun impact(b: Battle, bolt: Bolt): Battle {
        val spell = b.spell.takeIf { bolt.magic }
        val weak = b.boss && spell != null && ((b.phase == 1 && spell.element == Element.FIRE) ||
            (b.phase == 2 && spell.element == Element.ICE))
        val scale = (if (weak) 1.5 else 1.0) * (if (bolt.critical) 1.75 else 1.0) *
            (if (b.stage == Stage.FRACTURE) 1.5 else 1.0)
        val raw = if (spell == null) 9 + b.power * .28 else spell.damage + b.power * .6
        val damage = max(1, (raw * 100 / (if (b.boss) 125 else 110) * min(scale, 3.5)).toInt())
        val interrupt = b.stage == Stage.WARNING && b.hazard == Hazard.RITUAL && !b.immune
        val opening = b.exposed && !b.immune && b.stage == Stage.RECOVERY && !bolt.magic
        val msg = when {
            interrupt -> "Interruzione"
            weak -> "Debolezza"
            bolt.critical -> "Critico"
            else -> "Colpo"
        }
        var n = b.copy(enemyHp = max(0, b.enemyHp - damage), flash = 12)
            .raise(if (interrupt) 12 else 9).note("$msg  −$damage")
        if (n.enemyHp == 0) {
            if (n.boss) return n.copy(outcome = Outcome.VICTORY, bolts = emptyList())
            return n.copy(stage = Stage.REST, remaining = 135, bolts = emptyList(),
                guard = 0, dash = 0, exposed = false, evading = false).note("Prima ondata superata")
        }
        if (interrupt) n = n.copy(stage = Stage.RECOVERY, remaining = 66, exposed = false)
        if (opening) n = n.copy(exposed = false)
        if (weak || opening || interrupt) n = n.crack()
        return n.change()
    }

    private fun resolve(b: Battle): Battle {
        val danger = b.threat
        val enemyEnd = if (b.hazard == Hazard.LUNGE)
            (b.target + b.line * 85f).bounded() else b.enemy
        var n = b.copy(stage = Stage.RECOVERY, remaining = if (b.boss) 67 else 86,
            exposed = !danger, immune = false, enemy = enemyEnd, evading = false)
        if (!danger) return if (b.evading) n.raise(5).note("Schivata") else n.note("Evitato")
        val perfect = b.guard > GUARD - 13
        if (perfect) {
            n = n.raise(15).note("Parata perfetta")
            return if (b.immune) n else n.crack()
        }
        if (b.protectedByNox && b.hasNox) {
            return n.copy(noxHp = max(0.0, b.noxHp - 12), protectedByNox = false)
                .note(if (b.noxHp <= 12) "Gufo caduto" else "Protezione  −12")
        }
        val raw = when {
            !b.boss -> 14
            b.hazard == Hazard.RITUAL -> 32
            b.hazard == Hazard.SWEEP -> 27
            else -> 24
        }
        val defense = if (b.hazard == Hazard.RITUAL) b.resistance else b.defense
        val damage = max(1, raw * b.damagePercent / (100 + defense) / (if (b.guard > 0) 4 else 1))
        if (b.guard > 0) n = n.raise(8)
        return n.copy(hp = max(0, b.hp - damage), hurt = 22,
            outcome = if (damage >= b.hp) Outcome.DEFEAT else Outcome.ACTIVE)
            .note(if (b.guard > 0) "Parata  −$damage" else "Ferita  −$damage")
    }

    private fun transition(b: Battle): Battle = when (b.stage) {
        Stage.ADVANCE -> {
            val attack = when {
                b.phase == 1 || b.cycle % 2 == 1 -> Hazard.LUNGE
                b.phase == 2 -> Hazard.SWEEP
                else -> Hazard.RITUAL
            }
            b.copy(stage = Stage.WARNING, hazard = attack, target = b.player,
                remaining = attack.ticks, cycle = b.cycle + 1, evading = false)
        }
        Stage.WARNING -> resolve(b)
        Stage.RECOVERY, Stage.CHANGE -> b.copy(stage = Stage.ADVANCE, remaining = 34, exposed = false)
        Stage.FRACTURE -> b.copy(stage = Stage.ADVANCE, remaining = 34, integrity = 3,
            immune = true, exposed = false).change()
        Stage.REST -> b.copy(wave = 2, stage = Stage.CHANGE, remaining = 65,
            enemy = Point2(480f, 104f), cycle = 0, enemyHp = 360, flash = 0)
    }

    fun step(b: Battle, direction: Point2 = Point2.ZERO): Battle {
        if (b.outcome != Outcome.ACTIVE) return b
        val movement = when {
            b.dash > 0 -> b.dashVector * 12f
            else -> direction.unit() * 3.75f
        }
        val toward = b.player - b.enemy
        val moveEnemy = b.stage == Stage.ADVANCE && toward.length() > 166f
        val delta = if (moveEnemy) toward.unit() * 2.45f else Point2.ZERO
        var n = b.copy(
            tick = b.tick + 1, remaining = b.remaining - 1,
            player = (b.player + movement).bounded(), enemy = (b.enemy + delta).bounded(),
            walking = movement != Point2.ZERO, aim = if (movement != Point2.ZERO) movement.unit() else b.aim,
            regenDelay = max(0, b.regenDelay - 1), cooldown = max(0, b.cooldown - 1),
            dash = max(0, b.dash - 1), guard = max(0, b.guard - 1),
            vigor = if (b.regenDelay == 0) min(100f, b.vigor + .2f) else b.vigor,
            resonance = if (b.threat) min(100f, b.resonance + 2.5f / 60) else b.resonance,
            flash = max(0, b.flash - 1), hurt = max(0, b.hurt - 1), effectTime = max(0, b.effectTime - 1)
        )
        if (b.bolts.isNotEmpty()) {
            val flying = mutableListOf<Bolt>()
            for (bolt in b.bolts) {
                val moved = bolt.copy(pos = bolt.pos + bolt.velocity, age = bolt.age + 1)
                val radius = if (bolt.magic && b.spell?.form == Form.SPHERE) 56f else 33f
                if ((moved.pos - n.enemy).length() <= radius) {
                    n = impact(n, moved)
                    if (n.outcome != Outcome.ACTIVE || n.stage == Stage.REST) return n
                } else if (moved.age < 80 && moved.pos.x in 0f..720f && moved.pos.y in 0f..520f) {
                    flying.add(moved)
                }
            }
            n = n.copy(bolts = flying)
        }
        return if (n.remaining <= 0) transition(n) else n
    }
}
