package com.bruhmomentumtr.wearfiles

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.bruhmomentumtr.wearfiles.data.FileFormatters

enum class DocumentsUiMode {
    BROWSE,
    OPEN_DOCUMENT,
    GET_CONTENT,
    CREATE_DOCUMENT,
    OPEN_DOCUMENT_TREE
}

data class DocumentsUiRequest(
    val mode: DocumentsUiMode = DocumentsUiMode.BROWSE,
    val mimeTypes: List<String> = emptyList(),
    val allowMultiple: Boolean = false,
    val suggestedTitle: String = "untitled",
    val initialUri: Uri? = null,
    val openDownloadsInitially: Boolean = false
) {
    val isPickerMode: Boolean
        get() = mode != DocumentsUiMode.BROWSE

    val hasRestrictiveMimeFilter: Boolean
        get() = mimeTypes.isNotEmpty() && mimeTypes.none { it == "*/*" || it == "*" }

    companion object {
        private const val ACTION_OPEN_EXTERNAL_DIRECTORY =
            "android.os.storage.action.OPEN_EXTERNAL_DIRECTORY"
        private const val EXTRA_MULTI_PICK = "multi-pick"

        fun fromIntent(intent: Intent?): DocumentsUiRequest {
            if (intent == null) return DocumentsUiRequest()

            val mode = when (intent.action) {
                Intent.ACTION_OPEN_DOCUMENT -> DocumentsUiMode.OPEN_DOCUMENT
                Intent.ACTION_GET_CONTENT -> DocumentsUiMode.GET_CONTENT
                Intent.ACTION_CREATE_DOCUMENT -> DocumentsUiMode.CREATE_DOCUMENT
                Intent.ACTION_OPEN_DOCUMENT_TREE,
                ACTION_OPEN_EXTERNAL_DIRECTORY -> DocumentsUiMode.OPEN_DOCUMENT_TREE
                else -> DocumentsUiMode.BROWSE
            }

            val extraMimes = intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()

            val mimeTypes = when {
                extraMimes.isNotEmpty() -> extraMimes
                !intent.type.isNullOrBlank() -> listOf(intent.type!!.trim())
                else -> emptyList()
            }

            val allowMultiple = (mode == DocumentsUiMode.OPEN_DOCUMENT || mode == DocumentsUiMode.GET_CONTENT) &&
                (intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) ||
                    intent.getBooleanExtra(EXTRA_MULTI_PICK, false))

            val rawTitle = intent.getStringExtra(Intent.EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "untitled"
            val suggestedTitle = if (mode == DocumentsUiMode.CREATE_DOCUMENT) {
                FileFormatters.ensureExtensionForMime(rawTitle, mimeTypes.firstOrNull())
            } else {
                rawTitle
            }

            @Suppress("DEPRECATION")
            val initialUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri::class.java)
            } else {
                intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI)
            }

            return DocumentsUiRequest(
                mode = mode,
                mimeTypes = mimeTypes,
                allowMultiple = allowMultiple,
                suggestedTitle = suggestedTitle,
                initialUri = initialUri,
                openDownloadsInitially = intent.action == "android.intent.action.VIEW_DOWNLOADS"
            )
        }
    }
}
