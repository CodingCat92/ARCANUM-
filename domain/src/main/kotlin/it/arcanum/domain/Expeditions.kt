package it.arcanum.domain

import kotlin.math.roundToInt
import kotlin.random.Random

/** Remaining ordinary battle allowance. Story rewards and the battle's own penalties are excluded. */
fun World.battleXpAvailable(now: Long): Int {
    val cutoff = now - 168 * 3_600_000L
    var real = 0L
    var awarded = 0L
    for (entry in entries) {
        if (entry.at <= cutoff || entry.at > now) continue
        when (entry.type) {
            EntryType.REWARD, EntryType.RESTORE, EntryType.UNDO, EntryType.PENALTY -> real += entry.xp
            EntryType.EXPEDITION -> awarded += maxOf(0, entry.xp)
            else -> Unit
        }
    }
    return (3L * real / 10 - awarded).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
}

internal object Expeditions {
    fun start(w: World, command: Action.StartExpedition): World {
        val a = w.adventure
        require(command.id.isNotBlank()) { "Identità della spedizione mancante." }
        if (a.battle?.id == command.id || a.lastReport?.id == command.id ||
            w.entries.any { it.id == "expedition-" + command.id }) return w
        require(a.battle == null) { "Riprendi la spedizione già in corso." }
        require(command.training || w.hasRealCompletion) { "Completa un'attività per accedere al cortile." }
        require(command.training || a.hp > 0) { "Riposa in Accademia prima di ripartire." }
        val battle = Combat.start(w, command.id, command.training)
        return w.copy(adventure = a.copy(
            place = Place.COURTYARD, battle = battle, expeditionDifficulty = w.profile.difficulty
        ))
    }

    /** Apply only the delta since the last durable frame. Agenda changes remain authoritative. */
    fun save(w: World, b: Battle, now: Long): World {
        val a = w.adventure
        val old = a.battle ?: return w
        if (b.id != old.id || b.tick < old.tick || b == old) return w
        require(b.training == old.training && b.spell == old.spell && b.wave in old.wave..2 &&
            b.nox == old.nox && b.noxMax == old.noxMax &&
            b.maxHp == old.maxHp && b.maxMana == old.maxMana &&
            b.hp in 0..b.maxHp && b.mana in 0..b.maxMana && b.noxHp in 0.0..old.noxMax.toDouble() &&
            b.healingPotions in 0..old.healingPotions && b.manaPotions in 0..old.manaPotions) {
            "Lo stato dello scontro non corrisponde alla spedizione."
        }
        require((b.outcome == Outcome.DEFEAT) == (b.hp == 0) &&
            (b.outcome != Outcome.VICTORY || b.boss && b.enemyHp == 0)) { "Esito dello scontro incoerente." }
        val continuing = b.outcome == Outcome.ACTIVE
        val state = a.copy(battle = b.takeIf { continuing })
        val report = ExpeditionReport(b.id, b.outcome, b.training, b.wave, now)
        if (b.training) {
            return w.copy(adventure = if (continuing) state else state.copy(lastReport = report))
        }

        // Reconciliation can injure Nox without advancing the simulation clock. A later
        // frame from the old scene is not evidence of healing. Both actors share a flask
        // supply, so reserve any dose used by the mage before accepting a gain for Nox.
        val dose = Potion.HEALING.restore
        val spent = old.healingPotions - b.healingPotions
        val heroDoses = (maxOf(0, b.hp - old.hp) + dose - 1) / dose
        val owlDoses = if (old.hasNox) maxOf(0, spent - heroDoses) else 0
        val maxGain = minOf(old.noxMax - old.noxHp, owlDoses.toDouble() * dose)
        val change = b.noxHp - old.noxHp
        val stale = change > maxGain + 0.0001
        val noxHp = if (!old.hasNox) a.noxHp else a.noxHp + minOf(change, maxGain)
        val reconciled = if (!continuing) state else state.copy(battle = b.copy(
            protectedByNox = old.hasNox && (if (stale) old.protectedByNox else b.protectedByNox)
        ))
        val actor = AdventureRules.hurtNox(reconciled, noxHp, now).copy(
            hp = (a.hp + b.hp - old.hp).coerceIn(0, w.profile.maxHp),
            healingPotions = b.healingPotions, manaPotions = b.manaPotions
        )
        val profile = w.profile.copy(mana = (w.profile.mana + b.mana - old.mana).coerceIn(0, w.profile.maxMana))
        val current = w.copy(profile = profile, adventure = actor)
        return if (continuing) current else resolve(current, report, now)
    }

