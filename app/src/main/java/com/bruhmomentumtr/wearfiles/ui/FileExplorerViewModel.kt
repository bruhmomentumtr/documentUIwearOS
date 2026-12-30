package com.bruhmomentumtr.wearfiles.ui

import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bruhmomentumtr.wearfiles.DocumentsUiMode
import com.bruhmomentumtr.wearfiles.DocumentsUiRequest
import com.bruhmomentumtr.wearfiles.data.ClipboardMode
import com.bruhmomentumtr.wearfiles.data.ClipboardState
import com.bruhmomentumtr.wearfiles.data.FileItem
import com.bruhmomentumtr.wearfiles.data.FileRepository
import com.bruhmomentumtr.wearfiles.data.SortOption
import com.bruhmomentumtr.wearfiles.data.StorageRoot
import com.bruhmomentumtr.wearfiles.data.StorageRootType
import com.bruhmomentumtr.wearfiles.data.TextPreviewResult
import com.bruhmomentumtr.wearfiles.provider.DocumentIdCodec
import com.bruhmomentumtr.wearfiles.provider.WearDocumentsProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class TextInputPurpose {
    NEW_FOLDER,
    RENAME,
    CREATE_FILENAME,
    SEARCH
}

sealed interface WearScreen {
    data object Roots : WearScreen
    data object Browser : WearScreen
    data class FileActions(val item: FileItem) : WearScreen
    data class TextPreview(val item: FileItem) : WearScreen
    data class ImagePreview(val item: FileItem) : WearScreen
    data object PermissionHelp : WearScreen
    data object SafDiagnostics : WearScreen
    data object SortOptions : WearScreen
    data class TextInput(
        val purpose: TextInputPurpose,
        val initialText: String,
        val targetFile: File? = null
    ) : WearScreen

    data class ConfirmDelete(val files: List<File>) : WearScreen
}

data class FileExplorerUiState(
    val request: DocumentsUiRequest = DocumentsUiRequest(),
    val screen: WearScreen = WearScreen.Roots,
    val roots: List<StorageRoot> = emptyList(),
    val hasAllFilesAccess: Boolean = false,
    val currentDirectory: File? = null,
    val activeRootDirectory: File? = null,
    val entries: List<FileItem> = emptyList(),
    val selectedPaths: Set<String> = emptySet(),
    val clipboard: ClipboardState? = null,
    val sortOption: SortOption = SortOption.NAME_ASC,
    val showHidden: Boolean = false,
    val enforceMimeFilter: Boolean = true,
    val searchQuery: String = "",
    val createFileName: String = "untitled",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusBanner: String? = null,
    val textPreview: TextPreviewResult? = null,
    val isPreviewLoading: Boolean = false,
    val safDiagnostics: List<com.bruhmomentumtr.wearfiles.SafIntentDiagnostic> = emptyList(),
    val lastSelfTestResult: String? = null
)

