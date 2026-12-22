package com.roytech.diskova.services

object CategoryRules {
    fun detectCategory(mime: String?, fileName: String?): String {
        val m = (mime ?: "").lowercase()
        val ext = (fileName ?: "").substringAfterLast('.', "").lowercase()

        return when {
            m.startsWith("image/") || ext in listOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic") -> "image"
            m.startsWith("video/") || ext in listOf("mp4", "mkv", "mov", "avi", "3gp", "webm") -> "video"
            m.startsWith("audio/") || ext in listOf("mp3", "wav", "m4a", "aac", "ogg", "flac") -> "audio"
            m == "application/pdf" || ext == "pdf" -> "pdf"
            ext in listOf("doc", "docx") || m.contains("word") -> "word"
            ext in listOf("txt", "md", "csv") || m.startsWith("text/plain") -> "text"
            m == "text/calendar" || ext == "ics" -> "calendar"
            ext in listOf("zip", "rar", "7z", "tar", "gz") -> "archive"
            else -> "other"
        }
    }

    fun labelFor(category: String): String = when (category) {
        "image" -> "Image"
        "video" -> "Video"
        "audio" -> "Audio"
        "pdf" -> "PDF"
        "word" -> "Word"
        "text" -> "Text"
        "calendar" -> "Calendar"
        "archive" -> "Archive"
        else -> "Other"
    }
}