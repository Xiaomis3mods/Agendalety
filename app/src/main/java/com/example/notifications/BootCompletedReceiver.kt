package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AgendaDatabase
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferences.first()
                if (prefs.notificationsEnabled) {
                    val dao = AgendaDatabase.getInstance(context).agendaDao()
                    val active = dao.getAllActiveReminders().map { it.toDomain() }
                    ReminderScheduler.syncAllReminders(context, active, true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
