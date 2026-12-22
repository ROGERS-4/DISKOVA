package com.roytech.diskova.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.roytech.diskova.data.database.ReminderEntity
import com.roytech.diskova.receivers.AlarmReceiver

object ReminderScheduler {
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_DETAILS = "reminder_details"
    const val EXTRA_TYPE = "reminder_type"
    const val EXTRA_SOUND_URI = "reminder_sound_uri"

    fun schedule(context: Context, reminder: ReminderEntity) {
        if (!reminder.enabled) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, reminder)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        }
    }

    fun cancel(context: Context, reminder: ReminderEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context, reminder))
    }

    fun scheduleSnooze(context: Context, reminder: ReminderEntity, snoozeMillis: Long = 5 * 60 * 1000L) {
        val copy = reminder.copy(triggerAtMillis = System.currentTimeMillis() + snoozeMillis)
        schedule(context, copy)
    }

    private fun pendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.roytech.diskova.ACTION_REMINDER"
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_DETAILS, reminder.details)
            putExtra(EXTRA_TYPE, reminder.type)
            putExtra(EXTRA_SOUND_URI, reminder.soundUri)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, reminder.id.toInt(), intent, flags)
    }
}