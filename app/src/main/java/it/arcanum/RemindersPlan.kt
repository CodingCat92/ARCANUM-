package it.arcanum

import it.arcanum.domain.Engine
import it.arcanum.domain.Key
import it.arcanum.domain.Progress
import it.arcanum.domain.Repeat
import it.arcanum.domain.Settings
import it.arcanum.domain.Status
import it.arcanum.domain.Task
import it.arcanum.domain.World
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** An alert targets an original occurrence, even if its civil date has changed. */
internal data class Reminder(
    val task: Task, val key: Key, val due: Long, val at: Long, val expired: Boolean,
    val cutoff: Long?
) {
    fun canSnooze(now: Long) = !expired && (cutoff == null || now + 600_000L <= cutoff)

    val tag: String by lazy {
        val token = listOf(key.taskId, key.date, task.revision, due, at).joinToString("/")
        "arcanum/" + UUID.nameUUIDFromBytes(token.encodeToByteArray())
    }
}

internal data class ReminderPlan(val ready: List<Reminder>, val next: Long?) {
    companion object {
        private const val DAY = 86_400_000L

        // Quiet hours follow the device. Occurrences use the zone stored on the task.
        private fun audible(at: Long, settings: Settings, device: ZoneId): Long {
            val start = settings.quietStart ?: return at
            val end = settings.quietEnd ?: return at
            val time = Instant.ofEpochMilli(at).atZone(device)
            val minute = time.hour * 60 + time.minute
            val quiet = if (start > end) minute >= start || minute < end else minute in start until end
            if (!quiet) return at
            val day = if (minute >= end) time.toLocalDate().plusDays(1) else time.toLocalDate()
            return day.atTime(end / 60, end % 60).atZone(device).toInstant().toEpochMilli()
        }

        fun build(world: World, now: Long, device: ZoneId = ZoneId.systemDefault()): ReminderPlan {
            if (!world.settings.notifications) return ReminderPlan(emptyList(), null)
            val progress = world.progress.associateBy { it.key }
            val changed = progress.values.filter { it.movedTo != null || it.snoozedUntil != null }
                .groupBy { it.key.taskId }
            val ready = mutableListOf<Reminder>()
            var next: Long? = null
            fun schedule(at: Long) { next = minOf(next ?: at, at) }

            for (task in world.tasks) {
                if (task.archived || task.time == null || task.date.isEmpty() || task.reminders.isEmpty()) continue
                val zone = ZoneId.of(task.zone)
                val dates = mutableSetOf<String>()
                if (Engine.occurs(task, LocalDate.parse(task.date))) dates.add(task.date)
                if (task.repeat != Repeat.NONE) {
                    // Expand a short window per offset. A multi-week advance reminder can
                    // refer to an occurrence well outside the next week of the calendar.
                    for (lead in task.reminders) {
                        val civil = Instant.ofEpochMilli(now + lead * 60_000L).atZone(zone).toLocalDate()
                        for (delta in -2L..8L) {
                            val date = civil.plusDays(delta)
                            if (Engine.occurs(task, date)) dates.add(date.toString())
                        }
                    }
                    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                    if (task.until == null || LocalDate.parse(task.until) > today.plusDays(7)) {
                        schedule(now + 7 * DAY)
                    }
                }
                // Do not lose a moved occurrence whose original date is outside the window.
                for (p in changed[task.id].orEmpty()) {
                    if (p.key.date.isNotEmpty() && Engine.occurs(task, LocalDate.parse(p.key.date))) dates.add(p.key.date)
                }
                for (date in dates) {
                    val key = Key(task.id, date)
                    val p = progress[key] ?: Progress(key)
                    if (p.status != Status.OPEN && p.status != Status.FAILED) continue
                    if (world.pauses.isNotEmpty() && Engine.isPaused(world, key)) continue
                    val day = p.movedTo ?: date
                    val due = Engine.due(task, day) ?: continue
                    val cutoff = Engine.cutoff(task, day)
                    val snooze = p.snoozedUntil?.takeIf { cutoff == null || it <= cutoff }
                    val alarms = task.reminders.map { due - it * 60_000L }.filter {
                        it >= task.created - 60_000L && (snooze == null || it > snooze)
                    } + listOfNotNull(snooze)
                    var latest: Long? = null
                    for (at in alarms) {
                        if (at <= now - DAY) continue
                        val allowed = audible(at, world.settings, device)
                        if (allowed > now) schedule(allowed)
                        else if (at > (latest ?: Long.MIN_VALUE)) latest = at
                    }
                    // Coalesce several overdue alerts for one occurrence. Recheck quiet
                    // hours because the OS can release a delayed alarm while they apply.
                    if (latest != null) {
                        val allowed = audible(now, world.settings, device)
                        if (allowed > now) schedule(allowed)
                        else {
                            // Even an exact alarm may arrive a few ms after a binding
                            // deadline with zero grace. Show a read-only notice then.
                            val expired = p.status == Status.FAILED || (cutoff != null && now > cutoff)
                            if (!expired || (latest == due && now < (cutoff ?: due) + 60 * 60_000L)) {
                                ready.add(Reminder(task, key, due, latest, expired, cutoff))
                            }
                        }
                    }
                }
            }
            return ReminderPlan(ready, next)
        }
    }
}
