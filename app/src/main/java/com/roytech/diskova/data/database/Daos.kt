package com.roytech.diskova.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE title LIKE '%'||:q||'%' ORDER BY createdAt DESC")
    fun search(q: String): Flow<List<MediaItemEntity>>

    @Insert
    suspend fun insert(item: MediaItemEntity): Long

    @Delete
    suspend fun delete(item: MediaItemEntity)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Insert
    suspend fun insert(item: DocumentEntity): Long

    @Delete
    suspend fun delete(item: DocumentEntity)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Insert
    suspend fun insert(item: VaultEntryEntity): Long

    @Update
    suspend fun update(item: VaultEntryEntity)

    @Delete
    suspend fun delete(item: VaultEntryEntity)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY startMillis ASC")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Insert
    suspend fun insert(item: ScheduleEntity): Long

    @Delete
    suspend fun delete(item: ScheduleEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Insert
    suspend fun insert(item: ReminderEntity): Long

    @Delete
    suspend fun delete(item: ReminderEntity)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadRecordEntity>>

    @Insert
    suspend fun insert(item: DownloadRecordEntity): Long

    @Update
    suspend fun update(item: DownloadRecordEntity)
}