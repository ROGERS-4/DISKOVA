package com.roytech.diskova.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.ui.components.*
import com.roytech.diskova.ui.theme.*

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val repo = (ctx.applicationContext as DiskovaApp).repository
    val media by repo.media.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by repo.reminders.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DiskovaLogo(Modifier.size(48.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("DISKOVA", color = BrilliantWhite, style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
                Text("Everything worth keeping. One place.", color = MutedWhite, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(20.dp))

        Text("RECENT", color = MetallicSilver, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        if (media.isEmpty()) {
            EmptyState("Nothing saved yet", "Share content into DISKOVA to begin.")
        } else {
            DiskovaCard {
                media.take(5).forEach { m ->
                    Text(m.title, color = BrilliantWhite)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("UPCOMING REMINDERS", color = MetallicSilver, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        if (reminders.isEmpty()) {
            EmptyState("No reminders", "Create a reminder from the Schedule tab.")
        } else {
            DiskovaCard {
                reminders.take(3).forEach { r ->
                    Text(r.title, color = BrilliantWhite)
                }
            }
        }
    }
}