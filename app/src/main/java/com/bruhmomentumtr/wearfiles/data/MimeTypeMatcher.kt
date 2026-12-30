package com.bruhmomentumtr.wearfiles.data

import java.util.Locale

/**
 * Pure-Kotlin MIME type resolver and matcher so DocumentsUI filtering works reliably
 * across Wear OS devices (where platform MimeTypeMap entries vary) and in JVM unit tests.
 */
object MimeTypeMatcher {

    const val MIME_TYPE_DIR = "vnd.android.document/directory"
    const val MIME_TYPE_OCTET_STREAM = "application/octet-stream"

    private val extensionToMime: Map<String, String> = mapOf(
        // Plain text & code
        "txt" to "text/plain",
        "log" to "text/plain",
        "md" to "text/markdown",
        "markdown" to "text/markdown",
        "csv" to "text/csv",
        "tsv" to "text/tab-separated-values",
        "html" to "text/html",
        "htm" to "text/html",
        "css" to "text/css",
        "xml" to "application/xml",
        "json" to "application/json",
        "yaml" to "application/x-yaml",
        "yml" to "application/x-yaml",
        "toml" to "application/toml",
        "ini" to "text/plain",
        "cfg" to "text/plain",
        "conf" to "text/plain",
        "properties" to "text/plain",
        "sh" to "text/x-shellscript",
        "kt" to "text/x-kotlin",
        "kts" to "text/x-kotlin",
        "java" to "text/x-java-source",
        "py" to "text/x-python",
        "js" to "application/javascript",
        "ts" to "text/typescript",
        "c" to "text/x-c",
        "cpp" to "text/x-c++src",
        "h" to "text/x-chdr",
        "rs" to "text/x-rust",
        "go" to "text/x-go",
        "sql" to "application/sql",

        // Documents & office
        "pdf" to "application/pdf",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "odt" to "application/vnd.oasis.opendocument.text",
        "rtf" to "application/rtf",
        "epub" to "application/epub+zip",

        // Images
        "png" to "image/png",
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "bmp" to "image/bmp",
        "heic" to "image/heic",
        "heif" to "image/heif",
        "svg" to "image/svg+xml",
        "ico" to "image/x-icon",

        // Audio
        "mp3" to "audio/mpeg",
        "wav" to "audio/wav",
        "ogg" to "audio/ogg",
        "oga" to "audio/ogg",
        "flac" to "audio/flac",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "opus" to "audio/opus",
        "mid" to "audio/midi",

        // Video
        "mp4" to "video/mp4",
        "m4v" to "video/mp4",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "avi" to "video/x-msvideo",
        "mov" to "video/quicktime",
        "3gp" to "video/3gpp",

        // Archives & packages
        "zip" to "application/zip",
        "tar" to "application/x-tar",
        "gz" to "application/gzip",
        "tgz" to "application/gzip",
        "bz2" to "application/x-bzip2",
        "xz" to "application/x-xz",
        "7z" to "application/x-7z-compressed",
        "rar" to "application/vnd.rar",
        "apk" to "application/vnd.android.package-archive",
        "jar" to "application/java-archive",

        // Watch / fitness / data
        "gpx" to "application/gpx+xml",
        "kml" to "application/vnd.google-earth.kml+xml",
        "fit" to "application/octet-stream",
        "db" to "application/x-sqlite3",
        "sqlite" to "application/x-sqlite3",
        "vcf" to "text/vcard",
        "ics" to "text/calendar",
        "pem" to "application/x-pem-file",
        "crt" to "application/x-x509-ca-cert",
        "ovpn" to "application/x-openvpn-profile"
    )

    private val mimeToPreferredExtension: Map<String, String> = mapOf(
        "text/plain" to "txt",
        "text/markdown" to "md",
        "text/csv" to "csv",
        "text/html" to "html",
        "application/json" to "json",
        "application/xml" to "xml",
        "application/pdf" to "pdf",
        "image/png" to "png",
        "image/jpeg" to "jpg",
        "image/webp" to "webp",
        "image/gif" to "gif",
        "audio/mpeg" to "mp3",
        "audio/wav" to "wav",
        "audio/ogg" to "ogg",
        "video/mp4" to "mp4",
        "application/zip" to "zip",
        "application/vnd.android.package-archive" to "apk"
    )

    fun mimeTypeForFileName(fileName: String, isDirectory: Boolean = false): String {
        if (isDirectory) return MIME_TYPE_DIR
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex == fileName.lastIndex) return MIME_TYPE_OCTET_STREAM
        val ext = fileName.substring(dotIndex + 1).lowercase(Locale.ROOT)
        return extensionToMime[ext] ?: MIME_TYPE_OCTET_STREAM
    }

    fun preferredExtensionForMime(mimeType: String?): String? {
        val normalized = mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
            ?: return null
        if (normalized.isEmpty() ||
            normalized == "*/*" ||
            normalized == MIME_TYPE_OCTET_STREAM ||
            normalized.endsWith("/*")
        ) {
            return null
        }
        return mimeToPreferredExtension[normalized]
            ?: extensionToMime.entries.firstOrNull { it.value == normalized }?.key
    }

    /**
     * Checks whether [candidateMime] satisfies any filter in [filters].
     * Empty [filters] or wildcard-all matches everything.
     */
    fun matches(candidateMime: String, filters: List<String>): Boolean {
        if (filters.isEmpty()) return true
        val normalizedCandidate = candidateMime.substringBefore(';').trim().lowercase(Locale.ROOT)
        return filters.any { rawFilter ->
            val filter = rawFilter.substringBefore(';').trim().lowercase(Locale.ROOT)
            when {
                filter.isEmpty() || filter == "*" || filter == "*/*" -> true
                filter.endsWith("/*") -> {
                    val prefix = filter.removeSuffix("*")
                    normalizedCandidate.startsWith(prefix)
                }
                else -> normalizedCandidate == filter
            }
        }
    }

    fun isTextPreviewable(fileName: String, mimeType: String): Boolean {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        if (lowerMime.startsWith("text/")) return true
        if (lowerMime in setOf(
                "application/json",
                "application/xml",
                "application/javascript",
                "application/x-yaml",
                "application/toml",
                "application/sql",
                "application/gpx+xml",
                "application/vnd.google-earth.kml+xml",
                "application/x-pem-file",
                "application/x-openvpn-profile"
            )
        ) return true

        val lowerName = fileName.lowercase(Locale.ROOT)
        return lowerName.endsWith(".env") ||
            lowerName.endsWith(".gitignore") ||
            lowerName.endsWith(".gradle") ||
            lowerName.endsWith(".pro")
    }

    fun isImagePreviewable(mimeType: String): Boolean {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        return lowerMime in setOf(
            "image/png",
            "image/jpeg",
            "image/webp",
            "image/gif",
            "image/bmp"
        )
    }
}
