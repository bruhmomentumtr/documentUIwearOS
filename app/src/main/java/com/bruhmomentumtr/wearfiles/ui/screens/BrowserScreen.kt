package com.bruhmomentumtr.wearfiles.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Checkbox
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.CompactButton
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.ToggleChipDefaults
import com.bruhmomentumtr.wearfiles.DocumentsUiMode
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.data.ClipboardMode
import com.bruhmomentumtr.wearfiles.data.FileFormatters
import com.bruhmomentumtr.wearfiles.data.FileItem
import com.bruhmomentumtr.wearfiles.ui.FileExplorerUiState
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.components.fileIconSpec
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors
import java.io.File

@Composable
fun BrowserScreen(
    state: FileExplorerUiState,
    listState: ScalingLazyListState,
    onNavigateUp: () -> Unit,
    onOpenDirectory: (File) -> Unit,
    onItemClick: (FileItem) -> Unit,
    onToggleSelect: (File) -> Unit,
    onNewFolder: () -> Unit,
    onOpenSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onOpenSortOptions: () -> Unit,
    onUseThisFolder: (File) -> Unit,
    onEditCreateFileName: () -> Unit,
    onSaveDocumentHere: () -> Unit,
    onConfirmMultiSelection: () -> Unit,
    onPasteHere: () -> Unit,
    onClearClipboard: () -> Unit,
    onBatchShare: () -> Unit,
    onBatchCopy: () -> Unit,
    onBatchMove: () -> Unit,
    onBatchDelete: () -> Unit,
    onClearSelection: () -> Unit
) {
    val currentDir = state.currentDirectory ?: return
    val mode = state.request.mode
    val isMultiSelectActive = (state.request.allowMultiple &&
        (mode == DocumentsUiMode.OPEN_DOCUMENT || mode == DocumentsUiMode.GET_CONTENT)) ||
        (mode == DocumentsUiMode.BROWSE && state.selectedPaths.isNotEmpty())

    WearRotaryScalingList(listState = listState) {
        // Folder Header
        item(key = "dir_header") {
            ListHeader {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = currentDir.name.ifEmpty { "/" },
                        style = MaterialTheme.typography.title3,
                        color = WearFileColors.OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (state.searchQuery.isNotEmpty()) {
                            "\"${state.searchQuery}\" (${state.entries.size})"
                        } else {
                            stringResource(R.string.items_count, state.entries.size)
                        },
                        style = MaterialTheme.typography.caption3,
                        color = WearFileColors.OnSurfaceMuted,
                        maxLines = 1
                    )
                }
            }
        }

        // Quick Watch Toolbar Row
        item(key = "toolbar") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                CompactButton(
                    onClick = onNavigateUp,
                    colors = ButtonDefaults.secondaryButtonColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_to_parent),
                        modifier = Modifier.size(18.dp)
                    )
                }

                CompactButton(
                    onClick = onNewFolder,
                    colors = ButtonDefaults.secondaryButtonColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = stringResource(R.string.action_new_folder),
                        modifier = Modifier.size(18.dp)
                    )
                }

                CompactButton(
                    onClick = if (state.searchQuery.isEmpty()) onOpenSearch else onClearSearch,
                    colors = ButtonDefaults.secondaryButtonColors(
                        backgroundColor = if (state.searchQuery.isNotEmpty()) {
                            WearFileColors.Primary.copy(alpha = 0.25f)
                        } else {
                            WearFileColors.SurfaceElevated
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (state.searchQuery.isEmpty()) Icons.Rounded.Search else Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_search),
                        tint = if (state.searchQuery.isNotEmpty()) WearFileColors.Primary else WearFileColors.OnSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }

                CompactButton(
                    onClick = onOpenSortOptions,
                    colors = ButtonDefaults.secondaryButtonColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.action_sort),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // SAF Mode Banner: OPEN_DOCUMENT_TREE
        if (mode == DocumentsUiMode.OPEN_DOCUMENT_TREE) {
            item(key = "saf_tree_action") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onUseThisFolder(currentDir) },
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.use_this_folder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        // SAF Mode Banner: CREATE_DOCUMENT
        if (mode == DocumentsUiMode.CREATE_DOCUMENT) {
            item(key = "saf_create_name") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onEditCreateFileName,
                    colors = ChipDefaults.secondaryChipColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = WearFileColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = state.createFileName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = stringResource(R.string.change_filename),
                            maxLines = 1
                        )
                    }
                )
            }
            item(key = "saf_create_save") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onSaveDocumentHere,
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.save_here),
                            maxLines = 1
                        )
                    }
                )
            }
        }

        // SAF Multi-Select Confirm Bar
        if (state.request.allowMultiple && state.selectedPaths.isNotEmpty()) {
            item(key = "saf_multi_confirm") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onConfirmMultiSelection,
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.confirm_selection, state.selectedPaths.size),
                            maxLines = 1
                        )
                    }
                )
            }
        }

        // Standalone Batch Actions Bar
        if (mode == DocumentsUiMode.BROWSE && state.selectedPaths.isNotEmpty()) {
            item(key = "batch_bar") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactButton(
                        onClick = onBatchShare,
                        colors = ButtonDefaults.primaryButtonColors(
                            backgroundColor = WearFileColors.Secondary,
                            contentColor = WearFileColors.OnPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share), modifier = Modifier.size(16.dp))
                    }
                    CompactButton(
                        onClick = onBatchCopy,
                        colors = ButtonDefaults.primaryButtonColors()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.action_copy), modifier = Modifier.size(16.dp))
                    }
                    CompactButton(
                        onClick = onBatchMove,
                        colors = ButtonDefaults.primaryButtonColors()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = stringResource(R.string.action_move), modifier = Modifier.size(16.dp))
                    }
                    CompactButton(
                        onClick = onBatchDelete,
                        colors = ButtonDefaults.primaryButtonColors(
                            backgroundColor = WearFileColors.Error,
                            contentColor = WearFileColors.Background
                        )
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete), modifier = Modifier.size(16.dp))
                    }
                    CompactButton(
                        onClick = onClearSelection,
                        colors = ButtonDefaults.secondaryButtonColors()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.confirm_no), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Clipboard Paste Bar
        val clipboard = state.clipboard
        if (mode == DocumentsUiMode.BROWSE && clipboard != null) {
            item(key = "clipboard_bar") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onPasteHere,
                        colors = ChipDefaults.primaryChipColors(
                            backgroundColor = WearFileColors.Success,
                            contentColor = WearFileColors.Background
                        ),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (clipboard.mode == ClipboardMode.COPY) {
                                    stringResource(R.string.action_paste_copy, clipboard.files.size)
                                } else {
                                    stringResource(R.string.action_paste_move, clipboard.files.size)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    CompactChip(
                        onClick = onClearClipboard,
                        colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.SurfaceElevated),
                        label = { Text(stringResource(R.string.action_clear_clipboard)) }
                    )
                }
            }
        }

        // Loading / Error / Empty / File List
        when {
            state.isLoading -> {
                item(key = "loading") {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(vertical = 16.dp)
                            .size(28.dp),
                        indicatorColor = WearFileColors.Primary
                    )
                }
            }

            state.errorMessage != null -> {
                item(key = "error") {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.body2,
                        color = WearFileColors.Error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            state.entries.isEmpty() -> {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.empty_folder),
                        style = MaterialTheme.typography.body2,
                        color = WearFileColors.OnSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }

            else -> {
                items(state.entries, key = { it.path }) { item ->
                    val iconSpec = fileIconSpec(item)
                    val isSelected = item.path in state.selectedPaths
                    val subtitle = if (item.isDirectory) {
                        item.childCount?.let { stringResource(R.string.items_count, it) } ?: ""
                    } else {
                        "${FileFormatters.formatSize(item.sizeBytes)} · ${FileFormatters.formatShortDate(item.lastModified)}"
                    }

                    val selectableInCurrentMode = when (mode) {
                        DocumentsUiMode.OPEN_DOCUMENT_TREE, DocumentsUiMode.CREATE_DOCUMENT -> item.isDirectory
                        DocumentsUiMode.OPEN_DOCUMENT, DocumentsUiMode.GET_CONTENT ->
                            item.isDirectory || item.matchesMimeFilter || !state.enforceMimeFilter
                        DocumentsUiMode.BROWSE -> true
                    }

                    if (isMultiSelectActive && !item.isDirectory) {
                        ToggleChip(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (selectableInCurrentMode) 1f else 0.45f),
                            checked = isSelected,
                            enabled = selectableInCurrentMode,
                            onCheckedChange = { onToggleSelect(item.file) },
                            colors = ToggleChipDefaults.toggleChipColors(
                                checkedStartBackgroundColor = WearFileColors.SurfaceElevated,
                                checkedEndBackgroundColor = WearFileColors.Primary.copy(alpha = 0.28f),
                                uncheckedStartBackgroundColor = WearFileColors.Surface,
                                uncheckedEndBackgroundColor = WearFileColors.Surface
                            ),
                            appIcon = {
                                Icon(
                                    imageVector = iconSpec.icon,
                                    contentDescription = null,
                                    tint = iconSpec.tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = item.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            secondaryLabel = if (subtitle.isNotEmpty()) {
                                {
                                    Text(
                                        text = subtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else null,
                            toggleControl = {
                                Checkbox(checked = isSelected)
                            }
                        )
                    } else {
                        Chip(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (selectableInCurrentMode) 1f else 0.45f),
                            enabled = selectableInCurrentMode,
                            onClick = {
                                if (item.isDirectory) {
                                    onOpenDirectory(item.file)
                                } else {
                                    onItemClick(item)
                                }
                            },
                            colors = ChipDefaults.secondaryChipColors(
                                backgroundColor = WearFileColors.Surface
                            ),
                            icon = {
                                Icon(
                                    imageVector = iconSpec.icon,
                                    contentDescription = null,
                                    tint = iconSpec.tint,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = item.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            secondaryLabel = if (subtitle.isNotEmpty()) {
                                {
                                    Text(
                                        text = subtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else null
                        )
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
