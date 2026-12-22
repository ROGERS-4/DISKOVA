package com.roytech.diskova.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.services.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_TIME_CHANGED &&
            intent.action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val app = context.applicationContext as? DiskovaApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminders = app.repository.reminders.observeAll().first()
                val now = System.currentTimeMillis()
                reminders.forEach { r ->
                    if (r.enabled && r.triggerAtMillis > now) {
                        ReminderScheduler.schedule(context, r)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}