package it.arcanum.domain

import kotlin.math.roundToInt

/** Changes to the academy, its inventory and the protagonist commit with the agenda receipt. */
internal object AdventureRules {
    private const val DAY = 86_400_000L

    private fun Adventure.withHealth(value: Double, now: Long): Adventure {
        val hp = if (deathAt == null) (value.coerceIn(0.0, noxMaxHp.toDouble()) * 1_000).roundToInt() / 1_000.0
                 else 0.0
        // A stored expedition must not revive an owl that died while the app was closed.
        // Training uses a separate simulated companion and never commits its health.
        val active = battle?.let {
            if (it.training) it else it.copy(
                noxHp = minOf(hp, it.noxMax.toDouble()), protectedByNox = it.protectedByNox && it.nox && hp > 0
            )
        }
        return if (hp > 0) copy(noxHp = hp, battle = active)
        else copy(noxHp = 0.0, deathAt = deathAt ?: now, bringNox = false, noxTickAt = null, battle = active)
    }

    /** Old agenda-only saves already contain the authoritative activity receipts. */
    fun migrate(w: World): World {
        if (w.adventure.processedRewards || w.entries.none { it.type == EntryType.REWARD }) return w
        return supplies(w)
    }

    private fun supplies(w: World): World {
        val a = w.adventure
        // A restored occurrence keeps the day of its first award across edits and zone changes.
        val creditedDays = mutableMapOf<String, Long>()
        val reversed = hashSetOf<String>()
        for (e in w.entries) {
            when (e.type) {
                EntryType.REWARD -> creditedDays[e.id] = Schedule.day(e.at, w.profile.zone).toEpochDay()
                EntryType.RESTORE -> creditedDays[e.id] = creditedDays[e.reference]
                    ?: Schedule.day(e.at, w.profile.zone).toEpochDay()
                EntryType.UNDO -> e.reference?.let { reversed.add(it) }
                else -> Unit
            }
        }
        val dates = mutableSetOf<Long>()
        var fifths = 0L
        for (e in w.entries) {
            val date = creditedDays[e.id] ?: continue
            if (e.id in reversed) continue
            dates.add(date)
            fifths += (e.reward?.xp ?: e.xp).coerceAtLeast(0)
        }
        val delta = dates.size - a.supplyCount
        // Already brewed ingredients can be offset by a subsequent restoration only once.
        val dew = a.dew - a.dewDebt + 2 * delta
        val sage = a.sage - a.sageDebt + delta
        val flower = a.flower - a.flowerDebt + delta
        val alive = a.deathAt == null
        val next = a.copy(
            dew = maxOf(0, dew), sage = maxOf(0, sage), flower = maxOf(0, flower),
            dewDebt = maxOf(0, -dew), sageDebt = maxOf(0, -sage), flowerDebt = maxOf(0, -flower),
            supplyCount = dates.size, processedRewards = true,
            noxXp = if (alive) (fifths / 5).coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else a.noxXp,
            noxXpFifths = if (alive) (fifths % 5).toInt() else a.noxXpFifths,
            hp = minOf(a.hp, w.profile.maxHp)
        )
        return w.copy(adventure = next.copy(noxHp = minOf(next.noxHp, next.noxMaxHp.toDouble())))
    }

    fun rewarded(w: World, task: Task, p: Progress, entry: Entry, now: Long): World {
        val ready = supplies(w)
        val a = ready.adventure
        val due = Schedule.due(task, p.movedTo ?: p.key.date)
        val timely = due != null && now <= due && p.key !in a.chronosKeys && a.chronosRemaining > 0
        val k = w.profile.corruption
        return ready.copy(adventure = a.copy(
            chronosRemaining = if (timely) a.chronosRemaining - 1 else a.chronosRemaining,
            chronosKeys = if (timely) a.chronosKeys + p.key else a.chronosKeys,
            serviceWand = a.serviceWand || (entry.type == EntryType.REWARD && (a.wandLost || a.wandDurability == 0)),
            episodeArmed = a.episodeArmed || k < 60,
            noxTickAt = a.noxTickAt.takeIf { k >= 40 }
        ))
    }

