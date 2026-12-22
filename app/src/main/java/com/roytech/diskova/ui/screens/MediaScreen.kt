package com.roytech.diskova.ui.screens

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.roytech.diskova.storage.StorageManager
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch

@Composable
fun MediaScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val storage = remember { StorageManager(ctx) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val media by repo.media.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var playing by remember { mutableStateOf<MediaItemEntity?>(null) }

    val current = playing
    if (current != null && current.localPath != null) {
        MediaPlayerScreen(
            filePath = current.localPath,
            isVideo = current.kind == "video",
            onBack = { playing = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("MEDIA LIBRARY", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))

        if (media.isEmpty()) {
            EmptyState("No media yet", "Share an image or video into DISKOVA.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(media, key = { it.id }) { item ->
                    DiskovaCard(modifier = Modifier.clickable(enabled = item.localPath != null) {
                        playing = item
                    }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    color = BrilliantWhite,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${item.kind.uppercase()} • ${item.sizeBytes / 1024} KB • Tap to play",
                                    color = MutedWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val newPath = storage.moveFileToVault(item.localPath)
                                    if (newPath != null) {
                                        repo.media.update(
                                            item.copy(
                                                localPath = newPath,
                                                isVault = true
                                            )
                                        )
                                        snackbarHostState.showSnackbar("Moved to locked Vault")
                                    } else {
                                        snackbarHostState.showSnackbar("Could not move file to Vault")
                                    }
                                }
                            }) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Lock in Vault",
                                    tint = MutedWhite
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    item.localPath?.let { p ->
                                        try {
                                            val f = java.io.File(p)
                                            if (f.exists()) f.delete()
                                        } catch (_: Exception) {}
                                    }
                                    repo.media.delete(item)
                                }
                            }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = RoyTechRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}