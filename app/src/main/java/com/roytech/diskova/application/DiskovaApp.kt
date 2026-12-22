package com.roytech.diskova.application

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.roytech.diskova.data.database.DiskovaDatabase
import com.roytech.diskova.data.repositories.DiskovaRepository
import com.roytech.diskova.storage.VaultFileCrypto
import com.roytech.diskova.storage.VaultPinManager

class DiskovaApp : Application() {
    val database: DiskovaDatabase by lazy { DiskovaDatabase.getInstance(this) }
    val repository: DiskovaRepository by lazy { DiskovaRepository(database) }

    override fun onCreate() {
        super.onCreate()

        ProcessLifecycleOwner.get().lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    VaultPinManager.lock()
                    VaultFileCrypto.wipeDecryptedCache(this)
                }
            }
        )
    }
}