package com.roytech.diskova.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.DiskovaLogo
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MetallicSilver
import com.roytech.diskova.ui.theme.MutedWhite

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val media by repo.media.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by repo.reminders.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultMedia by repo.media.observeVaultMedia().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultEntries by repo.vault.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultDocs by repo.documents.observeVaultDocs().collectAsStateWithLifecycle(initialValue = emptyList())

    var showSearch by remember { mutableStateOf(false) }

    if (showSearch) {
        SearchStorageScreen(onBack = { showSearch = false })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DiskovaLogo(Modifier.size(56.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("DISKOVA", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
                Text("Everything worth keeping. One place.", color = MutedWhite, style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = { showSearch = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("SEARCH & STORAGE MANAGER", color = BrilliantWhite)
        }

        Spacer(Modifier.height(20.dp))
        Text("RECENT", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        if (media.isEmpty()) {
            EmptyState("Nothing saved yet", "Share content into DISKOVA to begin.")
        } else {
            DiskovaCard {
                media.take(5).forEach { item ->
                    Text(item.title, color = BrilliantWhite)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("VAULT", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        val totalVault = vaultEntries.size + vaultMedia.size + vaultDocs.size
        if (totalVault == 0) {
            EmptyState("Vault empty", "Locked notes, media, and documents will appear here.")
        } else {
            DiskovaCard {
                Text("$totalVault locked item(s) inside PIN-protected Vault", color = BrilliantWhite)
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("UPCOMING REMINDERS", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        if (reminders.isEmpty()) {
            EmptyState("No reminders", "Create a reminder from the Schedule tab.")
        } else {
            DiskovaCard {
                reminders.take(3).forEach { r ->
                    Text("${r.title} • ${r.type}", color = BrilliantWhite)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        DiskovaFooter()
    }
}