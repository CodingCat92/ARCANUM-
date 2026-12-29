package it.arcanum.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class Kind(val label: String) { TASK("Attività"), HABIT("Abitudine"), EVENT("Appuntamento") }
enum class Repeat(val label: String) { NONE("Mai"), DAILY("Ogni giorno"), WEEKLY("Ogni settimana"), MONTHLY("Ogni mese") }
enum class Difficulty { ADEPT, MAGISTER, ARCHMAGE, HARDCORE }
enum class Stat(val label: String) {
    WISDOM("Sapienza"), DISCIPLINE("Disciplina"), FOCUS("Concentrazione"), VITALITY("Vitalità"),
    CREATIVITY("Creatività"), COURAGE("Coraggio"), BALANCE("Equilibrio"), EMPATHY("Empatia")
}

@Serializable
data class Task(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val kind: Kind = Kind.TASK,
    val date: String = LocalDate.now().toString(), // ISO, empty for an undated task
    val time: Int? = null, // local minute of day, task deadline or event start
    val zone: String = ZoneId.systemDefault().id,
    val duration: Int = 0, // minutes
    val repeat: Repeat = Repeat.NONE,
    val interval: Int = 1,
    val weekdays: Set<Int> = emptySet(), // ISO 1..7
    val until: String? = null, // inclusive
    val goal: Int = 1,
    val unit: String = "volte",
    val checklist: List<String> = emptyList(),
    val project: String = "",
    val notes: String = "",
    val tags: String = "",
    val grade: Int = 2, // 1..5
    val priority: Int = 0, // 0..3
    val stat: Stat = Stat.WISDOM,
    val binding: Boolean = false,
    val grace: Int = 0, // minutes
    val reminders: List<Int> = emptyList(), // minutes BEFORE time
    val archived: Boolean = false,
    val created: Long = System.currentTimeMillis(),
    val difficulty: Difficulty = Difficulty.ARCHMAGE,
    val revision: Int = 0,
    val bindingSince: Long? = null // never charge obligations predating an explicit commitment
)
@Serializable
data class Profile(
    val name: String = "Apprendista",
    val difficulty: Difficulty = Difficulty.ARCHMAGE,
    val xp: Int = 0, val gold: Int = 100, val essence: Int = 20, val mana: Int = 100,
    val corruption: Double = 0.0, val growth: Map<Stat, Int> = emptyMap(),
    val bestLevel: Int = 1,
    val zone: String = ZoneId.systemDefault().id,
    val debt: Debt = Debt()
)

// Quantities already spent when a completion was reversed. They offset future rewards only.
@Serializable
data class Debt(
    val xp: Int = 0, val gold: Int = 0, val essence: Int = 0, val mana: Int = 0,
    val growth: Map<Stat, Int> = emptyMap()
)
@Serializable
data class Settings(
    val simple: Boolean = false, val notifications: Boolean = true,
    val exact: Boolean = false, val quietStart: Int? = null, val quietEnd: Int? = null,
    val reducedMotion: Boolean = false, val eco: Boolean = false
) {
    val simplifyEffects: Boolean get() = reducedMotion || eco
}
@Serializable
data class Pause(val start: String, val end: String, val taskId: String? = null)
@Serializable
data class Key(val taskId: String, val date: String) // original ISO date, "" for undated
enum class Status { OPEN, DONE, FAILED, SUSPENDED }
@Serializable
data class Progress(
    val key: Key,
    val status: Status = Status.OPEN,
    val count: Int = 0,
    val checked: Set<Int> = emptySet(),
    val snoozedUntil: Long? = null,
    val movedTo: String? = null,
    val receiptId: String? = null, // retained when reopened, so editing cannot change the reward
    val measurements: Map<String, Int> = emptyMap(),
    val imported: Boolean = false,
    // Kept even when a calendar-only import discards the original penalty receipt.
    val late: Boolean = false
)

enum class EntryType { REWARD, PENALTY, UNDO, RESTORE, MAGIC, EXPEDITION, ECLIPSE }

// Exact entitlement, including any part that settled outstanding debt.
@Serializable
data class Award(
    val xp: Int, val gold: Int, val essence: Int, val growth: Int, val mana: Int
)
@Serializable
data class Entry(
    val id: String = UUID.randomUUID().toString(),
    val key: Key, val at: Long, val reason: String,
    val xp: Int, val gold: Int, val essence: Int,
    val stat: Stat, val growth: Int, val corruption: Double,
    val mana: Int = 0, val grossXp: Int = 0,
    val type: EntryType = EntryType.REWARD, val reference: String? = null,
    val version: Int = 1, val reward: Award? = null
)
@Serializable
data class World(
    val profile: Profile = Profile(),
    val settings: Settings = Settings(),
    val tasks: List<Task> = emptyList(),
    val progress: List<Progress> = emptyList(),
    val entries: List<Entry> = emptyList(),
    val pauses: List<Pause> = emptyList(),
    val reconciledAt: Long? = null,
    val adventure: Adventure = Adventure()
) {
    fun progressOf(key: Key): Progress = progress.firstOrNull { it.key == key } ?: Progress(key)
}

sealed interface Action {
    data class Save(val task: Task) : Action
    data class Delete(val taskId: String) : Action
    data class Complete(val key: Key) : Action
    data class Undo(val key: Key) : Action
    data class Check(val key: Key, val index: Int, val checked: Boolean) : Action
    data class Count(val key: Key, val amount: Int, val requestId: String = UUID.randomUUID().toString()) : Action
    data class Move(val key: Key, val date: String) : Action
    data class Suspend(val pause: Pause) : Action
    data class Resume(val pause: Pause) : Action
    data class Snooze(val key: Key, val until: Long) : Action
    data class Configure(val name: String, val difficulty: Difficulty, val settings: Settings) : Action
    data object Reconcile : Action

    data class Prologue(val skip: Boolean = false) : Action
    data class Visit(val place: Place) : Action
    data class ChoosePage(val choice: PageChoice) : Action
    data class Customize(val noxName: String, val cloak: Int, val plumage: Int, val bringNox: Boolean) : Action
    data class Craft(val spell: Spell) : Action
    data class RenameSpell(val oldName: String, val name: String) : Action
    data class Equip(val name: String) : Action
    data class Brew(val potion: Potion, val requestId: String = UUID.randomUUID().toString()) : Action
    data class UsePotion(val potion: Potion, val forNox: Boolean = false, val requestId: String = UUID.randomUUID().toString()) : Action
    data class StartExpedition(val training: Boolean = false, val id: String = UUID.randomUUID().toString()) : Action
    data class SaveBattle(val battle: Battle) : Action
    data object Rest : Action
    data object Repair : Action
    data object Protect : Action
    data object Purify : Action
}
