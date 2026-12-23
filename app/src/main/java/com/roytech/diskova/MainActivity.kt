package com.roytech.diskova

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.roytech.diskova.storage.VaultPinManager
import com.roytech.diskova.ui.navigation.DiskovaNavHost
import com.roytech.diskova.ui.screens.SplashScreen
import com.roytech.diskova.ui.theme.DeepBlack
import com.roytech.diskova.ui.theme.DiskovaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (VaultPinManager.isFlagSecureEnabled(this)) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }

        val openUpdate = intent.getBooleanExtra("open_update", false)

        setContent {
            DiskovaTheme {
                var showSplash by remember { mutableStateOf(!openUpdate) }
                Surface(modifier = Modifier.fillMaxSize().background(DeepBlack)) {
                    if (showSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        DiskovaNavHost(openUpdateOnLaunch = openUpdate)
                    }
                }
            }
        }
    }
}