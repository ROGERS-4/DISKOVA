package com.roytech.diskova.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.DocumentEntity
import com.roytech.diskova.storage.StorageManager
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DocumentsScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val storage = remember { StorageManager(ctx) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val docs by repo.documents.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = storage.copyUriToFile(uri, storage.docsDir())
                if (saved != null) {
                    val mime = ctx.contentResolver.getType(uri)
                        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(saved.extension)
                        ?: "application/octet-stream"
                    repo.documents.insert(
                        DocumentEntity(
                            name = saved.name,
                            localPath = saved.absolutePath,
                            mimeType = mime,
                            sizeBytes = saved.length(),
                            createdAt = System.currentTimeMillis(),
                            isVault = false
                        )
                    )
                    snackbarHostState.showSnackbar("Imported ${saved.name}")
                } else {
                    snackbarHostState.showSnackbar("Failed to import file")
                }
            }
        }
    }

    fun openDocument(doc: DocumentEntity) {
        val file = File(doc.localPath)
        if (!file.exists()) {
            scope.launch { snackbarHostState.showSnackbar("File missing") }
            return
        }
        try {
            val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val mime = doc.mimeType
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension)
                ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, "Open with"))
        } catch (_: Exception) {
            scope.launch { snackbarHostState.showSnackbar("No viewer available for this file") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("DOCUMENTS", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { picker.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("IMPORT DOCUMENT FROM STORAGE", color = BrilliantWhite)
        }
        Spacer(Modifier.height(12.dp))

        if (docs.isEmpty()) {
            EmptyState("No documents yet", "Tap IMPORT or share a PDF, DOC, DOCX or TXT into DISKOVA.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(docs, key = { it.id }) { doc ->
                    DiskovaCard(modifier = Modifier.clickable { openDocument(doc) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${doc.mimeType ?: "file"} • ${doc.sizeBytes / 1024} KB • Tap to open",
                                    color = MutedWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val newPath = storage.moveFileToVault(doc.localPath)
                                    if (newPath != null) {
                                        repo.documents.update(doc.copy(localPath = newPath, isVault = true))
                                        snackbarHostState.showSnackbar("Moved to locked Vault")
                                    } else {
                                        snackbarHostState.showSnackbar("Could not move to Vault")
                                    }
                                }
                            }) {
                                Icon(Icons.Filled.Lock, contentDescription = "Lock in Vault", tint = MutedWhite)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    try {
                                        val f = File(doc.localPath)
                                        if (f.exists()) f.delete()
                                    } catch (_: Exception) {}
                                    repo.documents.delete(doc)
                                }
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
}