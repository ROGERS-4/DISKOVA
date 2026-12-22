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
import com.roytech.diskova.storage.VaultFileCrypto
import com.roytech.diskova.storage.VaultPinManager
import java.io.File

class VaultDropHandler(
    private val context: Context,
    private val db: DiskovaDatabase,
    private val storage: StorageManager
) {
    suspend fun handleIntent(intent: Intent): Int {
        var saved = 0
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
                val type = intent.type ?: "*/*"
                if (uri != null && saveEncryptedToVault(uri, type)) saved++
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!text.isNullOrBlank()) {
                    saveTextToVault(text, intent.getStringExtra(Intent.EXTRA_SUBJECT))
                    saved++
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris: List<Uri> = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM) ?: emptyList()
                val type = intent.type ?: "*/*"
                uris.forEach { uri ->
                    if (saveEncryptedToVault(uri, type)) saved++
                }
            }
        }
        return saved
    }

    /** Encrypts file into vault dir and records it in Media/Docs with isVault = true. */
    suspend fun saveEncryptedToVault(uri: Uri, mime: String): Boolean {
        val resolvedMime = mime.takeIf { it != "*/*" }
            ?: context.contentResolver.getType(uri)
            ?: "application/octet-stream"

        val tmpDir = File(context.cacheDir, "vault_import").apply { mkdirs() }
        val tempFile = storage.copyUriToFile(uri, tmpDir) ?: return false
        val encrypted = VaultFileCrypto.encryptFile(tempFile, storage.vaultDir())
        tempFile.delete()
        if (encrypted == null) return false

        val now = System.currentTimeMillis()
        val cleanName = encrypted.name.removeSuffix(".enc")
        val isMedia = resolvedMime.startsWith("image/") || resolvedMime.startsWith("video/")
        val category = CategoryRules.detectCategory(resolvedMime, cleanName)

        if (isMedia) {
            db.mediaDao().insert(
                MediaItemEntity(
                    title = cleanName,
                    localPath = encrypted.absolutePath,
                    sourceUrl = null,
                    mimeType = resolvedMime,
                    kind = if (resolvedMime.startsWith("video/")) "video" else "image",
                    sizeBytes = encrypted.length(),
                    createdAt = now,
                    isVault = true,
                    category = category,
                    tags = "vault",
                    isFavorite = false
                )
            )
        } else {
            db.documentDao().insert(
                DocumentEntity(
                    name = cleanName,
                    localPath = encrypted.absolutePath,
                    mimeType = resolvedMime,
                    sizeBytes = encrypted.length(),
                    createdAt = now,
                    isVault = true,
                    category = category,
                    tags = "vault",
                    isFavorite = false
                )
            )
        }
        return true
    }

    /** Called when user taps Lock on an existing Media item — encrypts and marks vault. */
    suspend fun lockMediaItem(item: MediaItemEntity): Boolean {
        val src = File(item.localPath ?: return false)
        if (!src.exists()) return false
        val encrypted = VaultFileCrypto.encryptFile(src, storage.vaultDir()) ?: return false
        src.delete()
        db.mediaDao().update(
            item.copy(
                localPath = encrypted.absolutePath,
                isVault = true,
                tags = mergeTag(item.tags, "vault")
            )
        )
        return true
    }

    /** Called when user taps Lock on an existing Document — encrypts and marks vault. */
    suspend fun lockDocumentItem(doc: DocumentEntity): Boolean {
        val src = File(doc.localPath)
        if (!src.exists()) return false
        val encrypted = VaultFileCrypto.encryptFile(src, storage.vaultDir()) ?: return false
        src.delete()
        db.documentDao().update(
            doc.copy(
                localPath = encrypted.absolutePath,
                isVault = true,
                tags = mergeTag(doc.tags, "vault")
            )
        )
        return true
    }

    private fun mergeTag(existing: String, tag: String): String {
        val set = existing.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
        set.add(tag)
        return set.joinToString(",")
    }

    private suspend fun saveTextToVault(text: String, subject: String?) {
        val now = System.currentTimeMillis()
        val trimmed = text.trim()
        val isUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
        val encryptedBody = VaultCrypto.encrypt(trimmed)
        db.vaultDao().insert(
            VaultEntryEntity(
                kind = if (isUrl) "link" else "text",
                title = subject?.takeIf { it.isNotBlank() } ?: if (isUrl) {
                    try { Uri.parse(trimmed).host ?: "vault link" } catch (_: Exception) { "vault link" }
                } else "Vault text",
                body = encryptedBody,
                url = if (isUrl) trimmed else null,
                category = "vault_drop",
                createdAt = now,
                updatedAt = now
            )
        )
    }

    /** Optional panic wipe when wrong PIN reaches threshold. */
    suspend fun panicWipe() {
        storage.vaultDir().deleteRecursively()
        storage.vaultDir().mkdirs()
        VaultFileCrypto.wipeDecryptedCache(context)
        VaultPinManager.lock()
    }
}