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

    @Insert suspend fun insert(item: MediaItemEntity): Long
    @Update suspend fun update(item: MediaItemEntity)
    @Update suspend fun updateAll(items: List<MediaItemEntity>)
    @Delete suspend fun delete(item: MediaItemEntity)
    @Delete suspend fun deleteAll(items: List<MediaItemEntity>)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE isVault = 0 ORDER BY isFavorite DESC, createdAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isVault = 1 ORDER BY isFavorite DESC, createdAt DESC")
    fun observeVaultDocs(): Flow<List<DocumentEntity>>

    @Insert suspend fun insert(item: DocumentEntity): Long
    @Update suspend fun update(item: DocumentEntity)
    @Update suspend fun updateAll(items: List<DocumentEntity>)
    @Delete suspend fun delete(item: DocumentEntity)
    @Delete suspend fun deleteAll(items: List<DocumentEntity>)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>
    @Insert suspend fun insert(item: VaultEntryEntity): Long
    @Update suspend fun update(item: VaultEntryEntity)
    @Delete suspend fun delete(item: VaultEntryEntity)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY startMillis ASC")
    fun observeAll(): Flow<List<ScheduleEntity>>
    @Insert suspend fun insert(item: ScheduleEntity): Long
    @Delete suspend fun delete(item: ScheduleEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>
    @Insert suspend fun insert(item: ReminderEntity): Long
    @Delete suspend fun delete(item: ReminderEntity)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadRecordEntity>>
    @Insert suspend fun insert(item: DownloadRecordEntity): Long
    @Update suspend fun update(item: DownloadRecordEntity)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long
}

// --- KEPT DAOs ---

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun observeAll(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE id = :id")
    suspend fun getById(id: Long): ContactEntity?

    @Insert suspend fun insert(contact: ContactEntity): Long
    @Update suspend fun update(contact: ContactEntity)
    @Delete suspend fun delete(contact: ContactEntity)

    @Query("UPDATE kept_commitments SET contactId = NULL WHERE contactId = :contactId")
    suspend fun detachContactFromCommitments(contactId: Long)
}

@Dao
interface KeptCommitmentDao {
    @Query("SELECT * FROM kept_commitments ORDER BY dueAtMillis ASC")
    fun observeAll(): Flow<List<KeptCommitmentEntity>>

    @Query("SELECT * FROM kept_commitments WHERE id = :id")
    suspend fun getById(id: Long): KeptCommitmentEntity?

    @Query("SELECT * FROM kept_commitments WHERE contactId = :contactId ORDER BY dueAtMillis ASC")
    fun observeByContact(contactId: Long): Flow<List<KeptCommitmentEntity>>

    @Insert suspend fun insert(item: KeptCommitmentEntity): Long
    @Update suspend fun update(item: KeptCommitmentEntity)
    @Delete suspend fun delete(item: KeptCommitmentEntity)
    @Delete suspend fun deleteAll(items: List<KeptCommitmentEntity>)
}

@Dao
interface KeptOccurrenceDao {
    @Query("SELECT * FROM kept_occurrences WHERE commitmentId = :commitmentId ORDER BY occurrenceAtMillis ASC")
    fun observeForCommitment(commitmentId: Long): Flow<List<KeptOccurrenceEntity>>

    @Query("SELECT * FROM kept_occurrences WHERE commitmentId = :commitmentId AND occurrenceAtMillis = :atMillis LIMIT 1")
    suspend fun findOccurrence(commitmentId: Long, atMillis: Long): KeptOccurrenceEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(occurrence: KeptOccurrenceEntity): Long

    @Update suspend fun update(occurrence: KeptOccurrenceEntity)

    @Query("DELETE FROM kept_occurrences WHERE commitmentId = :commitmentId")
    suspend fun deleteForCommitment(commitmentId: Long)
}

@Dao
interface KeptActivityDao {
    @Query("SELECT * FROM kept_activity ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<KeptActivityEntity>>

    @Insert suspend fun insert(activity: KeptActivityEntity): Long
}