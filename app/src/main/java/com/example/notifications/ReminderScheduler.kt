package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.EntryType

object ReminderScheduler {
    const val CHANNEL_HEARINGS = "agenda_hearings_channel"
    const val CHANNEL_TASKS = "agenda_tasks_channel"

    const val EXTRA_ENTRY_ID = "extra_entry_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_ENTRY_TYPE = "extra_entry_type"
    const val EXTRA_CASE_NUMBER = "extra_case_number"
    const val EXTRA_LEGAL_SUBJECT = "extra_legal_subject"
    const val EXTRA_COURT = "extra_court"
    const val EXTRA_CLIENT_NAME = "extra_client_name"
    const val EXTRA_CLIENT_PHONE = "extra_client_phone"
    const val EXTRA_URGENT = "extra_urgent"
    const val EXTRA_TIME_LABEL = "extra_time_label"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val hearingsChannel = NotificationChannel(
                CHANNEL_HEARINGS,
                context.getString(R.string.notif_channel_hearings_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_hearings_desc)
                enableVibration(true)
            }

            val tasksChannel = NotificationChannel(
                CHANNEL_TASKS,
                context.getString(R.string.notif_channel_tasks_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_tasks_desc)
            }

            manager.createNotificationChannel(hearingsChannel)
            manager.createNotificationChannel(tasksChannel)
        }
    }

    fun scheduleForEntry(context: Context, entry: AgendaEntry, notificationsEnabled: Boolean) {
        if (!notificationsEnabled || entry.completed || entry.reminderMinutesBefore < 0) {
            cancelForEntry(context, entry.id)
            return
        }
        val eventMillis = AgendaDate.fromEpochDay(entry.dateEpochDay).toCalendarMillis(entry.timeMinutes)
        val triggerMillis = eventMillis - (entry.reminderMinutesBefore * 60_000L)
        if (triggerMillis <= System.currentTimeMillis()) {
            cancelForEntry(context, entry.id)
            return
        }

        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, entry)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }

    fun cancelForEntry(context: Context, entryId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            entryId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun syncAllReminders(
        context: Context,
        entries: List<AgendaEntry>,
        notificationsEnabled: Boolean
    ) {
        entries.forEach { entry ->
            scheduleForEntry(context, entry, notificationsEnabled)
        }
    }

    private fun buildPendingIntent(context: Context, entry: AgendaEntry): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_ENTRY_ID, entry.id)
            putExtra(EXTRA_TITLE, entry.title)
            putExtra(EXTRA_ENTRY_TYPE, entry.entryType.name)
            putExtra(EXTRA_CASE_NUMBER, entry.caseNumber)
            putExtra(EXTRA_LEGAL_SUBJECT, entry.legalSubject)
            putExtra(EXTRA_COURT, entry.courtOrLocation)
            putExtra(EXTRA_CLIENT_NAME, entry.clientName)
            putExtra(EXTRA_CLIENT_PHONE, entry.clientPhone)
            putExtra(EXTRA_URGENT, entry.urgent || entry.entryType == EntryType.AUDIENCIA)
            putExtra(EXTRA_TIME_LABEL, com.example.model.formatTimeMinutes(entry.timeMinutes))
        }
        return PendingIntent.getBroadcast(
            context,
            entry.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
