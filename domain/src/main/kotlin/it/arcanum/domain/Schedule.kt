package it.arcanum.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Dates identify occurrences. Moving one changes its effective civil date, never its identity. */
internal object Schedule {
    fun day(at: Long, zone: String): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.of(zone)).toLocalDate()

    fun due(task: Task, date: String): Long? {
        val minute = task.time ?: return null
        if (date.isEmpty()) return null
        // atZone shifts nonexistent times forward by the gap and picks the first offset in overlaps.
        return LocalDate.parse(date).atTime(minute / 60, minute % 60)
            .atZone(ZoneId.of(task.zone)).toInstant().toEpochMilli()
    }

    fun cutoff(task: Task, date: String): Long? {
        if (!task.binding || task.archived) return null
        val at = (due(task, date) ?: return null) + task.grace * 60_000L
        return at.takeIf { task.bindingSince == null || at >= task.bindingSince }
    }

    private fun matches(t: Task, first: LocalDate, date: LocalDate): Boolean {
        if (date < first || t.interval < 1) return false
        val days = date.toEpochDay() - first.toEpochDay()
        return when (t.repeat) {
            Repeat.NONE -> first == date
            Repeat.DAILY -> days % t.interval == 0L &&
                (t.weekdays.isEmpty() || date.dayOfWeek.value in t.weekdays)
            Repeat.WEEKLY -> {
                val week = (days + first.dayOfWeek.value - 1) / 7
                val selected = if (t.weekdays.isEmpty()) date.dayOfWeek == first.dayOfWeek
                               else date.dayOfWeek.value in t.weekdays
                selected && week % t.interval == 0L
            }
            Repeat.MONTHLY -> {
                // Use the original day as anchor. A Jan 31 rule is Feb 28/29, then Mar 31.
                val months = ChronoUnit.MONTHS.between(first.withDayOfMonth(1), date.withDayOfMonth(1))
                months % t.interval == 0L && date.dayOfMonth == minOf(first.dayOfMonth, date.lengthOfMonth())
            }
        }
    }

    fun occurs(task: Task, date: LocalDate): Boolean {
        if (task.date.isEmpty() || (task.until != null && date > LocalDate.parse(task.until))) return false
        return matches(task, LocalDate.parse(task.date), date)
    }

    fun validKey(task: Task, key: Key): Boolean = key.taskId == task.id &&
        if (key.date.isEmpty()) task.date.isEmpty() else occurs(task, LocalDate.parse(key.date))

    private fun dates(t: Task, from: LocalDate, to: LocalDate): Sequence<LocalDate> = sequence {
        if (t.date.isEmpty()) return@sequence
        val first = LocalDate.parse(t.date)
        val last = minOf(to, t.until?.let { LocalDate.parse(it) } ?: to)
        if (t.repeat == Repeat.NONE) {
            if (first in from..last) yield(first)
            return@sequence
        }
        var date = maxOf(from, first)
        while (date <= last) {
            if (matches(t, first, date)) yield(date)
            date = date.plusDays(1)
        }
    }

    fun onDate(world: World, date: LocalDate): List<Key> {
        val iso = date.toString()
        val moves = world.progress.filter { it.movedTo != null }.groupBy { it.key.taskId }
        return buildList {
            for (task in world.tasks) {
                if (task.archived) continue
                val exceptions = moves[task.id].orEmpty()
                if (occurs(task, date) && exceptions.none { it.key.date == iso }) add(Key(task.id, iso))
                for (p in exceptions) if (p.movedTo == iso && validKey(task, p.key)) add(p.key)
            }
        }
    }

    private fun covered(world: World, key: Key, date: String): Boolean =
        date.isNotEmpty() && world.pauses.any {
            (it.taskId == null || it.taskId == key.taskId) && date >= it.start && date <= it.end
        }

    fun paused(world: World, p: Progress): Boolean =
        p.status == Status.SUSPENDED || (p.status == Status.OPEN && covered(world, p.key, p.movedTo ?: p.key.date))

    fun streak(world: World, task: Task, key: Key): Int {
        if (task.kind != Kind.HABIT || task.date.isEmpty() || key.date.isEmpty()) return 0
        val progress = world.progress.filter { it.key.taskId == key.taskId }.associateBy { it.key }
        if (progress.isEmpty()) return 0
        val first = LocalDate.parse(task.date)
        val end = task.until?.let { LocalDate.parse(it) }
        var date = LocalDate.parse(key.date)
        if (end != null && date > end) date = end
        var run = 0
        // Work backwards only as far as the first break, rather than replaying an entire history.
        while (date >= first) {
            if (matches(task, first, date)) {
                val current = Key(task.id, date.toString())
                val p = progress[current] ?: Progress(current)
                if (p.late || p.status == Status.FAILED) break
                if (p.status == Status.DONE) run++
                else if (current != key && !paused(world, p)) break
            }
            date = date.minusDays(1)
        }
        return run
    }

    private data class Deadline(val task: Task, val occurrence: Progress, val at: Long)

    private fun matured(world: World, now: Long, progress: Map<Key, Progress>): List<Deadline> {
        val moves = progress.values.filter { it.status == Status.OPEN && it.movedTo != null }
            .groupBy { it.key.taskId }
        val events = mutableListOf<Deadline>()
        for (task in world.tasks) {
            if (task.archived || !task.binding || task.time == null || task.date.isEmpty()) continue
            val grace = task.grace * 60_000L
            val since = task.bindingSince
            val after = listOfNotNull(world.reconciledAt, since).maxOrNull()
            val from = after?.let { day(it - grace, task.zone) } ?: LocalDate.parse(task.date)
            val today = day(now, task.zone)
            fun consider(p: Progress) {
                if (p.status != Status.OPEN) return
                val last = cutoff(task, p.movedTo ?: p.key.date) ?: return
                if (last < now) events.add(Deadline(task, p, last + 1))
            }
            for (date in dates(task, from, today)) {
                val key = Key(task.id, date.toString())
                val p = progress[key] ?: Progress(key)
                if (p.movedTo == null) consider(p)
            }
            // An exception can have an original date outside the window, in either direction.
            for (p in moves[task.id].orEmpty()) if (validKey(task, p.key)) consider(p)
        }
        return events.sortedWith(compareBy({ it.at }, { it.task.id }, { it.occurrence.key.date }))
    }

    // Older versions represented a late completion by retaining its penalty receipt.
    fun migrateLate(world: World): World {
        val penalties = world.entries.filter { it.type == EntryType.PENALTY }.mapTo(hashSetOf()) { it.id }
        if (penalties.isEmpty() || world.progress.none {
            it.status == Status.DONE && !it.late && it.receiptId in penalties
        }) return world
        return world.copy(progress = world.progress.map {
            if (it.status == Status.DONE && it.receiptId in penalties) it.copy(late = true) else it
        })
    }

    fun reconcile(world: World, now: Long): World {
        if (world.tasks.none { it.binding && !it.archived }) return world
        val progress = world.progress.associateByTo(linkedMapOf()) { it.key }
        val events = matured(world, now, progress)
        // Keep a day cursor so repeated reads in the same day don't produce writes.
        val today = day(now, world.profile.zone).atStartOfDay(ZoneId.of(world.profile.zone)).toInstant().toEpochMilli()
        val cursor = maxOf(world.reconciledAt ?: today, today)
        if (events.isEmpty()) return if (cursor == world.reconciledAt) world else world.copy(reconciledAt = cursor)
        return settle(world, progress, events, cursor)
    }

    /** A once-valid completion is undone now, possibly months after its original deadline.
     * Charge only the reopened occurrence. A retroactive charge could injure Nox for past days. */
    fun reopened(world: World, task: Task, p: Progress, now: Long): World {
        val last = cutoff(task, p.movedTo ?: p.key.date) ?: return world
        if (last >= now) return world
        val progress = world.progress.associateByTo(linkedMapOf()) { it.key }
        return settle(world, progress, listOf(Deadline(task, p, now)), world.reconciledAt)
    }

    private fun settle(
        world: World, progress: MutableMap<Key, Progress>, events: List<Deadline>, cursor: Long?
    ): World {
        // Keep the transaction-local ledger mutable during long offline catch-up. Only the
        // final state escapes this function. Eclipse receipts are appended in event order.
        val entries = world.entries.toMutableList()
        var current = world.copy(entries = emptyList())
        for ((task, p, at) in events) {
            val key = p.key
            if (paused(world, p)) {
                progress[key] = p.copy(status = Status.SUSPENDED, snoozedUntil = null)
            } else {
                val charge = Economy.penalty(task).copy(key = key, at = at)
                current = AdventureRules.advance(current, at)
                val before = current.profile
                val (changed, receipt) = Economy.post(before, charge)
                entries.add(receipt)
                current = AdventureRules.thresholds(current.copy(profile = changed), before.corruption, at)
                if (current.entries.isNotEmpty()) {
                    entries.addAll(current.entries)
                    current = current.copy(entries = emptyList())
                }
                progress[key] = p.copy(status = Status.FAILED, receiptId = receipt.id, snoozedUntil = null)
            }
        }
        return current.copy(progress = progress.values.toList(), entries = entries, reconciledAt = cursor)
    }
}
