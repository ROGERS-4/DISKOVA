package com.roytech.diskova.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items WHERE isVault = 0 ORDER BY isFavorite DESC, createdAt DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isVault = 1 ORDER BY isFavorite DESC, createdAt DESC")
    fun observeVaultMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE title LIKE '%'||:q||'%' ORDER BY createdAt DESC")
    fun search(q: String): Flow<List<MediaItemEntity>>

    @Insert
    suspend fun insert(item: MediaItemEntity): Long

    @Update
    suspend fun update(item: MediaItemEntity)

    @Update
    suspend fun updateAll(items: List<MediaItemEntity>)

    @Delete
    suspend fun delete(item: MediaItemEntity)

    @Delete
    suspend fun deleteAll(items: List<MediaItemEntity>)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE isVault = 0 ORDER BY isFavorite DESC, createdAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isVault = 1 ORDER BY isFavorite DESC, createdAt DESC")
    fun observeVaultDocs(): Flow<List<DocumentEntity>>

    @Insert
    suspend fun insert(item: DocumentEntity): Long

    @Update
    suspend fun update(item: DocumentEntity)

    @Update
    suspend fun updateAll(items: List<DocumentEntity>)

    @Delete
    suspend fun delete(item: DocumentEntity)

    @Delete
    suspend fun deleteAll(items: List<DocumentEntity>)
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

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long
}