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
        DownloadRecordEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class DiskovaDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun documentDao(): DocumentDao
    abstract fun vaultDao(): VaultDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun reminderDao(): ReminderDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: DiskovaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN isVault INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE documents ADD COLUMN isVault INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(ctx: Context): DiskovaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    ctx.applicationContext,
                    DiskovaDatabase::class.java,
                    "diskova.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}