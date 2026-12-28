package it.arcanum.domain

import kotlinx.serialization.Serializable

enum class Element(val label: String, val cost: Int) { FIRE("Fuoco", 4), ICE("Ghiaccio", 5) }
enum class Form(val label: String, val cost: Int) { DART("Dardo", 8), SPHERE("Sfera", 12) }
enum class Rune(val label: String, val cost: Int) { POWER("Potenza", 10), EFFICIENCY("Efficienza", 6) }
enum class Potion(val label: String, val gold: Int, val restore: Int) { HEALING("Pozione curativa minore", 10, 25), MANA("Pozione di mana", 16, 30) }
enum class PageChoice { REGISTER, GUARDIAN }
enum class Place { HALL, LAB, COURTYARD }

@Serializable
data class Spell(val name: String, val element: Element, val form: Form, val rune: Rune) {
    val q: Int get() = element.cost + form.cost + rune.cost
    val gold: Int get() = 4 * q
    val essence: Int get() = (3 * q + 4) / 5
    val mana: Int get() = ((40 + 4 * q) * (if (rune == Rune.EFFICIENCY) 4 else 5) + 24) / 25
    val resonance: Int get() = minOf(100, 12 + (5 * q + 3) / 4)
    val damage: Int get() = if (rune == Rune.POWER) 28 else 20
    fun sameFormula(other: Spell) = element == other.element && form == other.form && rune == other.rune
}

@Serializable
data class ExpeditionReport(
    val id: String, val outcome: Outcome, val training: Boolean, val wave: Int, val at: Long,
    val xp: Int = 0, val gold: Int = 0, val essence: Int = 0, val corruption: Double = 0.0,
    val lostWand: Boolean = false, val durabilityLost: Int = 0, val firstVictory: Boolean = false
)

@Serializable
data class Adventure(
    val prologueSeen: Boolean = false,
    val prologueSkipped: Boolean = false,
    val place: Place = Place.HALL,
    val pageChoice: PageChoice? = null,
    val victories: Int = 0,
    val hp: Int = 100,
    val noxHp: Double = 100.0,
    val noxName: String = "Nox",
    val noxXp: Int = 0,
    val deathAt: Long? = null,
    val bringNox: Boolean = true,
    val cloak: Int = 0,
    val plumage: Int = 0,
    val healingPotions: Int = 2,
    val manaPotions: Int = 0,
    val dew: Int = 0,
    val sage: Int = 0,
    val flower: Int = 0,
    val spells: List<Spell> = emptyList(),
    val equippedName: String? = null,
    val wandDurability: Int = 100,
    val wandLost: Boolean = false,
    val serviceWand: Boolean = false,
    val ward: Boolean = false,
    val chronosRemaining: Int = 0,
    val battle: Battle? = null,
    val lastReport: ExpeditionReport? = null,
    val processedRewards: Boolean = false,
    val noxTickAt: Long? = null,
    val noxXpFifths: Int = 0,
    val chronosKeys: Set<Key> = emptySet(),
    val rolls: Int = 0,
    val episodeArmed: Boolean = true,
    val expeditionDifficulty: Difficulty = Difficulty.ARCHMAGE,
    val supplyCount: Int = 0,
    val dewDebt: Int = 0,
    val sageDebt: Int = 0,
    val flowerDebt: Int = 0
) {
    val equipped: Spell? get() = spells.firstOrNull { it.name == equippedName }
    val hasPage: Boolean get() = victories > 0
    val noxLevel: Int get() = Engine.level(noxXp)
    val noxMaxHp: Int get() = 100 + 5 * (noxLevel - 1)
    val repairCost: Int get() = (48 * (100 - wandDurability) + 99) / 100
}

val Profile.maxHp: Int get() = 50 + 5 * Engine.stat(growth[Stat.VITALITY] ?: 0)
val Profile.maxMana: Int get() = Economy.maxMana(growth)
val Profile.budget: Int get() = 20 + 4 * Engine.stat(growth[Stat.CREATIVITY] ?: 0) / 5
val World.hasRealCompletion: Boolean get() {
    val reversed = entries.filter { it.type == EntryType.UNDO }.mapNotNullTo(hashSetOf()) { it.reference }
    return entries.any { (it.type == EntryType.REWARD || it.type == EntryType.RESTORE) && it.id !in reversed }
}

fun World.lossRisk(boss: Boolean): Double {
    val a = adventure
    if (a.wandLost || a.wandDurability == 0) return 0.0
    val base = if (boss) 8.0 else 0.0
    return minOf(60.0, base + 0.15 * profile.corruption + 0.2 * (100 - a.wandDurability)) *
        if (a.ward) 0.3 else 1.0
}
