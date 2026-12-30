package com.bruhmomentumtr.wearfiles.provider

import java.io.File

/**
 * Maps between filesystem [File] paths and Storage Access Framework (SAF) document IDs
 * in the form `<rootId>:<relativePath>` (e.g. `primary:Download/file.txt` or `primary:`).
 *
 * Enforces canonical path containment so document IDs cannot escape configured storage roots.
 */
class DocumentIdCodec(
    private val roots: Map<String, File>
) {
    private val canonicalRoots: Map<String, File> = roots.mapValues { (_, dir) ->
        runCatching { dir.canonicalFile }.getOrElse { dir.absoluteFile }
    }

    /**
     * Encodes [file] into a SAF document ID if it lies inside one of the registered roots.
     * Prefers the most specific (longest canonical path) matching root.
     */
    fun encode(file: File): String? {
        val canonicalTarget = runCatching { file.canonicalFile }.getOrElse { file.absoluteFile }
        val targetPath = canonicalTarget.path

        val bestMatch = canonicalRoots.entries
            .filter { (_, rootFile) -> isSameOrDescendant(rootFile.path, targetPath) }
            .maxByOrNull { (_, rootFile) -> rootFile.path.length }
            ?: return null

        val (rootId, rootFile) = bestMatch
        val rootPath = rootFile.path
        val relative = when {
            targetPath == rootPath -> ""
            rootPath == File.separator -> targetPath.removePrefix(File.separator)
            else -> targetPath.removePrefix(rootPath).removePrefix(File.separator)
        }.replace(File.separatorChar, '/')

        return "$rootId:$relative"
    }

    /**
     * Decodes a SAF [documentId] into a safe [File] guaranteed to remain inside its root.
     * Returns null if the root is unknown or path traversal is attempted.
     */
    fun decode(documentId: String): File? {
        val colonIdx = documentId.indexOf(':')
        if (colonIdx <= 0) return null

        val rootId = documentId.substring(0, colonIdx)
        val relativePath = documentId.substring(colonIdx + 1)
        val rootDir = canonicalRoots[rootId] ?: return null

        if (relativePath.isEmpty()) return rootDir

        // Reject null bytes and explicit traversal segments
        if (relativePath.indexOf('\u0000') >= 0) return null
        val segments = relativePath.split('/')
        if (segments.any { it == ".." }) return null

        val candidate = File(rootDir, relativePath.replace('/', File.separatorChar))
        val canonicalCandidate = runCatching { candidate.canonicalFile }.getOrElse { candidate.absoluteFile }

        return if (isSameOrDescendant(rootDir.path, canonicalCandidate.path)) {
            canonicalCandidate
        } else {
            null
        }
    }

    /**
     * Returns the root ID prefix of a document ID (e.g. `primary` for `primary:Docs/a.txt`).
     */
    fun extractRootId(documentId: String): String? {
        val colonIdx = documentId.indexOf(':')
        return if (colonIdx > 0) documentId.substring(0, colonIdx) else null
    }

    /**
     * Checks whether [childDocumentId] is identical to or a descendant of [parentDocumentId].
     * Used by [WearDocumentsProvider.isChildDocument] for ACTION_OPEN_DOCUMENT_TREE grants.
     */
    fun isChildDocument(parentDocumentId: String, childDocumentId: String): Boolean {
        val parentFile = decode(parentDocumentId) ?: return false
        val childFile = decode(childDocumentId) ?: return false
        return isSameOrDescendant(parentFile.path, childFile.path)
    }

    companion object {
        const val ROOT_PRIMARY = "primary"
        const val ROOT_APP_FILES = "app_files"

        private fun isSameOrDescendant(parentPath: String, childPath: String): Boolean {
            if (childPath == parentPath) return true
            val prefix = if (parentPath.endsWith(File.separator)) {
                parentPath
            } else {
                parentPath + File.separator
            }
            return childPath.startsWith(prefix)
        }
    }
}
