package com.roytech.diskova.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
fun HomeScreen(openUpdateOnLaunch: Boolean = false) {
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
    var showUpdateDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val appVersionName = remember {
        try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "unknown"
        } catch (_: Exception) { "unknown" }
    }
    val appVersionCode = remember {
        try {
            val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (_: Exception) { 0L }
    }

    fun runUpdateCheck(manual: Boolean) {
        scope.launch {
            checking = true
            val info = UpdateManager.checkForUpdate(ctx)
            checking = false
            if (info != null) {
                pendingUpdate = info
                UpdateManager.showUpdateNotification(ctx, info)
                if (openUpdateOnLaunch || manual) {
                    showUpdateDialog = true
                }
            } else if (manual) {
                updateStatus = "DISKOVA is up to date (v$appVersionName)"
            }
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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

        // Update banner
        val update = pendingUpdate
        if (update != null) {
            Spacer(Modifier.height(12.dp))
            DiskovaCard(
                modifier = Modifier.clickable { showUpdateDialog = true }
            ) {
                Text(
                    "UPDATE v${update.versionName} AVAILABLE — TAP TO INSTALL",
                    color = RoyTechRed,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    UpdateManager.UPDATE_MESSAGE,
                    color = BrilliantWhite,
                    style = MaterialTheme.typography.bodyMedium
                )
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

        // Version Inspector Card (new in v1.4.0)
        Spacer(Modifier.height(20.dp))
        Text("SYSTEM", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        DiskovaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "DISKOVA v$appVersionName",
                        color = BrilliantWhite,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Build $appVersionCode • Everything worth keeping",
                        color = MutedWhite,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                TextButton(onClick = {
                    try {
                        val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ROGERS-4/DISKOVA/releases"))
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(i)
                    } catch (_: Exception) {}
                }) {
                    Text("RELEASES", color = RoyTechRed)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        DiskovaFooter()
    }

    if (showUpdateDialog && pendingUpdate != null) {
        UpdateDialog(
            info = pendingUpdate!!,
            onDismiss = { showUpdateDialog = false }
        )
    }
}