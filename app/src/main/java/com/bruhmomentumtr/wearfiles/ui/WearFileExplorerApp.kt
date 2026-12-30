package com.bruhmomentumtr.wearfiles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import androidx.wear.compose.material.scrollAway
import com.bruhmomentumtr.wearfiles.DocumentsUiMode
import com.bruhmomentumtr.wearfiles.data.ClipboardMode
import com.bruhmomentumtr.wearfiles.ui.screens.BrowserScreen
import com.bruhmomentumtr.wearfiles.ui.screens.ConfirmDeleteScreen
import com.bruhmomentumtr.wearfiles.ui.screens.FileActionsScreen
import com.bruhmomentumtr.wearfiles.ui.screens.ImagePreviewScreen
import com.bruhmomentumtr.wearfiles.ui.screens.PermissionHelpScreen
import com.bruhmomentumtr.wearfiles.ui.screens.RootsScreen
import com.bruhmomentumtr.wearfiles.ui.screens.SafDiagnosticsScreen
import com.bruhmomentumtr.wearfiles.ui.screens.SortOptionsScreen
import com.bruhmomentumtr.wearfiles.ui.screens.TextInputScreen
import com.bruhmomentumtr.wearfiles.ui.screens.TextPreviewScreen
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun WearFileExplorerApp(
    viewModel: FileExplorerViewModel,
    packageNameForAdb: String,
    onPickSingleDocument: (File) -> Unit,
    onPickMultipleDocuments: (List<File>) -> Unit,
    onPickDocumentTree: (File) -> Unit,
    onCreateDocument: (File) -> Unit,
    onOpenExternalFile: (File) -> Unit,
    onShareFiles: (List<File>) -> Unit,
    onRequestStoragePermission: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onSelfTestOpenDocument: () -> Unit,
    onSelfTestOpenTree: () -> Unit,
    onLaunchRemoteInput: (prompt: String, onResult: (String) -> Unit) -> Unit,
    onCancelPicker: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    val rootsListState = rememberScalingLazyListState()
    val browserListState = rememberScalingLazyListState()
    val actionsListState = rememberScalingLazyListState()
    val previewListState = rememberScalingLazyListState()
    val permissionListState = rememberScalingLazyListState()
    val diagnosticsListState = rememberScalingLazyListState()
    val sortListState = rememberScalingLazyListState()
    val textInputListState = rememberScalingLazyListState()
    val deleteListState = rememberScalingLazyListState()

    // Reset browser scroll position when changing directory
    LaunchedEffect(state.currentDirectory?.absolutePath) {
        if (state.screen is WearScreen.Browser) {
            runCatching { browserListState.scrollToItem(0) }
        }
    }

    // Refresh SAF diagnostics whenever user enters the diagnostics screen
    LaunchedEffect(state.screen) {
        if (state.screen is WearScreen.SafDiagnostics) {
            onRefreshDiagnostics()
        }
    }

    // Auto-dismiss transient status banner
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2500L)
            viewModel.dismissStatusBanner()
        }
    }

    val activeScrollState = when (state.screen) {
        is WearScreen.Roots -> rootsListState
        is WearScreen.Browser -> browserListState
        is WearScreen.FileActions -> actionsListState
        is WearScreen.TextPreview -> previewListState
        is WearScreen.PermissionHelp -> permissionListState
        is WearScreen.SafDiagnostics -> diagnosticsListState
        is WearScreen.SortOptions -> sortListState
        is WearScreen.TextInput -> textInputListState
        is WearScreen.ConfirmDelete -> deleteListState
        is WearScreen.ImagePreview -> null
    }

    Scaffold(
        timeText = {
            if (activeScrollState != null) {
                TimeText(modifier = Modifier.scrollAway(activeScrollState))
            }
        },
        vignette = {
            if (state.screen !is WearScreen.ImagePreview) {
                Vignette(vignettePosition = VignettePosition.TopAndBottom)
            }
        },
        positionIndicator = {
            if (activeScrollState != null) {
                PositionIndicator(scalingLazyListState = activeScrollState)
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val screen = state.screen) {
                is WearScreen.Roots -> {
                    RootsScreen(
                        request = state.request,
                        roots = state.roots,
                        hasAllFilesAccess = state.hasAllFilesAccess,
                        listState = rootsListState,
                        onSelectRoot = viewModel::openRoot,
                        onOpenPermissionHelp = viewModel::openPermissionHelp,
                        onOpenSafDiagnostics = viewModel::openSafDiagnostics,
                        onCancelPicker = onCancelPicker
                    )
                }

                is WearScreen.Browser -> {
                    BrowserScreen(
                        state = state,
                        listState = browserListState,
                        onNavigateUp = { viewModel.navigateUp() },
                        onOpenDirectory = { dir -> viewModel.openDirectory(dir) },
                        onItemClick = { item ->
                            when (state.request.mode) {
                                DocumentsUiMode.OPEN_DOCUMENT, DocumentsUiMode.GET_CONTENT -> {
                                    if (state.request.allowMultiple) {
                                        viewModel.toggleSelection(item.file)
                                    } else {
                                        onPickSingleDocument(item.file)
                                    }
                                }
                                DocumentsUiMode.BROWSE -> {
                                    viewModel.openFileActions(item)
                                }
                                DocumentsUiMode.OPEN_DOCUMENT_TREE,
                                DocumentsUiMode.CREATE_DOCUMENT -> Unit
                            }
                        },
                        onToggleSelect = viewModel::toggleSelection,
                        onNewFolder = {
                            viewModel.openTextInput(TextInputPurpose.NEW_FOLDER, "")
                        },
                        onOpenSearch = {
                            viewModel.openTextInput(TextInputPurpose.SEARCH, state.searchQuery)
                        },
                        onClearSearch = { viewModel.setSearchQuery("") },
                        onOpenSortOptions = viewModel::openSortOptions,
                        onUseThisFolder = onPickDocumentTree,
                        onEditCreateFileName = {
                            viewModel.openTextInput(
                                TextInputPurpose.CREATE_FILENAME,
                                state.createFileName
                            )
                        },
                        onSaveDocumentHere = {
                            viewModel.createDocumentInCurrentDirectory(onCreateDocument)
                        },
                        onConfirmMultiSelection = {
                            val files = viewModel.getSelectedFiles()
                            if (files.isNotEmpty()) {
                                onPickMultipleDocuments(files)
                            }
                        },
                        onPasteHere = viewModel::pasteClipboardHere,
                        onClearClipboard = viewModel::clearClipboard,
                        onBatchShare = {
                            val files = viewModel.getSelectedFiles().filter { it.isFile }
                            if (files.isNotEmpty()) {
                                onShareFiles(files)
                            }
                        },
                        onBatchCopy = {
                            viewModel.setClipboard(ClipboardMode.COPY, viewModel.getSelectedFiles())
                        },
                        onBatchMove = {
                            viewModel.setClipboard(ClipboardMode.MOVE, viewModel.getSelectedFiles())
                        },
                        onBatchDelete = {
                            viewModel.requestDelete(viewModel.getSelectedFiles())
                        },
                        onClearSelection = viewModel::clearSelection
                    )
                }

                is WearScreen.FileActions -> {
                    val item = screen.item
                    FileActionsScreen(
                        item = item,
                        isSelected = item.path in state.selectedPaths,
                        listState = actionsListState,
                        onOpenExternal = { onOpenExternalFile(item.file) },
                        onShare = { onShareFiles(listOf(item.file)) },
                        onViewText = { viewModel.openTextPreview(item) },
                        onViewImage = { viewModel.openImagePreview(item) },
                        onCopy = { viewModel.setClipboard(ClipboardMode.COPY, listOf(item.file)) },
                        onMove = { viewModel.setClipboard(ClipboardMode.MOVE, listOf(item.file)) },
                        onRename = {
                            viewModel.openTextInput(
                                purpose = TextInputPurpose.RENAME,
                                initialText = item.name,
                                targetFile = item.file
                            )
                        },
                        onToggleSelect = {
                            viewModel.toggleSelection(item.file)
                            viewModel.navigateUp()
                        },
                        onDelete = { viewModel.requestDelete(listOf(item.file)) }
                    )
                }

                is WearScreen.TextPreview -> {
                    TextPreviewScreen(
                        item = screen.item,
                        isLoading = state.isPreviewLoading,
                        preview = state.textPreview,
                        listState = previewListState
                    )
                }

                is WearScreen.ImagePreview -> {
                    ImagePreviewScreen(item = screen.item)
                }

                is WearScreen.PermissionHelp -> {
                    PermissionHelpScreen(
                        hasAllFilesAccess = state.hasAllFilesAccess,
                        packageNameForAdb = packageNameForAdb,
                        listState = permissionListState,
                        onOpenSettings = onRequestStoragePermission
                    )
                }

                is WearScreen.SafDiagnostics -> {
                    SafDiagnosticsScreen(
                        diagnostics = state.safDiagnostics,
                        lastSelfTestResult = state.lastSelfTestResult,
                        listState = diagnosticsListState,
                        onRefresh = onRefreshDiagnostics,
                        onSelfTestOpenDocument = onSelfTestOpenDocument,
                        onSelfTestOpenTree = onSelfTestOpenTree
                    )
                }

                is WearScreen.SortOptions -> {
                    SortOptionsScreen(
                        currentSort = state.sortOption,
                        showHidden = state.showHidden,
                        showMimeFilterToggle = state.request.isPickerMode && state.request.hasRestrictiveMimeFilter,
                        enforceMimeFilter = state.enforceMimeFilter,
                        listState = sortListState,
                        onSelectSort = viewModel::setSortOption,
                        onToggleHidden = viewModel::setShowHidden,
                        onToggleShowAllMime = viewModel::setEnforceMimeFilter
                    )
                }

                is WearScreen.TextInput -> {
                    TextInputScreen(
                        purpose = screen.purpose,
                        initialText = screen.initialText,
                        listState = textInputListState,
                        onLaunchRemoteInput = onLaunchRemoteInput,
                        onSubmit = viewModel::submitTextInput,
                        onCancel = { viewModel.navigateUp() }
                    )
                }

                is WearScreen.ConfirmDelete -> {
                    ConfirmDeleteScreen(
                        files = screen.files,
                        listState = deleteListState,
                        onConfirm = viewModel::confirmDelete,
                        onCancel = { viewModel.navigateUp() }
                    )
                }
            }

            state.statusBanner?.let { banner ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp, start = 18.dp, end = 18.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WearFileColors.SurfaceElevated.copy(alpha = 0.94f))
                        .clickable { viewModel.dismissStatusBanner() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.caption2,
                        color = WearFileColors.OnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
