package it.arcanum.domain

import java.time.LocalDate

/** Single command boundary for app, notification actions and offline reconciliation. */
object Engine {
    fun level(xp: Int): Int = Economy.level(xp)
    fun threshold(level: Int): Int = Economy.threshold(level)
    fun stat(points: Int): Int = Economy.stat(points)
    fun occurs(task: Task, date: LocalDate): Boolean = Schedule.occurs(task, date)
    fun onDate(world: World, date: LocalDate): List<Key> = Schedule.onDate(world, date)
    fun due(task: Task, date: String): Long? = Schedule.due(task, date)
    /** Last valid instant on the effective civil date, including grace. */
    fun cutoff(task: Task, date: String): Long? = Schedule.cutoff(task, date)
    fun isPaused(world: World, key: Key): Boolean = Schedule.paused(world, world.progressOf(key))
    fun validate(task: Task) = Validation.task(task)
    fun validate(world: World) = Validation.world(world)

    fun streak(world: World, key: Key): Int {
        val task = world.tasks.firstOrNull { it.id == key.taskId } ?: return 0
        return Schedule.streak(world, task, key)
    }

    fun penalty(task: Task): Entry = Economy.penalty(task)

    fun isFuturePeriod(world: World, key: Key, now: Long): Boolean {
        val task = world.tasks.firstOrNull { it.id == key.taskId } ?: return false
        if (task.repeat == Repeat.NONE || (task.kind == Kind.EVENT && !task.binding)) return false
        val today = Schedule.day(now, task.zone).toString()
        val effective = world.progressOf(key).movedTo ?: key.date
        // Moving next month's habit to this morning must not grant an extra future entitlement.
        return key.date > today || effective > today
    }

    private fun World.requireStarted(key: Key, now: Long) {
        require(!isFuturePeriod(this, key, now)) {
            "Il periodo non è ancora iniziato. Potrai registrarlo dalla data prevista."
        }
    }

    fun preview(world: World, task: Task, now: Long, occurrence: Key? = null): Entry {
        val today = Schedule.day(now, task.zone)
        val date = if (task.repeat != Repeat.NONE && occurs(task, today)) today.toString() else task.date
        val key = occurrence ?: Key(task.id, date)
        val p = world.progressOf(key)
        val original = world.receipt(p)
        val expired = p.status == Status.OPEN && (cutoff(task, p.movedTo ?: key.date)?.let { now > it } == true)
        if (p.imported || task.kind == Kind.EVENT || p.status == Status.FAILED || p.late || expired ||
            original?.type == EntryType.PENALTY || Schedule.paused(world, p)) {
            return Entry(key = key, at = now, reason = "Nessun premio", xp = 0, gold = 0,
                essence = 0, stat = task.stat, growth = 0, corruption = 0.0)
        }
        if (p.status == Status.DONE && original != null) return original
        val reward = if (original == null) {
            Economy.reward(world, task, key, now, Schedule.streak(world, task, key))
        } else Economy.repeat(original, key, now, undo = false)
        return Economy.post(world.profile, reward).second
    }

