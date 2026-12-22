package com.roytech.diskova.data.repositories

import com.roytech.diskova.data.database.DiskovaDatabase

class DiskovaRepository(db: DiskovaDatabase) {
    val media = db.mediaDao()
    val documents = db.documentDao()
    val vault = db.vaultDao()
    val schedules = db.scheduleDao()
    val reminders = db.reminderDao()
    val downloads = db.downloadDao()
    val tags = db.tagDao()
}