    fun reversed(w: World, original: Entry, before: Double, now: Long): World {
        val next = supplies(w)
        val a = next.adventure
        val adjusted = if (original.key !in a.chronosKeys) next else next.copy(adventure = a.copy(
            chronosRemaining = minOf(3, a.chronosRemaining + 1), chronosKeys = a.chronosKeys - original.key
        ))
        return thresholds(adjusted, before, now)
    }

    /** Calendar pauses protect the companion from all covered 24h ticks, even when offline. */
    fun advance(w: World, now: Long): World {
        val a = w.adventure
        if (a.deathAt != null) return w
        val base = when {
            w.profile.corruption >= 100 -> 15
            w.profile.corruption >= 80 -> 10
            w.profile.corruption >= 60 -> 5
            w.profile.corruption >= 40 -> 2
            else -> return if (a.noxTickAt == null) w else w.copy(adventure = a.copy(noxTickAt = null))
        }
        val last = a.noxTickAt ?: return w.copy(adventure = a.copy(noxTickAt = now))
        if (now < last || now - last < DAY) return w
        val empathy = Engine.stat(w.profile.growth[Stat.EMPATHY] ?: 0)
        val damage = base * (1.0 - minOf(0.5, empathy * 0.005))
        var state = a
        var tick = last
        while (now - tick >= DAY && state.deathAt == null) {
            tick += DAY
            val date = Schedule.day(tick, w.profile.zone).toString()
            if (w.pauses.none { it.taskId == null && date in it.start..it.end }) {
                state = state.withHealth(state.noxHp - damage, tick)
            }
        }
        return w.copy(adventure = state.copy(noxTickAt = tick.takeIf { state.deathAt == null }))
    }

    /** Activation is edge-triggered. A new eclipse requires a return below 60. */
    fun thresholds(w: World, previous: Double, at: Long): World {
        val p = w.profile
        val k = p.corruption
        var a = w.adventure.copy(
            hp = minOf(w.adventure.hp, p.maxHp),
            noxTickAt = if (k >= 40 && w.adventure.deathAt == null) w.adventure.noxTickAt ?: at else null,
            episodeArmed = w.adventure.episodeArmed || k < 60
        )
        if (previous < 20 && k >= 20 && a.chronosRemaining == 0) {
            a = a.copy(chronosRemaining = 3, chronosKeys = emptySet())
        }
        if (previous >= 100 || k < 100 || !a.episodeArmed) return w.copy(adventure = a)
        val cap = 100 + 20 * (Engine.level(p.xp) - 1)
        val xpLoss = minOf(p.xp / 20, cap)
        val goldLoss = p.gold / 10
        var profile = p.copy(xp = p.xp - xpLoss, gold = p.gold - goldLoss)
        val entries = w.entries.toMutableList()
        // The prototype targets two named stats, preserving the floor at level 5.
        for (stat in listOf(Stat.WISDOM, Stat.DISCIPLINE)) {
            val old = profile.growth[stat] ?: 0
            val target = (Engine.stat(old) - 2).coerceAtLeast(5)
            val new = maxOf(-70, target * (target - 1) - 90)
            val growth = profile.growth + (stat to new)
            val mana = minOf(profile.mana, Economy.maxMana(growth))
            entries.add(Entry(
                key = Key("eclipse", ""), at = at, reason = "Eclissi arcana", type = EntryType.ECLIPSE,
                xp = if (stat == Stat.WISDOM) -xpLoss else 0,
                gold = if (stat == Stat.WISDOM) -goldLoss else 0,
                mana = mana - profile.mana, essence = 0, stat = stat, growth = new - old, corruption = 0.0
            ))
            profile = profile.copy(growth = growth, mana = mana)
        }
        a = a.withHealth(a.noxHp - 15, at).copy(
            episodeArmed = false, wandDurability = maxOf(0, a.wandDurability - 20),
            chronosRemaining = 3, chronosKeys = emptySet()
        )
        return w.copy(profile = profile, adventure = a, entries = entries)
    }

