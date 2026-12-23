package com.roytech.diskova.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val localPath: String?,
    val sourceUrl: String?,
    val mimeType: String?,
    val kind: String,
    val sizeBytes: Long = 0,
    val createdAt: Long,
    val thumbnailPath: String? = null,
    val isVault: Boolean = false,
    val category: String = "other",
    val tags: String = "",
    val isFavorite: Boolean = false
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val localPath: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val createdAt: Long,
    val isVault: Boolean = false,
    val category: String = "other",
    val tags: String = "",
    val isFavorite: Boolean = false
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val title: String,
    val body: String,
    val url: String? = null,
    val category: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startMillis: Long,
    val endMillis: Long? = null,
    val location: String? = null,
    val description: String? = null,
    val rrule: String? = null,
    val timezone: String? = null,
    val createdAt: Long
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long? = null,
    val title: String,
    val details: String? = null,
    val triggerAtMillis: Long,
    val type: String,
    val soundUri: String? = null,
    val enabled: Boolean = true
)

@Entity(tableName = "download_records")
data class DownloadRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val targetPath: String? = null,
    val status: String,
    val progress: Int = 0,
    val error: String? = null,
    val createdAt: Long
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

// --- KEPT MODULE ---

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val notes: String? = null,
    val createdAt: Long
)

@Entity(tableName = "kept_commitments")
data class KeptCommitmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String? = null,
    val category: String, // "I_OWE" | "IM_OWED" | "MYSELF"
    val contactId: Long? = null,
    val dueAtMillis: Long? = null,
    val priority: String = "NORMAL", // "LOW" | "NORMAL" | "HIGH" | "URGENT"
    val status: String = "ACTIVE", // "ACTIVE" | "IN_PROGRESS" | "COMPLETED" | "CANCELLED" | "ARCHIVED"
    val notes: String? = null,
    val rrule: String? = null, // "DAILY" | "WEEKLY" | "MONTHLY" | "YEARLY" | custom RRULE
    val recurring: Boolean = false,
    val attachmentMediaId: Long? = null,
    val attachmentDocId: Long? = null,
    val attachmentVaultId: Long? = null,
    val linkedScheduleId: Long? = null,
    val reminderOffsetMinutes: Int? = null,
    val reminderType: String? = null, // "NOTIFICATION" | "ALARM"
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "kept_occurrences")
data class KeptOccurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val commitmentId: Long,
    val occurrenceAtMillis: Long,
    val status: String = "ACTIVE", // "ACTIVE" | "COMPLETED" | "CANCELLED"
    val completedAtMillis: Long? = null
)

@Entity(tableName = "kept_activity")
data class KeptActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val commitmentId: Long? = null,
    val action: String, // "CREATED" | "UPDATED" | "COMPLETED" | "REOPENED" | "RESCHEDULED" | "CANCELLED" | "ARCHIVED" | "DELETED"
    val detail: String? = null,
    val timestamp: Long
)