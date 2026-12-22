package com.roytech.diskova.services

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.DownloadRecordEntity
import com.roytech.diskova.data.database.MediaItemEntity
import com.roytech.diskova.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = inputData.getString("url") ?: return@withContext Result.failure()
        val recordId = inputData.getLong("recordId", 0L)
        val wifiOnly = inputData.getBoolean("wifiOnly", false)

        val app = applicationContext as? DiskovaApp ?: return@withContext Result.failure()
        val db = app.database
        val storage = StorageManager(applicationContext)

        val record = DownloadRecordEntity(
            id = recordId,
            url = url,
            status = "RUNNING",
            progress = 0,
            createdAt = System.currentTimeMillis()
        )

        if (recordId > 0) {
            db.downloadDao().update(record)
        } else {
            val newId = db.downloadDao().insert(record)
            db.downloadDao().update(record.copy(id = newId))
        }

        if (wifiOnly && !isOnWifi(applicationContext)) {
            db.downloadDao().update(record.copy(status = "FAILED", error = "Wi-Fi only preference enabled"))
            return@withContext Result.failure()
        }

        try {
            val parsed = URL(url)
            val conn = (parsed.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Diskova/1.0")
            }
            conn.connect()

            if (conn.responseCode !in 200..299) {
                db.downloadDao().update(
                    record.copy(status = "FAILED", error = "HTTP ${conn.responseCode}")
                )
                return@withContext Result.failure()
            }

            val contentType = conn.contentType ?: "application/octet-stream"
            val disposition = conn.getHeaderField("Content-Disposition") ?: ""
            val fileName = extractFileName(disposition, parsed.path) ?: "download_${System.currentTimeMillis()}"
            val isMedia = contentType.startsWith("image/") || contentType.startsWith("video/")
            val targetDir = if (isMedia) storage.mediaDir() else storage.docsDir()

            val existingFiles = targetDir.listFiles()?.map { it.name } ?: emptyList()
            val finalName = if (existingFiles.contains(fileName)) {
                val dot = fileName.lastIndexOf('.')
                val base = if (dot > 0) fileName.substring(0, dot) else fileName
                val ext = if (dot > 0) fileName.substring(dot) else ""
                "${base}_${System.currentTimeMillis()}$ext"
            } else fileName

            val dest = File(targetDir, finalName)
            val totalBytes = conn.contentLengthLong

            conn.inputStream.use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    var totalRead = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalRead += bytesRead
                        if (totalBytes > 0) {
                            val pct = ((totalRead * 100) / totalBytes).toInt()
                            if (pct % 10 == 0) {
                                db.downloadDao().update(record.copy(progress = pct))
                            }
                        }
                    }
                }
            }

            val size = dest.length()
            if (size <= 0) {
                dest.delete()
                db.downloadDao().update(record.copy(status = "FAILED", error = "Empty file"))
                return@withContext Result.failure()
            }

            val now = System.currentTimeMillis()
            if (isMedia) {
                db.mediaDao().insert(
                    MediaItemEntity(
                        title = finalName,
                        localPath = dest.absolutePath,
                        sourceUrl = url,
                        mimeType = contentType,
                        kind = if (contentType.startsWith("video/")) "video" else "image",
                        sizeBytes = size,
                        createdAt = now,
                        isVault = false
                    )
                )
            } else {
                db.documentDao().insert(
                    com.roytech.diskova.data.database.DocumentEntity(
                        name = finalName,
                        localPath = dest.absolutePath,
                        mimeType = contentType,
                        sizeBytes = size,
                        createdAt = now,
                        isVault = false
                    )
                )
            }

            db.downloadDao().update(
                record.copy(
                    status = "DONE",
                    progress = 100,
                    targetPath = dest.absolutePath
                )
            )
            Result.success()
        } catch (e: Exception) {
            db.downloadDao().update(
                record.copy(status = "FAILED", error = e.message ?: "Download failed")
            )
            Result.failure()
        }
    }

    private fun extractFileName(disposition: String, path: String): String? {
        val match = Regex("filename=\"?([^\";]+)\"?").find(disposition)
        if (match != null) return match.groupValues[1].replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val last = path.substringAfterLast('/', "")
        return last.takeIf { it.isNotBlank() }?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    private fun isOnWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}