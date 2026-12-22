package com.roytech.diskova.ui.screens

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch

@Composable
fun DocumentsScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val scope = rememberCoroutineScope()
    val docs by repo.documents.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("DOCUMENTS", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))

        if (docs.isEmpty()) {
            EmptyState("No documents yet", "Share a PDF, DOC, DOCX or TXT file into DISKOVA.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(docs, key = { it.id }) { doc ->
                    DiskovaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${doc.mimeType ?: "file"} • ${doc.sizeBytes / 1024} KB",
                                    color = MutedWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(onClick = {
                                scope.launch { repo.documents.delete(doc) }
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                            }
                        }
                    }
                }
            }
        }
    }
}