    fun apply(world: World, action: Action, now: Long): World {
        // Settle already expired obligations under the previous rules, even before an edit.
        val source = if (action == Action.Reconcile) Schedule.migrateLate(world) else world
        val w = AdventureRules.advance(Schedule.reconcile(AdventureRules.migrate(source), now), now)
        return when (action) {
            is Action.Save -> w.save(action.task, now)
            is Action.Delete -> w.copy(
                tasks = w.tasks.filterNot { it.id == action.taskId },
                pauses = w.pauses.filterNot { it.taskId == action.taskId },
                progress = w.progress.filterNot { it.key.taskId == action.taskId }
            )
            is Action.Complete -> w.change(action.key) { task, p -> finish(task, p, now) }
            is Action.Undo -> w.change(action.key) { task, p -> undo(task, p, now) }
            is Action.Count -> w.change(action.key) { task, p ->
                require(task.kind == Kind.HABIT && action.amount > 0) { "Inserisci una quantità positiva per l'abitudine." }
                val previous = p.measurements[action.requestId]
                require(previous == null || previous == action.amount) { "Registrazione già presente con un altro valore." }
                if (previous != null || Schedule.paused(this, p)) return@change this
                requireStarted(p.key, now)
                require(p.count <= Int.MAX_VALUE - action.amount) { "Quantità troppo elevata." }
                val updated = p.copy(count = p.count + action.amount,
                    measurements = p.measurements + (action.requestId to action.amount))
                if (updated.count >= task.goal && p.status != Status.DONE) finish(task, updated, now)
                else put(updated)
            }
            is Action.Check -> w.change(action.key) { task, p ->
                require(action.index in task.checklist.indices) { "Voce della lista non trovata." }
                val checked = if (action.checked) p.checked + action.index else p.checked - action.index
                put(p.copy(checked = checked))
            }
            is Action.Move -> w.change(action.key) { task, p ->
                Validation.date(action.date)
                if (p.status != Status.OPEN || Schedule.paused(this, p)) return@change this
                if (task.date.isEmpty()) return@change save(task.copy(date = action.date), now)
                // Never set an enforceable deadline before the period can be completed.
                require(!task.binding || task.repeat == Repeat.NONE || action.date >= p.key.date) {
                    "Il vincolo non può scadere prima dell'inizio del periodo."
                }
                val deadline = cutoff(task, action.date)
                require(!task.binding || (deadline != null && deadline >= now)) {
                    "Scegli una scadenza vincolante ancora disponibile."
                }
                put(p.copy(movedTo = action.date.takeUnless { it == p.key.date }, snoozedUntil = null))
            }
            is Action.Snooze -> w.change(action.key) { _, p ->
                if (p.status == Status.OPEN && !Schedule.paused(this, p) && action.until > now)
                    put(p.copy(snoozedUntil = action.until)) else this
            }
            is Action.Suspend -> {
                Validation.pause(action.pause, w.tasks.mapTo(hashSetOf()) { it.id })
                if (action.pause in w.pauses) w else w.copy(pauses = w.pauses + action.pause)
            }
            is Action.Resume -> w.resume(action.pause, now)
            is Action.Configure -> {
                Validation.settings(action.settings)
                require(action.name.isNotBlank()) { "Inserisci il nome del profilo." }
                w.copy(profile = w.profile.copy(name = action.name.trim(), difficulty = action.difficulty),
                    settings = action.settings)
            }
            Action.Reconcile -> w
            else -> AdventureRules.command(w, action, now)
        }
    }

    private fun World.resume(pause: Pause, now: Long): World {
        if (pause !in pauses) return this
        val today = Schedule.day(now, profile.zone)
        if (pause.end < today.toString()) return this
        val updated = pauses.mapNotNull {
            when {
                it != pause -> it
                pause.start >= today.toString() -> null
                else -> pause.copy(end = today.minusDays(1).toString())
            }
        }
        return copy(pauses = updated)
    }

    private fun Task.sameSchedule(other: Task): Boolean =
        date == other.date && time == other.time && grace == other.grace && zone == other.zone &&
            repeat == other.repeat && interval == other.interval && weekdays == other.weekdays && until == other.until

