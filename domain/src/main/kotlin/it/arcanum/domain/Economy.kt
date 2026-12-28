package it.arcanum.domain

import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Version 1 of the productivity rules. Receipts contain applied, not theoretical, deltas. */
internal object Economy {
    private data class Grade(
        val xp: Int, val gold: Int, val pc: Int, val purify: Double,
        val lossXp: Int, val lossGold: Int, val lossPc: Int, val corruption: Int
    )

    private val grades = listOf(
        Grade(10, 3, 1, 0.5, 8, 2, 1, 2),
        Grade(20, 6, 2, 1.0, 16, 5, 2, 3),
        Grade(40, 12, 4, 1.5, 32, 10, 3, 5),
        Grade(75, 22, 7, 2.5, 60, 18, 5, 8),
        Grade(150, 45, 15, 4.0, 120, 36, 10, 12)
    )

    fun level(xp: Int) = ((sqrt(81.0 + 0.4 * xp.coerceAtLeast(0)) - 7) / 2).toInt()

    fun threshold(level: Int): Int {
        require(level >= 1) { "Livello non valido." }
        // Avoid overflow even for the level after the last representable XP total.
        val l = level.coerceAtMost(15_000).toLong()
        return (10 * (l - 1) * (l + 8)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun stat(points: Int) = ((1 + sqrt(361.0 + 4.0 * points.coerceAtLeast(-70))) / 2).toInt()

    fun maxMana(points: Map<Stat, Int>) =
        50 + 3 * stat(points[Stat.WISDOM] ?: 0) + 2 * stat(points[Stat.FOCUS] ?: 0)

    fun penalty(task: Task): Entry {
        val grade = grades[task.grade - 1]
        val factor = when (task.difficulty) {
            Difficulty.ADEPT -> 0.5
            Difficulty.MAGISTER -> 0.75
            Difficulty.ARCHMAGE -> 1.0
            Difficulty.HARDCORE -> 1.5
        }
        return Entry(
            key = Key(task.id, task.date), at = 0, reason = "Scadenza mancata",
            xp = -(grade.lossXp * factor).roundToInt(), gold = -(grade.lossGold * factor).roundToInt(),
            essence = 0, stat = task.stat, growth = -(grade.lossPc * factor).roundToInt(),
            corruption = grade.corruption * factor, type = EntryType.PENALTY
        )
    }

    /** Sum marginal brackets before rounding. Settled rewards reserve the original daily quota. */
    internal fun daily(raw: Long): Long =
        (100 * raw.coerceAtMost(300) + 75 * (raw - 300).coerceIn(0, 300) +
            40 * (raw - 600).coerceIn(0, 400) + 15 * (raw - 1_000).coerceAtLeast(0)) / 100

    fun reward(world: World, task: Task, key: Key, now: Long, series: Int): Entry {
        val grade = grades[task.grade - 1]
        val zone = ZoneId.of(world.profile.zone)
        val day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val before = world.entries.sumOf { if (it.at in start until end) it.grossXp.toLong() else 0L }

        // Integer arithmetic preserves exact boundaries (for example 75 * 1.2).
        val kQuarters = (world.profile.corruption * 4).roundToInt()
        val priority = 10L + task.priority
        val streak = 100L + series.coerceIn(0, 20)
        val chronos = if (task.time != null && world.adventure.chronosRemaining > 0) 75 else 100
        val gross = (grade.xp * priority * streak * (1_000 - kQuarters) * chronos / 100_000_000).toInt()
        val xp = (daily(before + gross) - daily(before)).toInt()
        return Entry(
            key = key, at = now, reason = "Completamento",
            xp = xp, gold = grade.gold, essence = grade.pc, stat = task.stat, growth = grade.pc,
            corruption = -grade.purify, grossXp = gross, mana = 2 * grade.pc
        )
    }

    fun repeat(original: Entry, key: Key, now: Long, undo: Boolean): Entry {
        val award = original.reward ?: Award(
            original.xp, original.gold, original.essence, original.growth, original.mana
        )
        val sign = if (undo) -1 else 1
        return Entry(
            key = key, at = now, reason = if (undo) "Annullamento" else "Ripristino",
            xp = sign * award.xp, gold = sign * award.gold, essence = sign * award.essence,
            stat = original.stat, growth = sign * award.growth, corruption = sign * original.corruption,
            mana = sign * award.mana, reference = original.id,
            type = if (undo) EntryType.UNDO else EntryType.RESTORE
        )
    }

    /** A lost reward can expose a debt. A penalty can only take the available balance. */
    private data class Balance(val value: Int, val debt: Int)

    private fun settle(value: Int, debt: Int, delta: Int, type: EntryType, floor: Int = 0): Balance {
        if (type == EntryType.PENALTY) return Balance((value + delta).coerceAtLeast(floor), debt)
        val available = value.toLong() - debt + delta
        require(available <= Int.MAX_VALUE && floor - available <= Int.MAX_VALUE) {
            "La variazione supera il limite del saldo."
        }
        return Balance(available.coerceAtLeast(floor.toLong()).toInt(), (floor - available).coerceAtLeast(0).toInt())
    }

    fun post(p: Profile, entry: Entry): Pair<Profile, Entry> {
        val prior = p.debt
        val stat = entry.stat
        val pcBefore = p.growth[stat] ?: 0
        val pc = settle(pcBefore, prior.growth[stat] ?: 0, entry.growth, entry.type, -70)
        val growth = if (pc.value == 0) p.growth - stat else p.growth + (stat to pc.value)
        val debts = if (pc.debt == 0) prior.growth - stat else prior.growth + (stat to pc.debt)
        val xp = settle(p.xp, prior.xp, entry.xp, entry.type)
        val gold = settle(p.gold, prior.gold, entry.gold, entry.type)
        val essence = settle(p.essence, prior.essence, entry.essence, entry.type)
        val mana = settle(p.mana, prior.mana, entry.mana, entry.type)
        val updated = p.copy(
            xp = xp.value, gold = gold.value, essence = essence.value,
            mana = mana.value.coerceAtMost(maxMana(growth)),
            corruption = (p.corruption + entry.corruption).coerceIn(0.0, 100.0),
            growth = growth, bestLevel = maxOf(p.bestLevel, level(p.xp), level(xp.value)),
            debt = Debt(xp.debt, gold.debt, essence.debt, mana.debt, debts)
        )
        val award = when (entry.type) {
            EntryType.REWARD, EntryType.RESTORE -> Award(
                entry.xp, entry.gold, entry.essence, entry.growth,
                updated.mana - p.mana + prior.mana - mana.debt
            )
            else -> null
        }
        val receipt = entry.copy(
            xp = updated.xp - p.xp, gold = updated.gold - p.gold, essence = updated.essence - p.essence,
            growth = pc.value - pcBefore, mana = updated.mana - p.mana,
            corruption = updated.corruption - p.corruption, reward = award
        )
        return updated to receipt
    }
}
