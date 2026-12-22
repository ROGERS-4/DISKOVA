package com.roytech.diskova.ui.screens

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.roytech.diskova.MainActivity
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.services.ShareCaptureHandler
import com.roytech.diskova.storage.StorageManager
import kotlinx.coroutines.launch

class ShareReceiverActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DiskovaApp
        val storage = StorageManager(this)
        val handler = ShareCaptureHandler(this, app.database, storage)

        lifecycleScope.launch {
            val result = handler.handleIntent(intent)
            Toast.makeText(applicationContext, result.message, Toast.LENGTH_LONG).show()
            val launch = Intent(this@ShareReceiverActivity, MainActivity::class.java)
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(launch)
            finish()
        }
    }
}