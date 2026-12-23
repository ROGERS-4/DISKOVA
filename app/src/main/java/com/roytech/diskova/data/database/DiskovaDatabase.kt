package com.roytech.diskova.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        DocumentEntity::class,
        VaultEntryEntity::class,
        ScheduleEntity::class,
        ReminderEntity::class,
        DownloadRecordEntity::class,
        TagEntity::class,
        ContactEntity::class,
        KeptCommitmentEntity::class,
        KeptOccurrenceEntity::class,
        KeptActivityEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class DiskovaDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun documentDao(): DocumentDao
    abstract fun vaultDao(): VaultDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun reminderDao(): ReminderDao
    abstract fun downloadDao(): DownloadDao
    abstract fun tagDao(): TagDao
    abstract fun contactDao(): ContactDao
    abstract fun keptCommitmentDao(): KeptCommitmentDao
    abstract fun keptOccurrenceDao(): KeptOccurrenceDao
    abstract fun keptActivityDao(): KeptActivityDao

    companion object {
        @Volatile
        private var INSTANCE: DiskovaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN isVault INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE documents ADD COLUMN isVault INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN category TEXT NOT NULL DEFAULT 'other'")
                db.execSQL("ALTER TABLE media_items ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_items ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE documents ADD COLUMN category TEXT NOT NULL DEFAULT 'other'")
                db.execSQL("ALTER TABLE documents ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE documents ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS tags (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS contacts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        phone TEXT,
                        email TEXT,
                        notes TEXT,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS kept_commitments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT,
                        category TEXT NOT NULL,
                        contactId INTEGER,
                        dueAtMillis INTEGER,
                        priority TEXT NOT NULL,
                        status TEXT NOT NULL,
                        notes TEXT,
                        rrule TEXT,
                        recurring INTEGER NOT NULL,
                        attachmentMediaId INTEGER,
                        attachmentDocId INTEGER,
                        attachmentVaultId INTEGER,
                        linkedScheduleId INTEGER,
                        reminderOffsetMinutes INTEGER,
                        reminderType TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS kept_occurrences (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        commitmentId INTEGER NOT NULL,
                        occurrenceAtMillis INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        completedAtMillis INTEGER
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS kept_activity (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        commitmentId INTEGER,
                        action TEXT NOT NULL,
                        detail TEXT,
                        timestamp INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getInstance(ctx: Context): DiskovaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    ctx.applicationContext,
                    DiskovaDatabase::class.java,
                    "diskova.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}