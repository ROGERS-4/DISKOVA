package com.roytech.diskova.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.MediaItemEntity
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

private enum class MediaFilter(val label: String) {
    All("All"),
    Favorites("★ Favorites"),
    Uncategorized("Uncategorized"),
    Large("Large >50MB"),
    Recent("Recent")
}

@Composable
fun MediaScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val storage = remember { StorageManager(ctx) }
    val scope = rememberCoroutineScope()
    val media by repo.media.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var playing by remember { mutableStateOf<MediaItemEntity?>(null) }

    var filter by remember { mutableStateOf(MediaFilter.All) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showTagDialog by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    val current = playing
    if (current != null && current.localPath != null) {
        MediaPlayerScreen(
            filePath = current.localPath,
            isVideo = current.kind == "video",
            onBack = { playing = null }
        )
        return
    }

    val filtered = when (filter) {
        MediaFilter.All -> media
        MediaFilter.Favorites -> media.filter { it.isFavorite }
        MediaFilter.Uncategorized -> media.filter { it.tags.isBlank() && it.category == "other" }
        MediaFilter.Large -> media.filter { it.sizeBytes > 50L * 1024 * 1024 }
        MediaFilter.Recent -> media.take(20)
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
                "MEDIA LIBRARY",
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

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MediaFilter.values()) { f ->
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
                            val chosen = media.filter { it.id in selectedIds }
                            chosen.forEach { item ->
                                val newPath = storage.moveFileToVault(item.localPath)
                                if (newPath != null) {
                                    repo.media.update(item.copy(localPath = newPath, isVault = true))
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
                            val chosen = media.filter { it.id in selectedIds }
                            chosen.forEach { item ->
                                item.localPath?.let { p ->
                                    try {
                                        val f = File(p)
                                        if (f.exists()) f.delete()
                                    } catch (_: Exception) {}
                                }
                            }
                            repo.media.deleteAll(chosen)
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
            EmptyState("No media here", "Share content into DISKOVA or change the filter.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    DiskovaCard(modifier = Modifier.clickable {
                        if (selectMode) {
                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                        } else if (item.localPath != null) {
                            playing = item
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
                                Text(
                                    item.title,
                                    color = BrilliantWhite,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${CategoryRules.labelFor(item.category)} • ${item.kind.uppercase()} • ${item.sizeBytes / 1024} KB",
                                    color = MutedWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (item.tags.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tags: ${item.tags.split(',').joinToString(" • ") { it.trim() }}",
                                        color = MetallicSilver,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            if (!selectMode) {
                                IconButton(onClick = {
                                    scope.launch {
                                        repo.media.update(item.copy(isFavorite = !item.isFavorite))
                                    }
                                }) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = "Favorite",
                                        tint = if (item.isFavorite) RoyTechRed else MutedWhite
                                    )
                                }

                                IconButton(onClick = {
                                    scope.launch {
                                        val newPath = storage.moveFileToVault(item.localPath)
                                        if (newPath != null) {
                                            repo.media.update(item.copy(localPath = newPath, isVault = true))
                                        }
                                    }
                                }) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Lock", tint = MutedWhite)
                                }

                                IconButton(onClick = {
                                    scope.launch {
                                        item.localPath?.let { p ->
                                            try {
                                                val f = File(p)
                                                if (f.exists()) f.delete()
                                            } catch (_: Exception) {}
                                        }
                                        repo.media.delete(item)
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
                            val chosen = media.filter { it.id in selectedIds }
                            val updated = chosen.map { item ->
                                val existing = item.tags.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
                                existing.add(cleaned)
                                item.copy(tags = existing.joinToString(","))
                            }
                            repo.media.updateAll(updated)
                            repo.tags.insert(com.roytech.diskova.data.database.TagEntity(name = cleaned))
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