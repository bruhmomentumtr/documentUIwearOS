package com.bruhmomentumtr.wearfiles.provider

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import com.bruhmomentumtr.wearfiles.BuildConfig
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.data.FileFormatters
import com.bruhmomentumtr.wearfiles.data.MimeTypeMatcher
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.LinkedList

/**
 * Full Storage Access Framework (SAF) [DocumentsProvider] for Wear OS.
 *
 * Exposes primary shared storage and app-private storage as real SAF roots so URIs returned by
 * [com.bruhmomentumtr.wearfiles.MainActivity] for `ACTION_OPEN_DOCUMENT`,
 * `ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT_TREE`, and `ACTION_GET_CONTENT` work
 * seamlessly with `DocumentFile`, tree queries, and persistable URI permissions.
 */
class WearDocumentsProvider : DocumentsProvider() {

    private lateinit var codec: DocumentIdCodec

    override fun onCreate(): Boolean {
        val ctx = context ?: return false
        codec = createCodec(ctx)
        return true
    }

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val ctx = context ?: throw FileNotFoundException("No context")
        val result = MatrixCursor(projection ?: DEFAULT_ROOT_PROJECTION)
        val rootsMap = buildRootsMap(ctx)

        rootsMap[DocumentIdCodec.ROOT_PRIMARY]?.let { dir ->
            val rootFlags = Root.FLAG_SUPPORTS_CREATE or
                Root.FLAG_SUPPORTS_IS_CHILD or
                Root.FLAG_SUPPORTS_SEARCH or
                Root.FLAG_LOCAL_ONLY
            result.newRow().apply {
                add(Root.COLUMN_ROOT_ID, DocumentIdCodec.ROOT_PRIMARY)
                add(Root.COLUMN_DOCUMENT_ID, "${DocumentIdCodec.ROOT_PRIMARY}:")
                add(Root.COLUMN_TITLE, ctx.getString(R.string.storage_internal))
                add(Root.COLUMN_SUMMARY, dir.absolutePath)
                add(Root.COLUMN_FLAGS, rootFlags)
                add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
                add(Root.COLUMN_AVAILABLE_BYTES, dir.usableSpace)
                add(Root.COLUMN_CAPACITY_BYTES, dir.totalSpace)
                add(Root.COLUMN_MIME_TYPES, "*/*")
            }
        }

        rootsMap[DocumentIdCodec.ROOT_APP_FILES]?.let { dir ->
            val rootFlags = Root.FLAG_SUPPORTS_CREATE or
                Root.FLAG_SUPPORTS_IS_CHILD or
                Root.FLAG_SUPPORTS_SEARCH or
                Root.FLAG_LOCAL_ONLY
            result.newRow().apply {
                add(Root.COLUMN_ROOT_ID, DocumentIdCodec.ROOT_APP_FILES)
                add(Root.COLUMN_DOCUMENT_ID, "${DocumentIdCodec.ROOT_APP_FILES}:")
                add(Root.COLUMN_TITLE, ctx.getString(R.string.storage_app_files))
                add(Root.COLUMN_SUMMARY, dir.name)
                add(Root.COLUMN_FLAGS, rootFlags)
                add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
                add(Root.COLUMN_AVAILABLE_BYTES, dir.usableSpace)
                add(Root.COLUMN_CAPACITY_BYTES, dir.totalSpace)
                add(Root.COLUMN_MIME_TYPES, "*/*")
            }
        }

        return result
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val file = resolveOrThrow(documentId)
        val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
        includeFile(result, documentId, file)
        return result
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val parent = resolveOrThrow(parentDocumentId)
        val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
        if (parent.isDirectory) {
            val children = parent.listFiles().orEmpty()
                .sortedWith(compareBy<File> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            for (child in children) {
                val childDocId = codec.encode(child) ?: continue
                includeFile(result, childDocId, child)
            }
        }
        return result
    }

