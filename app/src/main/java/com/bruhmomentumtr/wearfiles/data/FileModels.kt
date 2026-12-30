package com.bruhmomentumtr.wearfiles.data

import java.io.File

data class StorageSpaceInfo(
    val totalBytes: Long,
    val freeBytes: Long
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class StorageRootType {
    INTERNAL,
    APP_FILES,
    DOWNLOADS,
    DOCUMENTS,
    PICTURES,
    MUSIC,
    DCIM
}

data class StorageRoot(
    val id: String,
    val type: StorageRootType,
    val directory: File,
    val isQuickFolder: Boolean,
    val spaceInfo: StorageSpaceInfo? = null
)

data class FileItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String,
    val childCount: Int? = null,
    val isHidden: Boolean = name.startsWith("."),
    val matchesMimeFilter: Boolean = true
) {
    val path: String get() = file.absolutePath
}

enum class SortOption {
    NAME_ASC,
    NAME_DESC,
    DATE_DESC,
    SIZE_DESC
}

enum class ClipboardMode {
    COPY,
    MOVE
}

data class ClipboardState(
    val mode: ClipboardMode,
    val files: List<File>
)

data class TextPreviewResult(
    val content: String,
    val isTruncated: Boolean,
    val isBinary: Boolean
)
