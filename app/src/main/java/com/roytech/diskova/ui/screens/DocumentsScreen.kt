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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.DocumentEntity
import com.roytech.diskova.data.database.TagEntity
import com.roytech.diskova.services.CategoryRules
import com.roytech.diskova.storage.StorageManager
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MetallicSilver
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch
import java.io.File

private enum class DocFilter(val label: String) {
    All("All"),
    Favorites("★ Favorites"),
    Uncategorized("Uncategorized"),
    Large("Large >50MB"),
    Recent("Recent")
}

@Composable
fun DocumentsScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val storage = remember { StorageManager(ctx) }
    val scope = rememberCoroutineScope()
    val docs by repo.documents.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    var filter by remember { mutableStateOf(DocFilter.All) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showTagDialog by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = storage.copyUriToFile(uri, storage.docsDir())
                if (saved != null) {
                    val mime = ctx.contentResolver.getType(uri)
                        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(saved.extension)
                        ?: "application/octet-stream"
                    val category = CategoryRules.detectCategory(mime, saved.name)
                    repo.documents.insert(
                        DocumentEntity(
                            name = saved.name,
                            localPath = saved.absolutePath,
                            mimeType = mime,
                            sizeBytes = saved.length(),
                            createdAt = System.currentTimeMillis(),
                            isVault = false,
                            category = category,
                            tags = "",
                            isFavorite = false
                        )
                    )
                }
            }
        }
    }

    fun openDocument(doc: DocumentEntity) {
        val file = File(doc.localPath)
        if (!file.exists()) return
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
        }
    }

    val filtered = when (filter) {
        DocFilter.All -> docs
        DocFilter.Favorites -> docs.filter { it.isFavorite }
        DocFilter.Uncategorized -> docs.filter { it.tags.isBlank() && it.category == "other" }
        DocFilter.Large -> docs.filter { it.sizeBytes > 50L * 1024 * 1024 }
        DocFilter.Recent -> docs.take(20)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "DOCUMENTS",
                color = BrilliantWhite,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                selectMode = !selectMode
                selectedIds = emptySet()
            }) {
                Text(if (selectMode) "DONE" else "SELECT", color = BrilliantWhite)
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { picker.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("IMPORT DOCUMENT FROM STORAGE", color = BrilliantWhite)
        }

        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DocFilter.values()) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (selectMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            val chosen = docs.filter { it.id in selectedIds }
                            chosen.forEach { doc ->
                                val newPath = storage.moveFileToVault(doc.localPath)
                                if (newPath != null) {
                                    repo.documents.update(doc.copy(localPath = newPath, isVault = true))
                                }
                            }
                            selectedIds = emptySet()
                            selectMode = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("LOCK") }

                Button(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { showTagDialog = true },
                    modifier = Modifier.weight(1f)
                ) { Text("TAG") }

                Button(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            val chosen = docs.filter { it.id in selectedIds }
                            chosen.forEach { doc ->
                                try {
                                    val f = File(doc.localPath)
                                    if (f.exists()) f.delete()
                                } catch (_: Exception) {}
                            }
                            repo.documents.deleteAll(chosen)
                            selectedIds = emptySet()
                            selectMode = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("DELETE") }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (filtered.isEmpty()) {
            EmptyState("No documents here", "Tap IMPORT or change the filter.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { doc ->
                    val isSelected = doc.id in selectedIds
                    DiskovaCard(modifier = Modifier.clickable {
                        if (selectMode) {
                            selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                        } else {
                            openDocument(doc)
                        }
                    }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectMode) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.StarBorder,
                                    contentDescription = "Select",
                                    tint = if (isSelected) RoyTechRed else MutedWhite,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${CategoryRules.labelFor(doc.category)} • ${doc.sizeBytes / 1024} KB",
                                    color = MutedWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (doc.tags.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tags: ${doc.tags.split(',').joinToString(" • ") { it.trim() }}",
                                        color = MetallicSilver,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            if (!selectMode) {
                                IconButton(onClick = {
                                    scope.launch {
                                        repo.documents.update(doc.copy(isFavorite = !doc.isFavorite))
                                    }
                                }) {
                                    Icon(
                                        imageVector = if (doc.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = "Favorite",
                                        tint = if (doc.isFavorite) RoyTechRed else MutedWhite
                                    )
                                }

                                IconButton(onClick = {
                                    scope.launch {
                                        val newPath = storage.moveFileToVault(doc.localPath)
                                        if (newPath != null) {
                                            repo.documents.update(doc.copy(localPath = newPath, isVault = true))
                                        }
                                    }
                                }) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Lock", tint = MutedWhite)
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
        }

        DiskovaFooter()
    }

    if (showTagDialog) {
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text("Add Tag to Selected") },
            text = {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Tag name (e.g. School, Work)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cleaned = tagInput.trim()
                    if (cleaned.isNotBlank()) {
                        scope.launch {
                            val chosen = docs.filter { it.id in selectedIds }
                            val updated = chosen.map { doc ->
                                val existing = doc.tags.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
                                existing.add(cleaned)
                                doc.copy(tags = existing.joinToString(","))
                            }
                            repo.documents.updateAll(updated)
                            repo.tags.insert(TagEntity(name = cleaned))
                        }
                    }
                    tagInput = ""
                    showTagDialog = false
                    selectedIds = emptySet()
                    selectMode = false
                }) { Text("ADD") }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) { Text("Cancel") }
            }
        )
    }
}