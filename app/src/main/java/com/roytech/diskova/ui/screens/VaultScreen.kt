package com.roytech.diskova.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.DocumentEntity
import com.roytech.diskova.data.database.MediaItemEntity
import com.roytech.diskova.data.database.VaultEntryEntity
import com.roytech.diskova.storage.VaultCrypto
import com.roytech.diskova.storage.VaultPinManager
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun VaultScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val scope = rememberCoroutineScope()

    var unlocked by remember { mutableStateOf(VaultPinManager.isUnlocked) }
    var hasPin by remember { mutableStateOf(VaultPinManager.hasPin(ctx)) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var playingVaultMedia by remember { mutableStateOf<MediaItemEntity?>(null) }

    DisposableEffect(Unit) {
        onDispose { VaultPinManager.lock() }
    }

    val currentMedia = playingVaultMedia
    if (currentMedia != null && currentMedia.localPath != null) {
        MediaPlayerScreen(
            filePath = currentMedia.localPath,
            isVideo = currentMedia.kind == "video",
            onBack = { playingVaultMedia = null }
        )
        return
    }

    if (!hasPin) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyTechRed)
            Spacer(Modifier.height(12.dp))
            Text("SET VAULT PIN", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text("Vault entries and locked files are protected on this device.", color = MutedWhite)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinInput = it },
                label = { Text("4–6 digit PIN") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                if (pinInput.length < 4) {
                    pinError = "PIN must be at least 4 digits"
                } else {
                    VaultPinManager.setPin(ctx, pinInput)
                    hasPin = true
                    unlocked = true
                    pinInput = ""
                    pinError = null
                }
            }) { Text("CREATE VAULT") }
            if (pinError != null) {
                Spacer(Modifier.height(8.dp))
                Text(pinError!!, color = RoyTechRed)
            }
        }
        return
    }

    if (!unlocked) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyTechRed)
            Spacer(Modifier.height(12.dp))
            Text("VAULT LOCKED", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinInput = it },
                label = { Text("Enter PIN") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                if (VaultPinManager.verifyPin(ctx, pinInput)) {
                    unlocked = true
                    pinInput = ""
                    pinError = null
                } else {
                    pinError = "Incorrect PIN"
                }
            }) { Text("UNLOCK") }
            if (pinError != null) {
                Spacer(Modifier.height(8.dp))
                Text(pinError!!, color = RoyTechRed)
            }
        }
        return
    }

    val entries by repo.vault.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultMedia by repo.media.observeVaultMedia().collectAsStateWithLifecycle(initialValue = emptyList())
    val vaultDocs by repo.documents.observeVaultDocs().collectAsStateWithLifecycle(initialValue = emptyList())

    var showDialog by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    fun openVaultDoc(doc: DocumentEntity) {
        val file = File(doc.localPath)
        if (!file.exists()) return
        try {
            val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val mime = doc.mimeType ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, "Open locked document"))
        } catch (_: Exception) {
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }, containerColor = RoyTechRed) {
                Icon(Icons.Filled.Add, contentDescription = "Add", tint = BrilliantWhite)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "VAULT (UNLOCKED)",
                    color = BrilliantWhite,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    VaultPinManager.lock()
                    unlocked = false
                }) { Text("LOCK", color = RoyTechRed) }
            }
            Spacer(Modifier.height(12.dp))

            if (entries.isEmpty() && vaultMedia.isEmpty() && vaultDocs.isEmpty()) {
                EmptyState("Vault is empty", "Tap + for encrypted notes or lock media/docs from their tabs.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(vaultMedia, key = { "vm-${it.id}" }) { item ->
                        DiskovaCard(modifier = Modifier.clickable(enabled = item.localPath != null) {
                            playingVaultMedia = item
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "[LOCKED ${item.kind.uppercase()}] ${item.title}",
                                        color = BrilliantWhite,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("${item.sizeBytes / 1024} KB • Tap to play", color = MutedWhite)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        item.localPath?.let { p ->
                                            try { File(p).takeIf { it.exists() }?.delete() } catch (_: Exception) {}
                                        }
                                        repo.media.delete(item)
                                    }
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                                }
                            }
                        }
                    }

                    items(vaultDocs, key = { "vd-${it.id}" }) { doc ->
                        DiskovaCard(modifier = Modifier.clickable { openVaultDoc(doc) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "[LOCKED DOC] ${doc.name}",
                                        color = BrilliantWhite,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("${doc.sizeBytes / 1024} KB • Tap to open", color = MutedWhite)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try { File(doc.localPath).takeIf { it.exists() }?.delete() } catch (_: Exception) {}
                                        repo.documents.delete(doc)
                                    }
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                                }
                            }
                        }
                    }

                    items(entries, key = { "ve-${it.id}" }) { entry ->
                        DiskovaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(VaultCrypto.decrypt(entry.body), color = MutedWhite)
                                }
                                IconButton(onClick = {
                                    scope.launch { repo.vault.delete(entry) }
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                                }
                            }
                        }
                    }
                }
            }

            DiskovaFooter()
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text("New Encrypted Entry") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Secret Text") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text("URL (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val t = title.trim().ifBlank { "Untitled" }
                        val rawBody = if (body.isNotBlank()) body.trim() else url.trim()
                        val encryptedBody = VaultCrypto.encrypt(rawBody)
                        val now = System.currentTimeMillis()
                        scope.launch {
                            repo.vault.insert(
                                VaultEntryEntity(
                                    kind = if (url.isNotBlank()) "link" else "note",
                                    title = t,
                                    body = encryptedBody,
                                    url = url.trim().ifBlank { null },
                                    category = "secret",
                                    createdAt = now,
                                    updatedAt = now
                                )
                            )
                        }
                        title = ""; body = ""; url = ""; showDialog = false
                    }) { Text("Save Encrypted") }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}