class FileExplorerViewModel(
    private val repository: FileRepository = FileRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FileExplorerUiState())
    val uiState: StateFlow<FileExplorerUiState> = _uiState.asStateFlow()

    private var initialized = false

    fun initialize(context: Context, request: DocumentsUiRequest) {
        val appContext = context.applicationContext
        val hasAccess = checkStorageAccess(appContext)
        val roots = discoverRoots(appContext)

        val initialFile = WearDocumentsProvider.resolveFileFromUri(appContext, request.initialUri)
            ?.let { if (it.isDirectory) it else it.parentFile }
            ?.takeIf { it.exists() && it.isDirectory }
            ?: if (request.openDownloadsInitially) {
                roots.firstOrNull { it.type == StorageRootType.DOWNLOADS }?.directory
            } else {
                null
            }

        val shouldStartInDir = !initialized && initialFile != null
        initialized = true

        _uiState.update { state ->
            state.copy(
                request = request,
                roots = roots,
                hasAllFilesAccess = hasAccess,
                enforceMimeFilter = request.hasRestrictiveMimeFilter,
                createFileName = request.suggestedTitle,
                selectedPaths = emptySet(),
                searchQuery = ""
            )
        }

        if (shouldStartInDir && initialFile != null) {
            val matchingRoot = roots.firstOrNull { root ->
                initialFile.absolutePath.startsWith(root.directory.absolutePath)
            }?.directory ?: initialFile
            openDirectory(initialFile, rootDirectory = matchingRoot)
        } else if (_uiState.value.currentDirectory != null) {
            refreshCurrentDirectory()
        }
    }

    fun refreshPermissionsAndRoots(context: Context) {
        val appContext = context.applicationContext
        val hasAccess = checkStorageAccess(appContext)
        val roots = discoverRoots(appContext)
        _uiState.update { it.copy(hasAllFilesAccess = hasAccess, roots = roots) }
        if (_uiState.value.currentDirectory != null) {
            refreshCurrentDirectory()
        }
    }

    fun openRoot(root: StorageRoot) {
        val dir = root.directory
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val boundaryRoot = if (root.isQuickFolder) {
            Environment.getExternalStorageDirectory() ?: dir
        } else {
            dir
        }
        openDirectory(dir, rootDirectory = boundaryRoot)
    }

    fun openDirectory(directory: File, rootDirectory: File? = _uiState.value.activeRootDirectory) {
        _uiState.update {
            it.copy(
                screen = WearScreen.Browser,
                currentDirectory = directory,
                activeRootDirectory = rootDirectory ?: directory,
                selectedPaths = if (it.request.allowMultiple) it.selectedPaths else emptySet(),
                searchQuery = "",
                isLoading = true,
                errorMessage = null
            )
        }
        loadDirectoryContents(directory)
    }

    fun refreshCurrentDirectory() {
        val dir = _uiState.value.currentDirectory ?: return
        loadDirectoryContents(dir)
    }

    private fun loadDirectoryContents(directory: File) {
        val snapshot = _uiState.value
        val mimeFilters = if (snapshot.request.isPickerMode) snapshot.request.mimeTypes else emptyList()
        val enforceMime = snapshot.request.mode in setOf(
            DocumentsUiMode.OPEN_DOCUMENT,
            DocumentsUiMode.GET_CONTENT
        ) && snapshot.enforceMimeFilter && snapshot.request.hasRestrictiveMimeFilter

        viewModelScope.launch {
            val result = repository.listDirectory(
                directory = directory,
                sortOption = snapshot.sortOption,
                showHidden = snapshot.showHidden,
                searchQuery = snapshot.searchQuery,
                mimeFilters = mimeFilters,
                enforceMimeFilter = enforceMime
            )
            result.fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            entries = items,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            entries = emptyList(),
                            isLoading = false,
                            errorMessage = error.message ?: "Cannot read folder"
                        )
                    }
                }
            )
        }
    }

    fun navigateUp(): Boolean {
        val state = _uiState.value
        return when (state.screen) {
            is WearScreen.FileActions,
            is WearScreen.SortOptions,
            is WearScreen.TextInput,
            is WearScreen.ConfirmDelete,
            is WearScreen.TextPreview,
            is WearScreen.ImagePreview -> {
                val targetScreen = if (state.currentDirectory != null) {
                    WearScreen.Browser
                } else {
                    WearScreen.Roots
                }
                _uiState.update { it.copy(screen = targetScreen, textPreview = null) }
                true
            }

            is WearScreen.PermissionHelp,
            is WearScreen.SafDiagnostics -> {
                _uiState.update {
                    it.copy(
                        screen = if (state.currentDirectory != null) WearScreen.Browser else WearScreen.Roots
                    )
                }
                true
            }

            is WearScreen.Browser -> {
                if (state.searchQuery.isNotEmpty()) {
                    setSearchQuery("")
                    return true
                }
                val current = state.currentDirectory
                val boundary = state.activeRootDirectory
                val parent = current?.parentFile
                if (current != null &&
                    parent != null &&
                    boundary != null &&
                    current.absolutePath != boundary.absolutePath &&
                    parent.absolutePath.startsWith(boundary.absolutePath)
                ) {
                    openDirectory(parent, boundary)
                } else {
                    _uiState.update {
                        it.copy(
                            screen = WearScreen.Roots,
                            currentDirectory = null,
                            activeRootDirectory = null,
                            entries = emptyList(),
                            searchQuery = ""
                        )
                    }
                }
                true
            }

            is WearScreen.Roots -> false
        }
    }

    fun openFileActions(item: FileItem) {
        _uiState.update { it.copy(screen = WearScreen.FileActions(item)) }
    }

    fun openTextPreview(item: FileItem) {
        _uiState.update {
            it.copy(
                screen = WearScreen.TextPreview(item),
                isPreviewLoading = true,
                textPreview = null
            )
        }
        viewModelScope.launch {
            val result = repository.readTextPreview(item.file)
            result.fold(
                onSuccess = { preview ->
                    _uiState.update {
                        it.copy(textPreview = preview, isPreviewLoading = false)
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isPreviewLoading = false,
                            statusBanner = err.message,
                            screen = WearScreen.Browser
                        )
                    }
                }
            )
        }
    }

    fun openImagePreview(item: FileItem) {
        _uiState.update { it.copy(screen = WearScreen.ImagePreview(item)) }
    }

    fun openPermissionHelp() {
        _uiState.update { it.copy(screen = WearScreen.PermissionHelp) }
    }

    fun openSafDiagnostics() {
        _uiState.update { it.copy(screen = WearScreen.SafDiagnostics) }
    }

    fun refreshSafDiagnostics(context: Context) {
        val results = com.bruhmomentumtr.wearfiles.SafDiagnostics.inspectAll(context.applicationContext)
        _uiState.update { it.copy(safDiagnostics = results) }
    }

    fun setSelfTestResult(summary: String) {
        _uiState.update { it.copy(lastSelfTestResult = summary) }
    }

    fun openSortOptions() {
        _uiState.update { it.copy(screen = WearScreen.SortOptions) }
    }

    fun openTextInput(purpose: TextInputPurpose, initialText: String, targetFile: File? = null) {
        _uiState.update {
            it.copy(screen = WearScreen.TextInput(purpose, initialText, targetFile))
        }
    }

    fun requestDelete(files: List<File>) {
        if (files.isEmpty()) return
        _uiState.update { it.copy(screen = WearScreen.ConfirmDelete(files)) }
    }

    fun toggleSelection(file: File) {
        val path = file.absolutePath
        _uiState.update { state ->
            val updated = state.selectedPaths.toMutableSet()
            if (!updated.add(path)) {
                updated.remove(path)
            }
            state.copy(selectedPaths = updated)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPaths = emptySet()) }
    }

    fun getSelectedFiles(): List<File> {
        return _uiState.value.selectedPaths.map { File(it) }.filter { it.exists() }
    }

    fun setClipboard(mode: ClipboardMode, files: List<File>) {
        if (files.isEmpty()) return
        _uiState.update {
            it.copy(
                clipboard = ClipboardState(mode, files),
                selectedPaths = emptySet(),
                screen = WearScreen.Browser
            )
        }
    }

    fun clearClipboard() {
        _uiState.update { it.copy(clipboard = null) }
    }

    fun pasteClipboardHere() {
        val state = _uiState.value
        val clipboard = state.clipboard ?: return
        val targetDir = state.currentDirectory ?: return

        viewModelScope.launch {
            val result = repository.paste(clipboard, targetDir)
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            clipboard = null,
                            statusBanner = if (clipboard.mode == ClipboardMode.COPY) {
                                "Copied $count"
                            } else {
                                "Moved $count"
                            }
                        )
                    }
                    refreshCurrentDirectory()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(statusBanner = err.message ?: "Operation failed") }
                }
            )
        }
    }

    fun setSortOption(option: SortOption) {
        _uiState.update { it.copy(sortOption = option) }
        refreshCurrentDirectory()
    }

    fun setShowHidden(show: Boolean) {
        _uiState.update { it.copy(showHidden = show) }
        refreshCurrentDirectory()
    }

    fun setEnforceMimeFilter(enforce: Boolean) {
        _uiState.update { it.copy(enforceMimeFilter = enforce) }
        refreshCurrentDirectory()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        refreshCurrentDirectory()
    }

    fun submitTextInput(value: String) {
        val screen = _uiState.value.screen as? WearScreen.TextInput ?: return
        val trimmed = value.trim()

        when (screen.purpose) {
            TextInputPurpose.NEW_FOLDER -> {
                val parent = _uiState.value.currentDirectory ?: return
                if (trimmed.isEmpty()) {
                    navigateUp()
                    return
                }
                viewModelScope.launch {
                    val res = repository.createFolder(parent, trimmed)
                    res.fold(
                        onSuccess = {
                            _uiState.update {
                                it.copy(screen = WearScreen.Browser, statusBanner = "Created $trimmed")
                            }
                            refreshCurrentDirectory()
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    screen = WearScreen.Browser,
                                    statusBanner = err.message ?: "Create failed"
                                )
                            }
                        }
                    )
                }
            }

            TextInputPurpose.RENAME -> {
                val target = screen.targetFile ?: return
                if (trimmed.isEmpty()) {
                    navigateUp()
                    return
                }
                viewModelScope.launch {
                    val res = repository.rename(target, trimmed)
                    res.fold(
                        onSuccess = {
                            _uiState.update {
                                it.copy(screen = WearScreen.Browser, statusBanner = "Renamed")
                            }
                            refreshCurrentDirectory()
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    screen = WearScreen.Browser,
                                    statusBanner = err.message ?: "Rename failed"
                                )
                            }
                        }
                    )
                }
            }

            TextInputPurpose.CREATE_FILENAME -> {
                if (trimmed.isNotEmpty()) {
                    _uiState.update {
                        it.copy(createFileName = trimmed, screen = WearScreen.Browser)
                    }
                } else {
                    navigateUp()
                }
            }

            TextInputPurpose.SEARCH -> {
                _uiState.update { it.copy(searchQuery = trimmed, screen = WearScreen.Browser) }
                refreshCurrentDirectory()
            }
        }
    }

    fun confirmDelete() {
        val screen = _uiState.value.screen as? WearScreen.ConfirmDelete ?: return
        viewModelScope.launch {
            val res = repository.delete(screen.files)
            res.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            screen = WearScreen.Browser,
                            selectedPaths = emptySet(),
                            statusBanner = "Deleted $count"
                        )
                    }
                    refreshCurrentDirectory()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            screen = WearScreen.Browser,
                            statusBanner = err.message ?: "Delete failed"
                        )
                    }
                }
            )
        }
    }

    fun createDocumentInCurrentDirectory(onCreated: (File) -> Unit) {
        val state = _uiState.value
        val dir = state.currentDirectory ?: return
        val mime = state.request.mimeTypes.firstOrNull()
        viewModelScope.launch {
            val res = repository.createEmptyFile(dir, state.createFileName, mime)
            res.fold(
                onSuccess = { createdFile -> onCreated(createdFile) },
                onFailure = { err ->
                    _uiState.update { it.copy(statusBanner = err.message ?: "Save failed") }
                }
            )
        }
    }

    fun dismissStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun discoverRoots(context: Context): List<StorageRoot> {
        val roots = mutableListOf<StorageRoot>()
        val primary = Environment.getExternalStorageDirectory()
        if (primary != null) {
            roots += StorageRoot(
                id = DocumentIdCodec.ROOT_PRIMARY,
                type = StorageRootType.INTERNAL,
                directory = primary,
                isQuickFolder = false,
                spaceInfo = repository.getStorageSpace(primary)
            )
        }

        val appFiles = context.getExternalFilesDir(null) ?: context.filesDir
        if (!appFiles.exists()) appFiles.mkdirs()
        roots += StorageRoot(
            id = DocumentIdCodec.ROOT_APP_FILES,
            type = StorageRootType.APP_FILES,
            directory = appFiles,
            isQuickFolder = false,
            spaceInfo = repository.getStorageSpace(appFiles)
        )

        if (primary != null) {
            val quickDefs = listOf(
                Triple("quick_downloads", StorageRootType.DOWNLOADS, Environment.DIRECTORY_DOWNLOADS),
                Triple("quick_documents", StorageRootType.DOCUMENTS, Environment.DIRECTORY_DOCUMENTS),
                Triple("quick_pictures", StorageRootType.PICTURES, Environment.DIRECTORY_PICTURES),
                Triple("quick_music", StorageRootType.MUSIC, Environment.DIRECTORY_MUSIC),
                Triple("quick_dcim", StorageRootType.DCIM, Environment.DIRECTORY_DCIM)
            )
            for ((id, type, folderName) in quickDefs) {
                val dir = File(primary, folderName)
                if (dir.exists() && dir.isDirectory) {
                    roots += StorageRoot(
                        id = id,
                        type = type,
                        directory = dir,
                        isQuickFolder = true
                    )
                }
            }
        }
        return roots
    }

    companion object {
        fun checkStorageAccess(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else {
                context.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
    }
}
