package com.roytech.diskova.receivers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.roytech.diskova.MainActivity
import com.roytech.diskova.R
import com.roytech.diskova.services.ReminderScheduler
import com.roytech.diskova.ui.screens.AlarmRingActivity

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"
        val details = intent.getStringExtra(ReminderScheduler.EXTRA_DETAILS) ?: ""
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: "NOTIFICATION"
        val soundUri = intent.getStringExtra(ReminderScheduler.EXTRA_SOUND_URI)

        if (type == "ALARM") {
            val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
                putExtra(ReminderScheduler.EXTRA_REMINDER_ID, id)
                putExtra(ReminderScheduler.EXTRA_TITLE, title)
                putExtra(ReminderScheduler.EXTRA_DETAILS, details)
                putExtra(ReminderScheduler.EXTRA_SOUND_URI, soundUri)
            }
            context.startActivity(ringIntent)
        } else {
            showNotification(context, id, title, details)
        }
    }

    private fun showNotification(context: Context, id: Long, title: String, details: String) {
        val channelId = "diskova_reminders"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "DISKOVA Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context,
            id.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_diskova_emblem)
            .setContentTitle(title)
            .setContentText(details)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            nm.notify(id.toInt(), notification)
        } catch (_: SecurityException) {
        }
    }
}