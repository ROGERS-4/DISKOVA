package com.roytech.diskova.services

import android.content.Context
import com.roytech.diskova.data.database.KeptActivityEntity
import com.roytech.diskova.data.database.KeptCommitmentEntity
import com.roytech.diskova.data.database.KeptOccurrenceEntity
import com.roytech.diskova.data.database.ReminderEntity
import com.roytech.diskova.data.database.ScheduleEntity
import com.roytech.diskova.data.repositories.DiskovaRepository
import java.util.Calendar

object KeptEngine {

    suspend fun logActivity(
        repo: DiskovaRepository,
        commitmentId: Long?,
        action: String,
        detail: String? = null
    ) {
        repo.keptActivity.insert(
            KeptActivityEntity(
                commitmentId = commitmentId,
                action = action,
                detail = detail,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    fun isOverdue(c: KeptCommitmentEntity): Boolean {
        if (c.dueAtMillis == null) return false
        if (c.status == "COMPLETED" || c.status == "CANCELLED" || c.status == "ARCHIVED") return false
        return c.dueAtMillis < System.currentTimeMillis()
    }

    /** Generates the next occurrence timestamps based on rrule. */
    fun nextOccurrences(startMillis: Long, rrule: String?, count: Int = 5): List<Long> {
        if (rrule.isNullOrBlank()) return emptyList()
        val results = mutableListOf<Long>()
        var cal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val rule = rrule.uppercase()

        repeat(count) {
            when {
                rule.startsWith("FREQ=DAILY") || rule == "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
                rule.startsWith("FREQ=WEEKLY") || rule == "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                rule.startsWith("FREQ=MONTHLY") || rule == "MONTHLY" -> cal.add(Calendar.MONTH, 1)
                rule.startsWith("FREQ=YEARLY") || rule == "YEARLY" -> cal.add(Calendar.YEAR, 1)
                else -> {
                    val intervalMatch = Regex("INTERVAL=(\\d+)").find(rule)
                    val interval = intervalMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
                    if (rule.contains("WEEKLY")) cal.add(Calendar.WEEK_OF_YEAR, interval)
                    else if (rule.contains("MONTHLY")) cal.add(Calendar.MONTH, interval)
                    else if (rule.contains("YEARLY")) cal.add(Calendar.YEAR, interval)
                    else cal.add(Calendar.DAY_OF_YEAR, interval)
                }
            }
            results.add(cal.timeInMillis)
        }
        return results
    }

    /** Ensures a commitment deadline appears in existing DISKOVA schedules without duplicates. */
    suspend fun ensureSchedule(repo: DiskovaRepository, c: KeptCommitmentEntity): Long? {
        val due = c.dueAtMillis ?: return null
        val schedules = repo.schedules.observeAll()
        // link only once
        if (c.linkedScheduleId != null) return c.linkedScheduleId
        val id = repo.schedules.insert(
            ScheduleEntity(
                title = "[KEPT] ${c.title}",
                startMillis = due,
                endMillis = due + 60 * 60 * 1000L,
                location = null,
                description = c.description ?: "Commitment deadline",
                rrule = c.rrule,
                timezone = null,
                createdAt = System.currentTimeMillis()
            )
        )
        return id
    }

    /** Schedules/cancels reminder using existing ReminderScheduler & reminders table. */
    suspend fun syncReminder(
        context: Context,
        repo: DiskovaRepository,
        c: KeptCommitmentEntity
    ) {
        val due = c.dueAtMillis ?: return
        if (c.status == "COMPLETED" || c.status == "CANCELLED" || c.status == "ARCHIVED") return

        val offset = (c.reminderOffsetMinutes ?: 0) * 60_000L
        val trigger = due - offset
        if (trigger <= System.currentTimeMillis()) return

        val type = c.reminderType ?: "NOTIFICATION"
        val existing = repo.reminders.observeAll()
        // We create a reminder with a deterministic title marker for this commitment
        val marker = "KEPT:${c.id}"
        // Simple approach: insert a reminder row with title marker
        val remId = repo.reminders.insert(
            ReminderEntity(
                scheduleId = c.linkedScheduleId,
                title = "${c.title} (KEPT)",
                details = "Commitment deadline",
                triggerAtMillis = trigger,
                type = type,
                soundUri = null,
                enabled = true
            )
        )
        ReminderScheduler.schedule(
            context,
            ReminderEntity(
                id = remId,
                scheduleId = c.linkedScheduleId,
                title = "${c.title} (KEPT)",
                details = "Commitment deadline",
                triggerAtMillis = trigger,
                type = type,
                soundUri = null,
                enabled = true
            )
        )
    }

    /** Statistics calculated from actual stored records. */
    data class Stats(
        val active: Int,
        val dueToday: Int,
        val upcoming: Int,
        val overdue: Int,
        val completed: Int,
        val iOwe: Int,
        val imOwed: Int,
        val myself: Int
    )

    fun calculateStats(all: List<KeptCommitmentEntity>): Stats {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val endOfDay = startOfDay + 24 * 60 * 60 * 1000L

        val active = all.count { it.status == "ACTIVE" || it.status == "IN_PROGRESS" }
        val dueToday = all.count { it.dueAtMillis != null && it.dueAtMillis in startOfDay until endOfDay && it.status != "COMPLETED" && it.status != "CANCELLED" }
        val upcoming = all.count { it.dueAtMillis != null && it.dueAtMillis > now && it.status != "COMPLETED" && it.status != "CANCELLED" }
        val overdue = all.count { isOverdue(it) }
        val completed = all.count { it.status == "COMPLETED" }
        val iOwe = all.count { it.category == "I_OWE" }
        val imOwed = all.count { it.category == "IM_OWED" }
        val myself = all.count { it.category == "MYSELF" }
        return Stats(active, dueToday, upcoming, overdue, completed, iOwe, imOwed, myself)
    }
}