    override fun querySearchDocuments(
        rootId: String,
        query: String,
        projection: Array<out String>?
    ): Cursor {
        val rootDir = resolveOrThrow("$rootId:")
        val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
        val queue = LinkedList<File>()
        queue.add(rootDir)

        var matchesFound = 0
        while (queue.isNotEmpty() && matchesFound < MAX_SEARCH_RESULTS) {
            val dir = queue.removeFirst()
            val children = dir.listFiles() ?: continue
            for (child in children) {
                if (child.name.contains(query, ignoreCase = true)) {
                    val docId = codec.encode(child)
                    if (docId != null) {
                        includeFile(result, docId, child)
                        matchesFound++
                        if (matchesFound >= MAX_SEARCH_RESULTS) break
                    }
                }
                if (child.isDirectory && !child.name.startsWith(".")) {
                    queue.add(child)
                }
            }
        }
        return result
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?
    ): ParcelFileDescriptor {
        val file = resolveOrThrow(documentId)
        val accessMode = ParcelFileDescriptor.parseMode(mode)
        return ParcelFileDescriptor.open(file, accessMode)
    }

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String
    ): String {
        val parent = resolveOrThrow(parentDocumentId)
        if (!parent.isDirectory) {
            throw FileNotFoundException("Parent is not a directory: $parentDocumentId")
        }
        val isDir = mimeType == Document.MIME_TYPE_DIR
        val targetName = if (isDir) {
            FileFormatters.sanitizeFileName(displayName)
        } else {
            FileFormatters.ensureExtensionForMime(displayName, mimeType)
        }
        val target = FileFormatters.uniqueFile(parent, targetName, isDirectory = isDir)

        val created = try {
            if (isDir) target.mkdirs() else target.createNewFile()
        } catch (e: IOException) {
            throw FileNotFoundException("Failed creating $targetName: ${e.message}")
        }
        if (!created) {
            throw FileNotFoundException("Could not create document: ${target.absolutePath}")
        }

        val newDocId = codec.encode(target)
            ?: throw FileNotFoundException("Created file outside managed roots")
        notifyChildChange(parentDocumentId)
        return newDocId
    }

    override fun deleteDocument(documentId: String) {
        val file = resolveOrThrow(documentId)
        val parentDocId = file.parentFile?.let { codec.encode(it) }
        val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
        if (!deleted) {
            throw FileNotFoundException("Failed to delete $documentId")
        }
        if (parentDocId != null) {
            notifyChildChange(parentDocId)
        }
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val source = resolveOrThrow(documentId)
        val parent = source.parentFile ?: throw FileNotFoundException("Cannot rename root")
        val sanitized = FileFormatters.sanitizeFileName(displayName)
        val target = File(parent, sanitized)
        if (target.exists()) {
            throw FileNotFoundException("Destination already exists: $sanitized")
        }
        if (!source.renameTo(target)) {
            throw FileNotFoundException("Failed to rename $documentId to $sanitized")
        }
        val newDocId = codec.encode(target)
            ?: throw FileNotFoundException("Renamed file outside managed roots")
        codec.encode(parent)?.let { notifyChildChange(it) }
        return newDocId
    }

    override fun copyDocument(sourceDocumentId: String, targetParentDocumentId: String): String {
        val source = resolveOrThrow(sourceDocumentId)
        val targetParent = resolveOrThrow(targetParentDocumentId)
        if (!targetParent.isDirectory) {
            throw FileNotFoundException("Target parent is not a directory")
        }
        val dest = FileFormatters.uniqueFile(targetParent, source.name, source.isDirectory)
        try {
            if (source.isDirectory) {
                source.copyRecursively(dest, overwrite = false)
            } else {
                source.copyTo(dest, overwrite = false)
            }
        } catch (e: IOException) {
            throw FileNotFoundException("Copy failed: ${e.message}")
        }
        val newDocId = codec.encode(dest)
            ?: throw FileNotFoundException("Copied file outside managed roots")
        notifyChildChange(targetParentDocumentId)
        return newDocId
    }

    override fun moveDocument(
        sourceDocumentId: String,
        sourceParentDocumentId: String,
        targetParentDocumentId: String
    ): String {
        val source = resolveOrThrow(sourceDocumentId)
        val targetParent = resolveOrThrow(targetParentDocumentId)
        if (!targetParent.isDirectory) {
            throw FileNotFoundException("Target parent is not a directory")
        }
        val dest = FileFormatters.uniqueFile(targetParent, source.name, source.isDirectory)
        if (!source.renameTo(dest)) {
            try {
                if (source.isDirectory) {
                    source.copyRecursively(dest, overwrite = false)
                } else {
                    source.copyTo(dest, overwrite = false)
                }
                source.deleteRecursively()
            } catch (e: IOException) {
                throw FileNotFoundException("Move failed: ${e.message}")
            }
        }
        val newDocId = codec.encode(dest)
            ?: throw FileNotFoundException("Moved file outside managed roots")
        notifyChildChange(sourceParentDocumentId)
        notifyChildChange(targetParentDocumentId)
        return newDocId
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean {
        return codec.isChildDocument(parentDocumentId, documentId)
    }

    override fun getDocumentType(documentId: String): String {
        val file = resolveOrThrow(documentId)
        return MimeTypeMatcher.mimeTypeForFileName(file.name, file.isDirectory)
    }

    private fun resolveOrThrow(documentId: String): File {
        val file = codec.decode(documentId)
            ?: throw FileNotFoundException("Invalid document ID: $documentId")
        if (!file.exists()) {
            throw FileNotFoundException("Document not found: $documentId")
        }
        return file
    }

    private fun includeFile(cursor: MatrixCursor, documentId: String, file: File) {
        val isDir = file.isDirectory
        val mimeType = MimeTypeMatcher.mimeTypeForFileName(file.name, isDir)
        var flags = 0
        if (file.canWrite()) {
            flags = flags or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME or
                Document.FLAG_SUPPORTS_COPY or Document.FLAG_SUPPORTS_MOVE
            flags = if (isDir) {
                flags or Document.FLAG_DIR_SUPPORTS_CREATE
            } else {
                flags or Document.FLAG_SUPPORTS_WRITE
            }
        }

        cursor.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, documentId)
            add(Document.COLUMN_DISPLAY_NAME, file.name)
            add(Document.COLUMN_SIZE, if (isDir) 0L else file.length())
            add(Document.COLUMN_MIME_TYPE, mimeType)
            add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
            add(Document.COLUMN_FLAGS, flags)
            add(Document.COLUMN_ICON, null)
        }
    }

    private fun notifyChildChange(parentDocId: String) {
        val uri = DocumentsContract.buildChildDocumentsUri(authority, parentDocId)
        context?.contentResolver?.notifyChange(uri, null)
    }

    companion object {
        val authority: String
            get() = "${BuildConfig.APPLICATION_ID}.documents"

        private const val MAX_SEARCH_RESULTS = 100

        private val DEFAULT_ROOT_PROJECTION = arrayOf(
            Root.COLUMN_ROOT_ID,
            Root.COLUMN_MIME_TYPES,
            Root.COLUMN_FLAGS,
            Root.COLUMN_ICON,
            Root.COLUMN_TITLE,
            Root.COLUMN_SUMMARY,
            Root.COLUMN_DOCUMENT_ID,
            Root.COLUMN_AVAILABLE_BYTES,
            Root.COLUMN_CAPACITY_BYTES
        )

        private val DEFAULT_DOCUMENT_PROJECTION = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_LAST_MODIFIED,
            Document.COLUMN_FLAGS,
            Document.COLUMN_SIZE
        )

        fun buildRootsMap(context: Context): Map<String, File> {
            val map = linkedMapOf<String, File>()
            val primary = Environment.getExternalStorageDirectory()
            if (primary != null) {
                map[DocumentIdCodec.ROOT_PRIMARY] = primary
            }
            val appDir = context.getExternalFilesDir(null) ?: context.filesDir
            if (!appDir.exists()) appDir.mkdirs()
            map[DocumentIdCodec.ROOT_APP_FILES] = appDir
            return map
        }

        fun createCodec(context: Context): DocumentIdCodec = DocumentIdCodec(buildRootsMap(context))

        fun buildDocumentUri(context: Context, file: File): Uri? {
            val docId = createCodec(context).encode(file) ?: return null
            return DocumentsContract.buildDocumentUri(authority, docId)
        }

        fun buildTreeUri(context: Context, directory: File): Uri? {
            val docId = createCodec(context).encode(directory) ?: return null
            return DocumentsContract.buildTreeDocumentUri(authority, docId)
        }

        fun resolveFileFromUri(context: Context, uri: Uri?): File? {
            if (uri == null || uri.authority != authority) return null
            val docId = runCatching {
                when {
                    DocumentsContract.isDocumentUri(context, uri) -> DocumentsContract.getDocumentId(uri)
                    DocumentsContract.isTreeUri(uri) -> DocumentsContract.getTreeDocumentId(uri)
                    else -> null
                }
            }.getOrNull() ?: return null
            return createCodec(context).decode(docId)
        }
    }
}
