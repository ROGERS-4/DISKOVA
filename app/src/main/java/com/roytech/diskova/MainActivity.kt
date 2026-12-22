package com.roytech.diskova

import android.os.Bundle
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
import com.roytech.diskova.ui.navigation.DiskovaNavHost
import com.roytech.diskova.ui.screens.SplashScreen
import com.roytech.diskova.ui.theme.DeepBlack
import com.roytech.diskova.ui.theme.DiskovaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DiskovaTheme {
                var showSplash by remember { mutableStateOf(true) }
                Surface(modifier = Modifier.fillMaxSize().background(DeepBlack)) {
                    if (showSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        DiskovaNavHost()
                    }
                }
            }
        }
    }
}