    fun command(w: World, action: Action, now: Long): World {
        val a = w.adventure
        return when (action) {
            is Action.Prologue -> w.copy(adventure = a.copy(prologueSeen = true, prologueSkipped = action.skip))
            is Action.Visit -> w.copy(adventure = a.copy(place = action.place))
            is Action.ChoosePage -> {
                require(a.hasPage) { "Sconfiggi il Custode per ritrovare la pagina." }
                require(a.pageChoice == null || a.pageChoice == action.choice) { "La pagina è già stata affidata." }
                w.copy(adventure = a.copy(pageChoice = action.choice))
            }
            is Action.StartExpedition -> Expeditions.start(w, action)
            is Action.SaveBattle -> Expeditions.save(w, action.battle, now)
            else -> {
                require(a.battle == null) { "Concludi la spedizione prima di modificare la dotazione." }
                laboratory(w, action, now)
            }
        }
    }

    private fun laboratory(w: World, action: Action, now: Long): World {
        val a = w.adventure
        val p = w.profile
        fun spend(updated: Adventure, reason: String, gold: Int = 0, essence: Int = 0,
                  mana: Int = 0, purify: Double = 0.0, id: String? = null): World {
            require(p.gold >= gold && p.essence >= essence) { "Oro o essenza insufficienti." }
            val change = Entry(
                key = Key("laboratory", ""), at = now, reason = reason, type = EntryType.MAGIC,
                xp = 0, gold = -gold, essence = -essence, mana = mana, stat = Stat.WISDOM,
                growth = 0, corruption = -purify
            )
            val (profile, receipt) = Economy.post(p, change)
            return w.copy(profile = profile, adventure = updated, entries = w.entries + receipt.copy(id = id ?: receipt.id))
        }
        fun checkName(name: String, except: String? = null) {
            require(name.length in 1..40) { "Inserisci un nome di massimo 40 caratteri." }
            require(a.spells.none { it.name != except && it.name.equals(name, ignoreCase = true) }) {
                "Questo nome è già nel Grimorio."
            }
        }
        return when (action) {
            is Action.Customize -> {
                require(action.noxName.isNotBlank() && action.cloak in 0..2 && action.plumage in 0..2) {
                    "Scegli un nome e una variante disponibili."
                }
                w.copy(adventure = a.copy(noxName = action.noxName.trim(), cloak = action.cloak,
                    plumage = action.plumage, bringNox = action.bringNox && a.deathAt == null))
            }
            is Action.Craft -> {
                val spell = action.spell.copy(name = action.spell.name.trim())
                if (spell in a.spells) return w
                checkName(spell.name)
                require(a.spells.none(spell::sameFormula)) { "La formula è già nel Grimorio. Puoi rinominarla." }
                require(spell.q <= p.budget) { "Creatività insufficiente per questa formula." }
                spend(a.copy(spells = a.spells + spell, equippedName = spell.name),
                    "Creazione di un incantesimo", spell.gold, spell.essence)
            }
            is Action.RenameSpell -> {
                val name = action.name.trim()
                require(a.spells.any { it.name == action.oldName }) { "Incantesimo non trovato." }
                checkName(name, action.oldName)
                w.copy(adventure = a.copy(
                    spells = a.spells.map { if (it.name == action.oldName) it.copy(name = name) else it },
                    equippedName = if (a.equippedName == action.oldName) name else a.equippedName
                ))
            }
            is Action.Equip -> {
                val spell = requireNotNull(a.spells.firstOrNull { it.name == action.name }) { "Incantesimo non trovato." }
                require(spell.q <= p.budget) { "Creatività insufficiente per equipaggiare questa magia." }
                w.copy(adventure = a.copy(equippedName = spell.name))
            }
            is Action.Brew -> {
                val id = "brew-" + action.requestId
                if (w.entries.any { it.id == id }) return w
                val healing = action.potion == Potion.HEALING
                require(a.dew > 0 && (if (healing) a.sage else a.flower) > 0) { "Ingredienti insufficienti." }
                val inventory = if (healing) a.copy(dew = a.dew - 1, sage = a.sage - 1,
                    healingPotions = a.healingPotions + 1) else a.copy(dew = a.dew - 1,
                    flower = a.flower - 1, manaPotions = a.manaPotions + 1)
                spend(inventory, action.potion.label, gold = action.potion.gold, id = id)
            }
            is Action.UsePotion -> {
                val id = "use-" + action.requestId
                if (w.entries.any { it.id == id }) return w
                val healing = action.potion == Potion.HEALING
                val dose = action.potion.restore
                require((if (healing) a.healingPotions else a.manaPotions) > 0) { "Pozione esaurita." }
                when {
                    action.forNox -> {
                        require(healing && a.noxHp > 0 && a.noxHp < a.noxMaxHp) { "Il gufo non può ricevere la cura." }
                        spend(a.withHealth(a.noxHp + dose, now).copy(healingPotions = a.healingPotions - 1),
                            "Cura del famiglio", id = id)
                    }
                    healing -> {
                        require(a.hp < p.maxHp) { "La salute è già al massimo." }
                        spend(a.copy(hp = minOf(p.maxHp, a.hp + dose), healingPotions = a.healingPotions - 1),
                            "Cura del mago", id = id)
                    }
                    else -> {
                        require(p.mana < p.maxMana) { "Il mana è già al massimo." }
                        spend(a.copy(manaPotions = a.manaPotions - 1), "Recupero di mana", mana = dose, id = id)
                    }
                }
            }
            Action.Rest -> w.copy(adventure = a.copy(hp = maxOf(a.hp, p.maxHp / 2)))
            Action.Repair -> {
                require(!a.wandLost && a.wandDurability < 100) { "La bacchetta non richiede una riparazione o è perduta." }
                spend(a.copy(wandDurability = 100, serviceWand = false), "Riparazione bacchetta", gold = a.repairCost)
            }
            Action.Protect -> {
                require(!a.ward && !a.wandLost && a.wandDurability > 0) { "Protezione non applicabile." }
                spend(a.copy(ward = true), "Protezione della bacchetta", essence = 10)
            }
            Action.Purify -> {
                require(p.corruption > 0) { "Nessuna corruzione da purificare." }
                val result = spend(a, "Purificazione minore", gold = 40, essence = 10, purify = 15.0)
                thresholds(result, p.corruption, now)
            }
            else -> error("Comando del laboratorio sconosciuto.")
        }
    }

