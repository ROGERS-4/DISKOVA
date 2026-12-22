package com.roytech.diskova.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

class StorageManager(private val context: Context) {

    fun mediaDir(): File = File(context.filesDir, "media").apply { mkdirs() }
    fun docsDir(): File = File(context.filesDir, "documents").apply { mkdirs() }
    fun vaultDir(): File = File(context.filesDir, "vault").apply { mkdirs() }

    fun copyUriToFile(uri: Uri, targetDir: File, preferredName: String? = null): File? {
        val resolver = context.contentResolver
        val displayName = preferredName ?: queryDisplayName(uri) ?: "file_${System.currentTimeMillis()}"
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dest = File(targetDir, safeName)

        return try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            if (dest.exists() && dest.length() > 0) dest else null
        } catch (_: Exception) {
            if (dest.exists()) dest.delete()
            null
        }
    }

    fun moveFileToVault(sourcePath: String?): String? {
        if (sourcePath.isNullOrBlank()) return null
        return try {
            val src = File(sourcePath)
            if (!src.exists()) return null
            val dest = File(vaultDir(), src.name)
            if (dest.exists()) dest.delete()
            if (src.renameTo(dest)) {
                dest.absolutePath
            } else {
                src.copyTo(dest, overwrite = true)
                src.delete()
                dest.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }

    fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) { null }
    }

    fun querySize(uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        } catch (_: Exception) { 0L }
    }

    fun mediaUsedBytes(): Long = mediaDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
    fun docsUsedBytes(): Long = docsDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
    fun vaultUsedBytes(): Long = vaultDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
    fun totalUsedBytes(): Long = mediaUsedBytes() + docsUsedBytes() + vaultUsedBytes()
}