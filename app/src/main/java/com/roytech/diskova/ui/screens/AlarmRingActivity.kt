package com.roytech.diskova.ui.screens

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.ReminderEntity
import com.roytech.diskova.services.ReminderScheduler
import com.roytech.diskova.services.SoundPlayer
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.DeepBlack
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmRingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Alarm"
        val details = intent.getStringExtra(ReminderScheduler.EXTRA_DETAILS) ?: ""
        val soundUri = intent.getStringExtra(ReminderScheduler.EXTRA_SOUND_URI)

        SoundPlayer.start(applicationContext, soundUri)

        setContent {
            AlarmScreen(
                title = title,
                details = details,
                reminderId = id,
                soundUri = soundUri,
                onStop = {
                    SoundPlayer.stop(applicationContext)
                    finish()
                },
                onSnooze = {
                    SoundPlayer.stop(applicationContext)
                    val app = applicationContext as DiskovaApp
                    CoroutineScope(Dispatchers.IO).launch {
                        val reminder = ReminderEntity(
                            id = id,
                            title = title,
                            details = details,
                            triggerAtMillis = System.currentTimeMillis() + 5 * 60 * 1000L,
                            type = "ALARM",
                            soundUri = soundUri,
                            enabled = true
                        )
                        ReminderScheduler.scheduleSnooze(applicationContext, reminder)
                    }
                    finish()
                }
            )
        }
    }

    override fun onDestroy() {
        SoundPlayer.stop(applicationContext)
        super.onDestroy()
    }
}

@Composable
private fun AlarmScreen(
    title: String,
    details: String,
    reminderId: Long,
    soundUri: String?,
    onStop: () -> Unit,
    onSnooze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "ALARM",
            color = RoyTechRed,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            color = BrilliantWhite,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        if (details.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(details, color = MutedWhite, style = MaterialTheme.typography.bodyLarge)
        }

        Spacer(Modifier.height(48.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onSnooze,
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
            ) {
                Text("SNOOZE 5m", color = BrilliantWhite)
            }
            Button(
                onClick = onStop,
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyTechRed)
            ) {
                Text("STOP", color = BrilliantWhite)
            }
        }
    }
}