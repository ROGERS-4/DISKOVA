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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.services.UpdateInfo
import com.roytech.diskova.services.UpdateManager
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.DiskovaLogo
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MetallicSilver
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val scope = rememberCoroutineScope()

    val media by repo.media.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by repo.reminders.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultMedia by repo.media.observeVaultMedia().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultEntries by repo.vault.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultDocs by repo.documents.observeVaultDocs().collectAsStateWithLifecycle(initialValue = emptyList())

    var showSearch by remember { mutableStateOf(false) }
    var showKept by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    fun runUpdateCheck(manual: Boolean) {
        scope.launch {
            checking = true
            val info = UpdateManager.checkForUpdate(ctx)
            checking = false
            if (info != null) {
                pendingUpdate = info
            } else if (manual) {
                updateStatus = "DISKOVA is up to date"
            }
        }
    }

    LaunchedEffect(Unit) {
        runUpdateCheck(manual = false)
    }

    if (showSearch) {
        SearchStorageScreen(onBack = { showSearch = false })
        return
    }

    if (showKept) {
        KeptScreen(onBack = { showKept = false })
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
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("SEARCH & STORAGE MANAGER", color = BrilliantWhite)
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showKept = true },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("KEPT — COMMITMENTS & CONTACTS", color = BrilliantWhite)
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { runUpdateCheck(manual = true) },
            enabled = !checking,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (checking) "CHECKING..." else "CHECK FOR UPDATES", color = BrilliantWhite)
        }
        if (updateStatus != null) {
            Spacer(Modifier.height(6.dp))
            Text(updateStatus!!, color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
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

    val update = pendingUpdate
    if (update != null) {
        var downloading by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!downloading) pendingUpdate = null },
            title = { Text("Update Available: v${update.versionName}") },
            text = {
                Column {
                    Text(update.notes.ifBlank { "A new version of DISKOVA is available." }, color = BrilliantWhite)
                    if (downloading) {
                        Spacer(Modifier.height(8.dp))
                        Text("Downloading APK...", color = MetallicSilver)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !downloading,
                    onClick = {
                        scope.launch {
                            downloading = true
                            if (!UpdateManager.canInstallPackages(ctx)) {
                                UpdateManager.openInstallPermissionSettings(ctx)
                                downloading = false
                                return@launch
                            }
                            val file = UpdateManager.downloadApk(ctx, update.apkUrl, update.versionName)
                            downloading = false
                            if (file != null) {
                                pendingUpdate = null
                                UpdateManager.installApk(ctx, file)
                            } else {
                                updateStatus = "Download failed"
                                pendingUpdate = null
                            }
                        }
                    }
                ) { Text("DOWNLOAD & INSTALL") }
            },
            dismissButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = { pendingUpdate = null }
                ) { Text("LATER", color = RoyTechRed) }
            }
        )
    }
}