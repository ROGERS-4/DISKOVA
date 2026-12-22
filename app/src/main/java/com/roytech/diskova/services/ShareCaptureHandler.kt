package com.roytech.diskova.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.roytech.diskova.data.database.DiskovaDatabase
import com.roytech.diskova.data.database.DocumentEntity
import com.roytech.diskova.data.database.MediaItemEntity
import com.roytech.diskova.data.database.VaultEntryEntity
import com.roytech.diskova.storage.StorageManager
import com.roytech.diskova.storage.VaultCrypto

class ShareCaptureHandler(
    private val context: Context,
    private val db: DiskovaDatabase,
    private val storage: StorageManager
) {
    suspend fun handleIntent(intent: Intent): ShareResult {
        return when (intent.action) {
            Intent.ACTION_SEND -> handleSingle(intent)
            Intent.ACTION_SEND_MULTIPLE -> handleMultiple(intent)
            Intent.ACTION_VIEW -> handleView(intent)
            else -> ShareResult(0, "Unsupported action")
        }
    }

    private suspend fun handleSingle(intent: Intent): ShareResult {
        val type = intent.type ?: "*/*"
        var count = 0

        val streamUri: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        if (streamUri != null) {
            if (saveStream(streamUri, type)) count++
        }

        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (!text.isNullOrBlank()) {
            saveTextOrUrl(text, intent.getStringExtra(Intent.EXTRA_SUBJECT))
            count++
        }

        return ShareResult(count, if (count > 0) "Saved $count item(s)" else "Nothing to save")
    }

    private suspend fun handleMultiple(intent: Intent): ShareResult {
        val uris: List<Uri> = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM) ?: emptyList()
        val type = intent.type ?: "*/*"
        var count = 0
        for (uri in uris) {
            if (saveStream(uri, type)) count++
        }
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (uris.isEmpty() && !text.isNullOrBlank()) {
            saveTextOrUrl(text, intent.getStringExtra(Intent.EXTRA_SUBJECT))
            count++
        }
        return ShareResult(count, if (count > 0) "Saved $count item(s)" else "Nothing to save")
    }

    private suspend fun handleView(intent: Intent): ShareResult {
        val uri: Uri = intent.data ?: return ShareResult(0, "No URI")
        val ok = saveStream(uri, intent.type ?: "*/*")
        return ShareResult(if (ok) 1 else 0, if (ok) "Saved" else "Failed to save")
    }

    private suspend fun saveStream(uri: Uri, mime: String): Boolean {
        val resolvedMime = mime.takeIf { it != "*/*" }
            ?: context.contentResolver.getType(uri)
            ?: "application/octet-stream"

        val isMedia = resolvedMime.startsWith("image/") || resolvedMime.startsWith("video/")
        val targetDir = if (isMedia) storage.mediaDir() else storage.docsDir()
        val file = storage.copyUriToFile(uri, targetDir) ?: return false
        val now = System.currentTimeMillis()
        val size = file.length()
        val name = file.name
        val category = CategoryRules.detectCategory(resolvedMime, name)

        if (isMedia) {
            db.mediaDao().insert(
                MediaItemEntity(
                    title = name,
                    localPath = file.absolutePath,
                    sourceUrl = null,
                    mimeType = resolvedMime,
                    kind = if (resolvedMime.startsWith("video/")) "video" else "image",
                    sizeBytes = size,
                    createdAt = now,
                    isVault = false,
                    category = category,
                    tags = "",
                    isFavorite = false
                )
            )
        } else {
            db.documentDao().insert(
                DocumentEntity(
                    name = name,
                    localPath = file.absolutePath,
                    mimeType = resolvedMime,
                    sizeBytes = size,
                    createdAt = now,
                    isVault = false,
                    category = category,
                    tags = "",
                    isFavorite = false
                )
            )
        }
        return true
    }

    private suspend fun saveTextOrUrl(text: String, subject: String?) {
        val now = System.currentTimeMillis()
        val trimmed = text.trim()
        val isUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
        val encryptedBody = VaultCrypto.encrypt(trimmed)

        if (isUrl) {
            val host = try { Uri.parse(trimmed).host ?: "link" } catch (_: Exception) { "link" }
            db.vaultDao().insert(
                VaultEntryEntity(
                    kind = "link",
                    title = subject?.takeIf { it.isNotBlank() } ?: host,
                    body = encryptedBody,
                    url = trimmed,
                    category = "shared",
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            db.vaultDao().insert(
                VaultEntryEntity(
                    kind = "text",
                    title = subject?.takeIf { it.isNotBlank() } ?: "Shared text",
                    body = encryptedBody,
                    url = null,
                    category = "shared",
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    data class ShareResult(val count: Int, val message: String)
}