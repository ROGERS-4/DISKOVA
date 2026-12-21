package com.roytech.diskova.application

import android.app.Application
import com.roytech.diskova.data.database.DiskovaDatabase
import com.roytech.diskova.data.repositories.DiskovaRepository

class DiskovaApp : Application() {
    val database: DiskovaDatabase by lazy { DiskovaDatabase.getInstance(this) }
    val repository: DiskovaRepository by lazy { DiskovaRepository(database) }
}