    fun hurtNox(a: Adventure, value: Double, now: Long): Adventure = a.withHealth(value, now)

    fun validate(w: World) {
        val a = w.adventure
        require(a.hp >= 0 && a.noxHp in 0.0..a.noxMaxHp.toDouble() && a.noxXp >= 0 &&
            a.chronosRemaining in 0..3 && a.wandDurability in 0..100 && a.victories >= 0 &&
            (a.pageChoice == null || a.hasPage) && a.noxName.isNotBlank() &&
            (a.deathAt == null) == (a.noxHp > 0)) { "Stato del Regno non valido." }
        require(listOf(a.sage, a.flower, a.dew, a.healingPotions, a.manaPotions, a.supplyCount,
            a.dewDebt, a.sageDebt, a.flowerDebt).all { it >= 0 }) { "Scorte non valide." }
        require(a.spells.size <= 8 && a.spells.all { it.name.isNotBlank() && it.name.length <= 40 } &&
            a.spells.distinctBy { it.name.lowercase() }.size == a.spells.size &&
            a.spells.distinctBy { Triple(it.element, it.form, it.rune) }.size == a.spells.size &&
            (a.equippedName == null || a.equipped != null)) { "Grimorio non valido." }
        a.battle?.let {
            require(it.outcome == Outcome.ACTIVE && it.id.isNotBlank() && it.tick >= 0 &&
                it.wave in 1..2 && it.phase in 1..3 && it.hp in 1..it.maxHp && it.mana in 0..it.maxMana &&
                it.noxHp in 0.0..it.noxMax.toDouble() && it.healingPotions >= 0 && it.manaPotions >= 0 &&
                it.bolts.size <= 20 && it.enemyHp in 0..it.enemyMax &&
                it.integrity in 0..3 && it.remaining in 1..240 &&
                (it.stage != Stage.WARNING || it.remaining <= it.hazard.ticks) &&
                it.flash in 0..12 && it.hurt in 0..22 && it.vigor in 0f..100f && it.resonance in 0f..100f &&
                it.player == it.player.bounded() && it.enemy == it.enemy.bounded() &&
                (!it.protectedByNox || it.hasNox)) { "Scontro non valido." }
        }
    }
}
