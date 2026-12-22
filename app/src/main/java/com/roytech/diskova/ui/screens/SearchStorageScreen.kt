package com.roytech.diskova.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.services.DownloadWorker
import com.roytech.diskova.storage.StorageManager
import com.roytech.diskova.storage.VaultCrypto
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch

@Composable
fun SearchStorageScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val storage = remember { StorageManager(ctx) }
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var downloadUrl by remember { mutableStateOf("") }
    var wifiOnly by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }

    val media by repo.media.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val docs by repo.documents.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val vault by repo.vault.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val schedules by repo.schedules.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val downloads by repo.downloads.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    val q = query.trim().lowercase()

    val matchedMedia = if (q.isBlank()) emptyList() else media.filter { it.title.lowercase().contains(q) }
    val matchedDocs = if (q.isBlank()) emptyList() else docs.filter { it.name.lowercase().contains(q) }
    val matchedVault = if (q.isBlank()) emptyList() else vault.filter {
        it.title.lowercase().contains(q) || VaultCrypto.decrypt(it.body).lowercase().contains(q)
    }
    val matchedSchedules = if (q.isBlank()) emptyList() else schedules.filter {
        it.title.lowercase().contains(q) || (it.description ?: "").lowercase().contains(q)
    }

    // Recalculate sizes when refreshTick changes
    val mediaBytes = remember(refreshTick, media.size) { storage.mediaUsedBytes() }
    val docsBytes = remember(refreshTick, docs.size) { storage.docsUsedBytes() }
    val vaultBytes = remember(refreshTick, vault.size) { storage.vaultUsedBytes() }
    val totalBytes = mediaBytes + docsBytes + vaultBytes

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "SEARCH & STORAGE",
                color = BrilliantWhite,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBack) { Text("CLOSE", color = RoyTechRed) }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search Media, Documents, Vault, Schedules") },
            modifier = Modifier.fillMaxWidth()
        )

        if (q.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            DiskovaCard {
                Text("SEARCH RESULTS", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(6.dp))
                if (matchedMedia.isEmpty() && matchedDocs.isEmpty() && matchedVault.isEmpty() && matchedSchedules.isEmpty()) {
                    Text("No matches for \"$query\"", color = MutedWhite)
                } else {
                    matchedMedia.forEach { Text("MEDIA: ${it.title}", color = BrilliantWhite) }
                    matchedDocs.forEach { Text("DOC: ${it.name}", color = BrilliantWhite) }
                    matchedVault.forEach { Text("VAULT: ${it.title}", color = BrilliantWhite) }
                    matchedSchedules.forEach { Text("SCHEDULE: ${it.title}", color = BrilliantWhite) }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        DiskovaCard {
            Text("STORAGE USAGE", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            Text("Media: ${formatBytes(mediaBytes)}", color = BrilliantWhite)
            Text("Documents: ${formatBytes(docsBytes)}", color = BrilliantWhite)
            Text("Vault: ${formatBytes(vaultBytes)}", color = BrilliantWhite)
            Spacer(Modifier.height(6.dp))
            Text("Total DISKOVA storage: ${formatBytes(totalBytes)}", color = MutedWhite)
        }

        Spacer(Modifier.height(16.dp))
        DiskovaCard {
            Text("AUTHORIZED DOWNLOAD", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = downloadUrl,
                onValueChange = { downloadUrl = it },
                label = { Text("Direct file URL (http/https)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Wi-Fi only", color = BrilliantWhite, modifier = Modifier.weight(1f))
                Switch(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val url = downloadUrl.trim()
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        val data = Data.Builder()
                            .putString("url", url)
                            .putBoolean("wifiOnly", wifiOnly)
                            .build()
                        val req = OneTimeWorkRequestBuilder<DownloadWorker>()
                            .setInputData(data)
                            .build()
                        WorkManager.getInstance(ctx).enqueue(req)
                        downloadUrl = ""
                        refreshTick++
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("START DOWNLOAD")
            }

            if (downloads.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                downloads.take(5).forEach { d ->
                    Text(
                        "${d.status} (${d.progress}%) • ${d.url.take(40)} ${d.error ?: ""}",
                        color = MutedWhite,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = { refreshTick++ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("REFRESH STORAGE", color = BrilliantWhite)
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }
}