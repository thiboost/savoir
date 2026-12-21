package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.cloud.ScheduledActivityDoc

object ReminderHelper {
    const val CHANNEL_ID = "savoir_reminders"
    private const val EXTRA_TITLE = "extra_reminder_title"
    private const val EXTRA_BODY = "extra_reminder_body"
    private const val EXTRA_NOTIF_ID = "extra_notif_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Rappels de cours et examens",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alertes avant un examen, devoir, TP ou session live Savoir."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleActivityReminder(context: Context, activity: ScheduledActivityDoc): String {
        ensureChannel(context)
        val notifId = activity.id.hashCode() and 0x7FFFFFFF
        val title = "Rappel · ${ScheduledActivityDoc.typeLabel(activity.activityType)}"
        val body = "${activity.title} (${activity.dateLabel})"

        val triggerAt = activity.scheduledAtMillis?.let { targetMs ->
            val thirtyMinBefore = targetMs - 30L * 60L * 1000L
            when {
                thirtyMinBefore > System.currentTimeMillis() + 15_000L -> thirtyMinBefore
                targetMs > System.currentTimeMillis() + 15_000L -> targetMs
                else -> System.currentTimeMillis() + 60_000L
            }
        } ?: (System.currentTimeMillis() + 60_000L)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, notifId, intent, flags)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)

        // Immediate confirmation notification so the user knows the reminder is active
        showNotificationNow(
            context = context,
            notifId = notifId + 1,
            title = "Rappel programmé",
            body = "Vous serez alerté pour « ${activity.title} ».",
        )

        return if (activity.scheduledAtMillis != null && activity.scheduledAtMillis > System.currentTimeMillis() + 30 * 60_000L) {
            "Rappel programmé 30 min avant l’activité"
        } else {
            "Rappel local programmé dans 1 min"
        }
    }

    fun showNotificationNow(context: Context, notifId: Int, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun addActivityToSystemCalendar(context: Context, activity: ScheduledActivityDoc): Result<Unit> = runCatching {
        val startMs = activity.scheduledAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
        val endMs = startMs + activity.durationMinutes.coerceAtLeast(15L) * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "[Savoir] ${activity.title}")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "${ScheduledActivityDoc.typeLabel(activity.activityType)} · ${activity.subject} · ${activity.targetLevel}\n${activity.description}"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    internal const val KEY_TITLE = EXTRA_TITLE
    internal const val KEY_BODY = EXTRA_BODY
    internal const val KEY_NOTIF_ID = EXTRA_NOTIF_ID
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderHelper.KEY_TITLE) ?: "Rappel Savoir"
        val body = intent.getStringExtra(ReminderHelper.KEY_BODY) ?: "Une activité approche."
        val notifId = intent.getIntExtra(ReminderHelper.KEY_NOTIF_ID, 1001)
        ReminderHelper.showNotificationNow(context, notifId, title, body)
    }
}
