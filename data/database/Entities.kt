package com.roytech.diskova.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val localPath: String?,        // null when it's a link-only entry
    val sourceUrl: String?,        // original shared URL if any
    val mimeType: String?,
    val kind: String,              // "video" | "image" | "link"
    val sizeBytes: Long = 0,
    val createdAt: Long,
    val thumbnailPath: String? = null
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val localPath: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val createdAt: Long
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,              // "note" | "link" | "text"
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
    val type: String,              // "NOTIFICATION" | "ALARM"
    val soundUri: String? = null,
    val enabled: Boolean = true
)

@Entity(tableName = "download_records")
data class DownloadRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val targetPath: String? = null,
    val status: String,            // "QUEUED" | "RUNNING" | "DONE" | "FAILED"
    val progress: Int = 0,
    val error: String? = null,
    val createdAt: Long
)