    private fun World.save(input: Task, now: Long): World {
        validate(input)
        val old = tasks.firstOrNull { it.id == input.id }
        require(old != null || entries.none { it.key.taskId == input.id }) {
            "Questa attività è stata rimossa. Salva una nuova copia."
        }
        val newChoice = old == null || (!old.binding && input.binding)
        // New dates added to an existing series never create missed obligations in the past.
        // A text or difficulty edit, on the other hand, must not reset its activation time.
        val newSchedule = newChoice || old.archived || !input.sameSchedule(old)
        val task = input.copy(
            title = input.title.trim(),
            created = old?.created ?: now,
            revision = (old?.revision ?: 0) + 1,
            difficulty = if (newChoice) profile.difficulty else old.difficulty,
            bindingSince = when {
                !input.binding -> null
                newSchedule -> now
                else -> old.bindingSince
            }
        )
        if (task.binding && !task.archived && newSchedule) {
            if (task.repeat == Repeat.NONE) {
                val current = if (old?.repeat == Repeat.NONE) progressOf(Key(input.id, old.date))
                              else progressOf(Key(input.id, task.date))
                val effective = current.movedTo?.takeIf { old?.date == task.date } ?: task.date
                require(current.status != Status.OPEN || old?.archived == true || cutoff(task, effective) != null) {
                    "Il termine con la grazia è già passato. Scegli un altro orario o lascia la voce facoltativa."
                }
            } else {
                require(progress.none { row ->
                    row.key.taskId == task.id && row.status == Status.OPEN && row.movedTo != null &&
                        row.movedTo < row.key.date && Schedule.validKey(task, row.key) &&
                        cutoff(task, row.movedTo) != null
                }) { "Riprogramma prima le occorrenze anticipate rispetto all'inizio del periodo." }
            }
        }
        if (old == null) return copy(tasks = tasks + task)
        if (task.copy(revision = old.revision) == old) return this
        val singleMoved = old.repeat == Repeat.NONE && old.date != task.date &&
            (task.repeat == Repeat.NONE || !Schedule.validKey(task, Key(task.id, old.date)))
        val adjusted = progress.map { row ->
            if (row.key.taskId != task.id) return@map row
            val move = singleMoved && row.key.date == old.date
            val checked = if (old.checklist == task.checklist) row.checked else row.checked.mapNotNull { i ->
                val label = old.checklist.getOrNull(i) ?: return@mapNotNull null
                // With no stable checklist item ID, ambiguous duplicates must not inherit a tick.
                if (old.checklist.count { it == label } != 1) return@mapNotNull null
                task.checklist.indices.singleOrNull { task.checklist[it] == label }
            }.toSet()
            row.copy(
                key = if (move) Key(task.id, task.date) else row.key, checked = checked,
                movedTo = if (move) null else row.movedTo,
                snoozedUntil = if (move || old.time != task.time || old.zone != task.zone ||
                    old.reminders != task.reminders || task.archived) null else row.snoozedUntil
            )
        }
        require(adjusted.distinctBy { it.key }.size == adjusted.size) {
            "La data è già occupata da una precedente occorrenza della stessa attività."
        }
        return copy(tasks = tasks.map { if (it.id == task.id) task else it }, progress = adjusted)
    }

    private inline fun World.change(key: Key, operation: World.(Task, Progress) -> World): World {
        // Stale notifications must not recreate a removed occurrence.
        val task = tasks.firstOrNull { it.id == key.taskId && !it.archived } ?: return this
        if (!Schedule.validKey(task, key)) return this
        return operation(task, progressOf(key))
    }

    private fun World.put(row: Progress): World {
        val index = progress.indexOfFirst { it.key == row.key }
        return when {
            index < 0 -> copy(progress = progress + row)
            progress[index] == row -> this
            else -> copy(progress = progress.toMutableList().apply { set(index, row) })
        }
    }

    private fun World.receipt(p: Progress) = p.receiptId?.let { id -> entries.lastOrNull { it.id == id } }

    private fun World.finish(task: Task, p: Progress, now: Long): World {
        if (p.status == Status.DONE || Schedule.paused(this, p)) return this
        requireStarted(p.key, now)
        val done = p.copy(
            status = Status.DONE, snoozedUntil = null, late = p.status == Status.FAILED,
            count = if (task.kind == Kind.HABIT) maxOf(task.goal, p.count) else p.count
        )
        // A late completion is useful in the agenda but does not replace the original penalty.
        if (p.status == Status.FAILED || p.imported || task.kind == Kind.EVENT) return put(done)
        val prior = receipt(p)
        val raw = if (prior == null) Economy.reward(this, task, p.key, now, streak(this, p.key))
                  else Economy.repeat(prior, p.key, now, undo = false)
        val (updated, receipt) = Economy.post(profile, raw)
        val next = put(done.copy(receiptId = receipt.id)).copy(profile = updated, entries = entries + receipt)
        return AdventureRules.rewarded(next, task, p, receipt, now)
    }

    private fun World.undo(task: Task, p: Progress, now: Long): World {
        if (p.status != Status.DONE) return this
        val original = receipt(p)
        val open = p.copy(count = 0, status = Status.OPEN, late = false)
        if (p.late || original?.type == EntryType.PENALTY) return put(open.copy(status = Status.FAILED))
        // Appointments have no reward receipt. A task converted to an appointment may
        // retain a receipt already reversed. Both still have an enforceable deadline.
        if (original == null || entries.any { it.type == EntryType.UNDO && it.reference == original.id }) {
            return Schedule.reopened(put(open), task, open, now)
        }
        val debit = Economy.repeat(original, p.key, now, undo = true)
        val (updated, receipt) = Economy.post(profile, debit)
        val changed = put(open).copy(profile = updated, entries = entries + receipt)
        val reopened = AdventureRules.reversed(changed, original, profile.corruption, now)
        return Schedule.reopened(reopened, task, open, now)
    }
}