    private fun resolve(w: World, report: ExpeditionReport, now: Long): World {
        val p = w.profile
        var a = w.adventure
        var result = report
        var movement = Entry(
            id = "expedition-" + report.id, key = Key("courtyard", ""), at = now,
            reason = "Ritirata dal Cortile", type = EntryType.EXPEDITION,
            xp = 0, gold = 0, essence = 0, stat = Stat.WISDOM, growth = 0, corruption = 0.0
        )
        when (report.outcome) {
            Outcome.ACTIVE -> error("Lo scontro non è concluso.")
            Outcome.RETREAT -> Unit
            Outcome.VICTORY -> {
                val percent = when (a.expeditionDifficulty) {
                    Difficulty.ADEPT -> 85
                    Difficulty.MAGISTER -> 95
                    Difficulty.ARCHMAGE -> 100
                    Difficulty.HARDCORE -> 115
                }
                result = report.copy(firstVictory = !a.hasPage)
                a = a.copy(victories = a.victories + 1)
                movement = movement.copy(
                    reason = if (result.firstVictory) "Vittoria · Pagina del Primo Nome" else "Vittoria nel Cortile",
                    xp = minOf(percent, w.battleXpAvailable(now)),
                    gold = 75 * percent / 100, essence = 15 * percent / 100
                )
            }
            Outcome.DEFEAT -> {
                val boss = report.wave == 2
                val factor = when (a.expeditionDifficulty) {
                    Difficulty.ADEPT -> 0.5
                    Difficulty.MAGISTER -> 0.75
                    Difficulty.ARCHMAGE -> 1.0
                    Difficulty.HARDCORE -> 1.5
                }
                val risk = w.lossRisk(boss)
                // The expedition ID is generated once at departure and survives reloading.
                val lost = Random(report.id.hashCode()).nextDouble(100.0) < risk
                val wear = ((if (boss) 30 else 10) * factor).roundToInt()
                val remaining = if (lost) 0 else (a.wandDurability - wear).coerceAtLeast(0)
                val cap = 100 + 20 * (Engine.level(p.xp) - 1)
                movement = movement.copy(
                    reason = if (boss) "Sconfitta · Custode d’Ossidiana" else "Sconfitta · Raschiatore",
                    xp = -minOf(cap, (p.xp * (if (boss) 3 else 1).toDouble() * factor / 100).toInt()),
                    gold = -(p.gold * (if (boss) 15 else 5).toDouble() * factor / 100).toInt(),
                    corruption = (if (boss) 10 else 3) * factor
                )
                result = report.copy(lostWand = lost, durabilityLost = a.wandDurability - remaining)
                a = a.copy(
                    place = Place.HALL, wandDurability = remaining, wandLost = a.wandLost || lost,
                    ward = false, rolls = a.rolls + 1
                )
            }
        }
        val (profile, receipt) = Economy.post(p, movement)
        val final = result.copy(xp = receipt.xp, gold = receipt.gold,
            essence = receipt.essence, corruption = receipt.corruption)
        val paid = w.copy(profile = profile, entries = w.entries + receipt, adventure = a.copy(lastReport = final))
        return AdventureRules.thresholds(paid, p.corruption, now)
    }
}
