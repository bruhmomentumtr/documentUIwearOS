package com.bruhmomentumtr.wearfiles

import android.Manifest
import android.app.Activity
import android.app.RemoteInput
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.wear.input.RemoteInputIntentHelper
import com.bruhmomentumtr.wearfiles.data.MimeTypeMatcher
import com.bruhmomentumtr.wearfiles.provider.WearDocumentsProvider
import com.bruhmomentumtr.wearfiles.ui.FileExplorerViewModel
import com.bruhmomentumtr.wearfiles.ui.WearFileExplorerApp
import com.bruhmomentumtr.wearfiles.ui.theme.WearFilesTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: FileExplorerViewModel by viewModels()

    private val legacyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndRoots(this)
    }

    private var pendingRemoteInputCallback: ((String) -> Unit)? = null

    private val remoteInputLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val bundle = RemoteInput.getResultsFromIntent(result.data)
            val text = bundle?.getCharSequence(REMOTE_INPUT_KEY)?.toString()
            if (!text.isNullOrBlank()) {
                pendingRemoteInputCallback?.invoke(text)
            }
        }
        pendingRemoteInputCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val request = DocumentsUiRequest.fromIntent(intent)
        viewModel.initialize(this, request)

        setContent {
            WearFilesTheme {
                BackHandler(enabled = true) {
                    if (!viewModel.navigateUp()) {
                        cancelAndFinish()
                    }
                }

                WearFileExplorerApp(
                    viewModel = viewModel,
                    packageNameForAdb = packageName,
                    onPickSingleDocument = ::returnSingleDocument,
                    onPickMultipleDocuments = ::returnMultipleDocuments,
                    onPickDocumentTree = ::returnDocumentTree,
                    onCreateDocument = ::returnCreatedDocument,
                    onOpenExternalFile = ::openFileWithExternalApp,
                    onRequestStoragePermission = ::launchStoragePermissionFlow,
                    onLaunchRemoteInput = ::launchWatchKeyboardInput,
                    onCancelPicker = ::cancelAndFinish
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.initialize(this, DocumentsUiRequest.fromIntent(intent))
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndRoots(this)
    }

    private fun returnSingleDocument(file: File) {
        val uri = WearDocumentsProvider.buildDocumentUri(this, file)
        if (uri == null) {
            Toast.makeText(this, "Cannot share URI for ${file.name}", Toast.LENGTH_SHORT).show()
            return
        }
        val resultIntent = Intent().apply {
            data = uri
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private fun returnMultipleDocuments(files: List<File>) {
        val uris = files.mapNotNull { WearDocumentsProvider.buildDocumentUri(this, it) }
        if (uris.isEmpty()) return

        if (uris.size == 1) {
            returnSingleDocument(files.first())
            return
        }

        val clipData = ClipData.newRawUri("selected_documents", uris.first())
        for (i in 1 until uris.size) {
            clipData.addItem(ClipData.Item(uris[i]))
        }
        val resultIntent = Intent().apply {
            this.clipData = clipData
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private fun returnDocumentTree(directory: File) {
        val treeUri = WearDocumentsProvider.buildTreeUri(this, directory)
        if (treeUri == null) {
            Toast.makeText(this, "Cannot share folder URI", Toast.LENGTH_SHORT).show()
            return
        }
        val resultIntent = Intent().apply {
            data = treeUri
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private fun returnCreatedDocument(file: File) {
        returnSingleDocument(file)
    }

    private fun openFileWithExternalApp(file: File) {
        val uri = WearDocumentsProvider.buildDocumentUri(this, file) ?: return
        val mime = MimeTypeMatcher.mimeTypeForFileName(file.name, isDirectory = false)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val started = runCatching { startActivity(viewIntent) }.isSuccess
        if (!started) {
            Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchStoragePermissionFlow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val candidates = listOf(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                },
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
            )
            for (candidate in candidates) {
                if (runCatching { startActivity(candidate) }.isSuccess) {
                    return
                }
            }
            Toast.makeText(this, R.string.permission_adb_hint, Toast.LENGTH_LONG).show()
        } else {
            legacyPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    private fun launchWatchKeyboardInput(prompt: String, onResult: (String) -> Unit) {
        pendingRemoteInputCallback = onResult
        val remoteInputs = listOf(
            RemoteInput.Builder(REMOTE_INPUT_KEY)
                .setLabel(prompt)
                .build()
        )
        val remoteInputIntent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(remoteInputIntent, remoteInputs)
        val launched = runCatching { remoteInputLauncher.launch(remoteInputIntent) }.isSuccess
        if (!launched) {
            pendingRemoteInputCallback = null
            Toast.makeText(this, prompt, Toast.LENGTH_SHORT).show()
        }
    }

    private fun cancelAndFinish() {
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    companion object {
        private const val REMOTE_INPUT_KEY = "wear_files_text_input"
    }
}
