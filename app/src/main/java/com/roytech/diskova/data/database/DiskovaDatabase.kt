package com.roytech.diskova.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        DocumentEntity::class,
        VaultEntryEntity::class,
        ScheduleEntity::class,
        ReminderEntity::class,
        DownloadRecordEntity::class
    ],
    version = 1,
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

        fun getInstance(ctx: Context): DiskovaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    ctx.applicationContext,
                    DiskovaDatabase::class.java,
                    "diskova.db"
                ).build().also { INSTANCE = it }
            }
    }
}