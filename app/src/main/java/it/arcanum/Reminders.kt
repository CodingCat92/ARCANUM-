package it.arcanum

import android.Manifest
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import androidx.core.net.toUri
import android.os.Build
import it.arcanum.domain.Action
import it.arcanum.domain.Engine
import it.arcanum.domain.Key
import it.arcanum.domain.Kind
import it.arcanum.domain.World
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val WAKE = "it.arcanum.WAKE"
private const val COMPLETE = "it.arcanum.COMPLETE"
private const val SNOOZE = "it.arcanum.SNOOZE"
private const val CHANNEL = "agenda"
private const val DEADLINES = "scadenze"
private const val IMMUTABLE = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

/** Invoked off the UI thread, under the same Store mutex as mutations. */
object Reminders {
    private val format = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.ITALIAN)

    fun sync(context: Context, world: World) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(listOf(
            NotificationChannel(CHANNEL, "Impegni e appuntamenti", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(DEADLINES, "Scadenze vincolanti", NotificationManager.IMPORTANCE_HIGH)
        ))
        val now = System.currentTimeMillis()
        val enabled = manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        val plan = if (enabled) ReminderPlan.build(world, now) else ReminderPlan(emptyList(), null)
        program(context, plan.next, world.settings.exact)
        val valid = plan.ready.mapTo(hashSetOf()) { it.tag }
        val byChannel = plan.ready.groupBy { if (it.cutoff != null || it.expired) DEADLINES else CHANNEL }
        for (channel in byChannel.keys) valid.add("arcanum/summary/$channel")
        for (notice in manager.activeNotifications) {
            val tag = notice.tag ?: continue
            if (tag.startsWith("arcanum/") && tag !in valid) manager.cancel(tag, notice.id)
        }

        // Only delivery receipts live here. The desired schedule, snoozes, and all
        // changes to the task stay in Room. Store opaque IDs, never personal text.
        val receipts = context.getSharedPreferences("consegne", Context.MODE_PRIVATE)
        val changes = receipts.edit()
        for ((key, at) in receipts.all) {
            if (world.tasks.isEmpty() || (at as Long) < now - 86_400_000L) changes.remove(key)
        }
        for ((channel, items) in byChannel) {
            if (manager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE) continue
            val pending = items.filterNot { receipts.contains(it.tag) }
            if (pending.isEmpty()) continue
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) break
            if (pending.size > 3) {
                val open = PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), IMMUTABLE)
                val label = if (channel == DEADLINES) "scadenze" else "promemoria"
                val summary = Notification.Builder(context, channel)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("${pending.size} $label da consultare")
                    .setContentText("Apri l’agenda per verificare gli impegni.")
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setTimeoutAfter(86_400_000L)
                    .build()
                manager.notify("arcanum/summary/$channel", 2, summary)
            } else {
                for (item in pending) {
                    val canComplete = !Engine.isFuturePeriod(world, item.key, now)
                    manager.notify(item.tag, 1, notification(context, item, channel, canComplete, now))
                }
            }
            for (item in pending) changes.putLong(item.tag, item.at)
        }
        check(changes.commit())
    }

    /** Keep a single next wakeup, even for thousands of tasks. An inexact fallback
     * survives revocation of exact alarms while the application process is absent. */
    private fun program(context: Context, at: Long?, exact: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        fun wake(code: Int): PendingIntent = PendingIntent.getBroadcast(
            context, code, Intent(context, RemindersReceiver::class.java).setAction(WAKE), IMMUTABLE
        )
        val primary = wake(0)
        val fallback = wake(1)
        if (at == null) {
            alarms.cancel(primary)
            alarms.cancel(fallback)
            return
        }
        if (exact && (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())) {
            try {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + 120_000L, fallback)
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, primary)
                return
            } catch (_: SecurityException) {
                // App access changed while scheduling. Use the approximate path below.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, primary)
        alarms.cancel(fallback)
    }

    private fun notification(
        context: Context, item: Reminder, channel: String, canComplete: Boolean, now: Long
    ): Notification {
        fun Intent.target(): Intent = setData(("arcanum://promemoria/" + item.tag).toUri())
            .putExtra("taskId", item.key.taskId).putExtra("date", item.key.date).putExtra("tag", item.tag)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).target()
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            IMMUTABLE
        )
        fun action(id: String, title: String): Notification.Action {
            val intent = Intent(context, RemindersReceiver::class.java).setAction(id).target()
            val pending = PendingIntent.getBroadcast(context, 0, intent, IMMUTABLE)
            val icon = Icon.createWithResource(context, R.drawable.ic_notification)
            return Notification.Action.Builder(icon, title, pending).apply {
                if (Build.VERSION.SDK_INT >= 31) setAuthenticationRequired(true)
            }.build()
        }
        val public = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Promemoria ARCANUM")
            .build()
        fun local(at: Long) = format.format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()))
        val label = when {
            item.expired -> "Scadenza superata · " + local(item.cutoff ?: item.due)
            item.cutoff != null -> item.task.kind.label + " vincolante · entro " + local(item.cutoff)
            else -> item.task.kind.label + " · " + local(item.due)
        }
        val timeout = if (item.cutoff != null && !item.expired) {
            (item.cutoff - now + 1L).coerceIn(1L, 86_400_000L)
        } else 86_400_000L
        return Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setContentTitle(item.task.title)
            .setContentText(label)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(timeout)
            .apply {
                if (!item.expired) {
                    if (item.cutoff != null) {
                        val base = if (item.task.kind == Kind.EVENT) "Inizio" else "Orario"
                        val detail = "$label\n$base · ${local(item.due)} · ${item.task.graceText()}" +
                            "\nPenalità prevista · " + entrySummary(Engine.penalty(item.task))
                        setStyle(Notification.BigTextStyle().bigText(detail))
                    }
                    if (canComplete) addAction(action(COMPLETE, "Completa"))
                    if (item.canSnooze(now)) addAction(action(SNOOZE, "Posticipa 10 min"))
                }
            }
            .build()
    }
}

class RemindersReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            WAKE, COMPLETE, SNOOZE, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Unit
            else -> return
        }
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(app, intent, Store.get(app))
            } catch (_: Exception) {
                // A failed storage operation must not generate a second economic effect.
                // Re-read and rebuild the schedule on the next foreground transition.
            } finally {
                result.finish()
            }
        }
    }

    internal suspend fun handle(app: Context, intent: Intent, store: Store) {
        if (intent.action == COMPLETE || intent.action == SNOOZE) {
            if (app.getSystemService(KeyguardManager::class.java)?.isDeviceLocked == true) return
            val key = Key(intent.getStringExtra("taskId") ?: return,
                intent.getStringExtra("date") ?: return)
            val tag = intent.getStringExtra("tag") ?: return
            val now = System.currentTimeMillis()
            val action = if (intent.action == COMPLETE) Action.Complete(key)
                else Action.Snooze(key, now + 600_000L)
            // Validate the revision, effective deadline and alert under the write lock.
            store.dispatchIf(action) { world ->
                (action !is Action.Complete || !Engine.isFuturePeriod(world, key, now)) &&
                    ReminderPlan.build(world, now).ready.any {
                        !it.expired && it.key == key && it.tag == tag &&
                            (action !is Action.Snooze || it.canSnooze(now))
                    }
            }
        } else {
            store.dispatch(Action.Reconcile)
        }
    }
}
