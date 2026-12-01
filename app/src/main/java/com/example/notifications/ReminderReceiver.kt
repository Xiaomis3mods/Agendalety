package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.EntryType

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureNotificationChannels(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val entryId = intent.getStringExtra(ReminderScheduler.EXTRA_ENTRY_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Recordatorio de Agenda"
        val rawType = intent.getStringExtra(ReminderScheduler.EXTRA_ENTRY_TYPE)
        val entryType = EntryType.fromRaw(rawType)
        val caseNumber = intent.getStringExtra(ReminderScheduler.EXTRA_CASE_NUMBER).orEmpty()
        val legalSubject = intent.getStringExtra(ReminderScheduler.EXTRA_LEGAL_SUBJECT).orEmpty()
        val court = intent.getStringExtra(ReminderScheduler.EXTRA_COURT).orEmpty()
        val clientName = intent.getStringExtra(ReminderScheduler.EXTRA_CLIENT_NAME).orEmpty()
        val clientPhone = intent.getStringExtra(ReminderScheduler.EXTRA_CLIENT_PHONE).orEmpty()
        val urgent = intent.getBooleanExtra(ReminderScheduler.EXTRA_URGENT, false)
        val timeLabel = intent.getStringExtra(ReminderScheduler.EXTRA_TIME_LABEL).orEmpty()

        val isPriorityLegal = urgent || entryType == EntryType.AUDIENCIA || entryType == EntryType.PLAZO_LEGAL
        val channelId = if (isPriorityLegal) {
            ReminderScheduler.CHANNEL_HEARINGS
        } else {
            ReminderScheduler.CHANNEL_TASKS
        }

        val detailParts = buildList {
            add(entryType.label)
            if (timeLabel.isNotBlank()) add(timeLabel)
            if (caseNumber.isNotBlank()) add("Exp. $caseNumber")
            if (legalSubject.isNotBlank()) add(legalSubject)
            if (court.isNotBlank()) add(court)
            if (clientName.isNotBlank()) {
                add(if (clientPhone.isNotBlank()) "Cliente: $clientName ($clientPhone)" else "Cliente: $clientName")
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            entryId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(
                when (entryType) {
                    EntryType.AUDIENCIA -> "Audiencia pendiente: $title"
                    EntryType.PLAZO_LEGAL -> "Plazo legal: $title"
                    EntryType.REUNION -> "Reunión: $title"
                    else -> title
                }
            )
            .setContentText(detailParts.joinToString(" • "))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${detailParts.joinToString(" • ")}\nMsc. Leticia Blanco Borroto")
            )
            .setPriority(
                if (isPriorityLegal) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(entryId.hashCode(), notification)
    }
}
