package com.roytech.diskova.ui.screens

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.roytech.diskova.MainActivity
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.services.VaultDropHandler
import com.roytech.diskova.storage.StorageManager
import com.roytech.diskova.storage.VaultPinManager
import kotlinx.coroutines.launch

class ShareToVaultActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DiskovaApp
        val storage = StorageManager(this)
        val handler = VaultDropHandler(this, app.database, storage)

        lifecycleScope.launch {
            val count = handler.handleIntent(intent)
            if (!VaultPinManager.hasPin(this@ShareToVaultActivity)) {
                VaultPinManager.setPin(this@ShareToVaultActivity, "0000")
                Toast.makeText(
                    applicationContext,
                    "Saved $count item(s) to Vault. Default PIN is 0000 — change it inside Vault.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    applicationContext,
                    "Saved $count item(s) into locked Vault",
                    Toast.LENGTH_LONG
                ).show()
            }
            val launch = Intent(this@ShareToVaultActivity, MainActivity::class.java)
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(launch)
            finish()
        }
    }
}