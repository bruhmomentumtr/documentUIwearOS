package com.bruhmomentumtr.wearfiles.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException

/**
 * Pure filesystem operations layer backing both the Wear OS UI and SAF helpers.
 */
class FileRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun listDirectory(
        directory: File,
        sortOption: SortOption = SortOption.NAME_ASC,
        showHidden: Boolean = false,
        searchQuery: String = "",
        mimeFilters: List<String> = emptyList(),
        enforceMimeFilter: Boolean = false
    ): Result<List<FileItem>> = withContext(ioDispatcher) {
        runCatching {
            if (!directory.exists() || !directory.isDirectory) {
                throw IOException("Directory does not exist: ${directory.absolutePath}")
            }
            val rawChildren = directory.listFiles()
                ?: throw IOException("Cannot read directory: ${directory.absolutePath}")

            val trimmedQuery = searchQuery.trim()
            val mapped = rawChildren.asSequence()
                .filter { showHidden || !it.name.startsWith(".") }
                .filter {
                    trimmedQuery.isEmpty() || it.name.contains(trimmedQuery, ignoreCase = true)
                }
                .map { file ->
                    val isDir = file.isDirectory
                    val mime = MimeTypeMatcher.mimeTypeForFileName(file.name, isDir)
                    val matchesMime = isDir || MimeTypeMatcher.matches(mime, mimeFilters)
                    val childCount = if (isDir) {
                        runCatching { file.list()?.size }.getOrNull()
                    } else {
                        null
                    }
                    FileItem(
                        file = file,
                        name = file.name,
                        isDirectory = isDir,
                        sizeBytes = if (isDir) 0L else file.length(),
                        lastModified = file.lastModified(),
                        mimeType = mime,
                        childCount = childCount,
                        isHidden = file.name.startsWith("."),
                        matchesMimeFilter = matchesMime
                    )
                }
                .filter { item ->
                    !enforceMimeFilter || item.isDirectory || item.matchesMimeFilter
                }
                .toList()

            sortItems(mapped, sortOption)
        }
    }

    fun sortItems(items: List<FileItem>, sortOption: SortOption): List<FileItem> {
        val comparator: Comparator<FileItem> = when (sortOption) {
            SortOption.NAME_ASC -> compareBy<FileItem> { !it.isDirectory }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

            SortOption.NAME_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }

            SortOption.DATE_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.lastModified }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

            SortOption.SIZE_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.sizeBytes }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        return items.sortedWith(comparator)
    }

    suspend fun createFolder(parentDir: File, name: String): Result<File> = withContext(ioDispatcher) {
        runCatching {
            val sanitized = FileFormatters.sanitizeFileName(name)
            val target = File(parentDir, sanitized)
            if (target.exists()) {
                throw IOException("Already exists: ${target.name}")
            }
            if (!target.mkdirs()) {
                throw IOException("Failed to create folder: ${target.name}")
            }
            target
        }
    }

    suspend fun createEmptyFile(
        parentDir: File,
        desiredName: String,
        mimeType: String? = null
    ): Result<File> = withContext(ioDispatcher) {
        runCatching {
            if (!parentDir.exists() && !parentDir.mkdirs()) {
                throw IOException("Cannot create parent directory")
            }
            val finalName = FileFormatters.ensureExtensionForMime(desiredName, mimeType)
            val target = FileFormatters.uniqueFile(parentDir, finalName, isDirectory = false)
            if (!target.createNewFile()) {
                throw IOException("Failed to create file: ${target.name}")
            }
            target
        }
    }

    suspend fun rename(file: File, newName: String): Result<File> = withContext(ioDispatcher) {
        runCatching {
            val parent = file.parentFile ?: throw IOException("No parent directory")
            val sanitized = FileFormatters.sanitizeFileName(newName)
            val destination = File(parent, sanitized)
            if (destination == file) return@runCatching file
            if (destination.exists()) {
                throw IOException("Target name already exists: $sanitized")
            }
            if (!file.renameTo(destination)) {
                throw IOException("Rename failed")
            }
            destination
        }
    }

    suspend fun delete(files: List<File>): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            var deletedCount = 0
            for (file in files) {
                if (!file.exists()) continue
                val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
                if (!ok) throw IOException("Failed to delete ${file.name}")
                deletedCount++
            }
            deletedCount
        }
    }

    suspend fun paste(clipboard: ClipboardState, targetDir: File): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            if (!targetDir.exists() || !targetDir.isDirectory) {
                throw IOException("Invalid destination folder")
            }
            val canonicalTarget = runCatching { targetDir.canonicalPath }.getOrElse { targetDir.absolutePath }
            var processed = 0

            for (source in clipboard.files) {
                if (!source.exists()) continue
                val canonicalSource = runCatching { source.canonicalPath }.getOrElse { source.absolutePath }

                // Prevent copying or moving a directory into itself
                if (source.isDirectory &&
                    (canonicalTarget == canonicalSource || canonicalTarget.startsWith("$canonicalSource${File.separator}"))
                ) {
                    throw IOException("Cannot paste folder into itself: ${source.name}")
                }

                val destination = FileFormatters.uniqueFile(targetDir, source.name, source.isDirectory)
                when (clipboard.mode) {
                    ClipboardMode.COPY -> {
                        copyRecursively(source, destination)
                    }
                    ClipboardMode.MOVE -> {
                        if (source.parentFile?.canonicalPath == canonicalTarget) {
                            continue
                        }
                        if (!source.renameTo(destination)) {
                            copyRecursively(source, destination)
                            if (!source.deleteRecursively()) {
                                throw IOException("Moved copy succeeded, failed removing source ${source.name}")
                            }
                        }
                    }
                }
                processed++
            }
            processed
        }
    }

    suspend fun readTextPreview(
        file: File,
        maxBytes: Int = MAX_TEXT_PREVIEW_BYTES
    ): Result<TextPreviewResult> = withContext(ioDispatcher) {
        runCatching {
            if (!file.exists() || !file.isFile) {
                throw IOException("File not found")
            }
            val fileLength = file.length()
            val bytesToRead = fileLength.coerceAtMost(maxBytes.toLong()).toInt()
            val buffer = ByteArray(bytesToRead)
            var totalRead = 0
            FileInputStream(file).use { input ->
                while (totalRead < bytesToRead) {
                    val read = input.read(buffer, totalRead, bytesToRead - totalRead)
                    if (read <= 0) break
                    totalRead += read
                }
            }
            val actualBytes = if (totalRead == buffer.size) buffer else buffer.copyOf(totalRead)
            val isBinary = detectBinary(actualBytes)
            val text = if (isBinary) "" else actualBytes.toString(Charsets.UTF_8)
            TextPreviewResult(
                content = text,
                isTruncated = fileLength > maxBytes,
                isBinary = isBinary
            )
        }
    }

    fun getStorageSpace(directory: File): StorageSpaceInfo? = runCatching {
        val total = directory.totalSpace
        val free = directory.usableSpace
        if (total > 0L) StorageSpaceInfo(totalBytes = total, freeBytes = free) else null
    }.getOrNull()

    private fun copyRecursively(source: File, destination: File) {
        if (source.isDirectory) {
            if (!destination.exists() && !destination.mkdirs()) {
                throw IOException("Cannot create folder ${destination.name}")
            }
            source.listFiles()?.forEach { child ->
                copyRecursively(child, File(destination, child.name))
            }
        } else {
            source.copyTo(destination, overwrite = false)
        }
    }

    private fun detectBinary(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        var suspiciousCount = 0
        val sampleSize = bytes.size.coerceAtMost(4096)
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x09 || (b in 0x0E..0x1F)) {
                suspiciousCount++
            }
        }
        return suspiciousCount > sampleSize * 0.15
    }

    companion object {
        const val MAX_TEXT_PREVIEW_BYTES = 64 * 1024
    }
}
