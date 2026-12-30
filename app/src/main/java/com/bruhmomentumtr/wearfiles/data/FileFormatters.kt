package com.bruhmomentumtr.wearfiles.data

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FileFormatters {

    private val units = arrayOf("B", "KB", "MB", "GB", "TB")

    fun formatSize(bytes: Long): String {
        if (bytes < 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
            .coerceAtMost(units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (value >= 100.0) {
            String.format(Locale.US, "%.0f %s", value, units[digitGroups])
        } else {
            String.format(Locale.US, "%.1f %s", value, units[digitGroups])
        }
    }

    fun formatShortDate(epochMillis: Long, locale: Locale = Locale.getDefault()): String {
        if (epochMillis <= 0L) return ""
        val formatter = SimpleDateFormat("dd MMM HH:mm", locale)
        return formatter.format(Date(epochMillis))
    }

    /**
     * Generates a non-colliding file inside [parentDir] (e.g. `notes.txt` -> `notes (1).txt`).
     */
    fun uniqueFile(parentDir: File, desiredName: String, isDirectory: Boolean = false): File {
        val sanitized = sanitizeFileName(desiredName)
        var candidate = File(parentDir, sanitized)
        if (!candidate.exists()) return candidate

        val (baseName, extension) = if (!isDirectory) {
            val dot = sanitized.lastIndexOf('.')
            if (dot > 0 && dot < sanitized.lastIndex) {
                sanitized.substring(0, dot) to sanitized.substring(dot)
            } else {
                sanitized to ""
            }
        } else {
            sanitized to ""
        }

        var counter = 1
        while (candidate.exists()) {
            candidate = File(parentDir, "$baseName ($counter)$extension")
            counter++
        }
        return candidate
    }

    fun sanitizeFileName(rawName: String): String {
        val cleaned = rawName.trim()
            .replace('/', '_')
            .replace('\\', '_')
            .replace('\u0000', '_')
        return when {
            cleaned.isEmpty() || cleaned == "." || cleaned == ".." -> "untitled"
            else -> cleaned
        }
    }

    fun ensureExtensionForMime(rawTitle: String, mimeType: String?): String {
        val sanitized = sanitizeFileName(rawTitle)
        if (sanitized.contains('.') && !sanitized.endsWith('.')) return sanitized
        val ext = MimeTypeMatcher.preferredExtensionForMime(mimeType) ?: return sanitized
        return "$sanitized.$ext"
    }
}
