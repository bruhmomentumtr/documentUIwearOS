package com.bruhmomentumtr.wearfiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.bruhmomentumtr.wearfiles.DocumentsUiMode
import com.bruhmomentumtr.wearfiles.DocumentsUiRequest
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.data.FileFormatters
import com.bruhmomentumtr.wearfiles.data.StorageRoot
import com.bruhmomentumtr.wearfiles.data.StorageRootType
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.components.storageRootIconSpec
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors

@Composable
fun RootsScreen(
    request: DocumentsUiRequest,
    roots: List<StorageRoot>,
    hasAllFilesAccess: Boolean,
    listState: ScalingLazyListState,
    onSelectRoot: (StorageRoot) -> Unit,
    onOpenPermissionHelp: () -> Unit,
    onOpenSafDiagnostics: () -> Unit,
    onCancelPicker: () -> Unit
) {
    val storageRoots = roots.filter { !it.isQuickFolder }
    val quickFolders = roots.filter { it.isQuickFolder }

    val headerTitle = when (request.mode) {
        DocumentsUiMode.BROWSE -> stringResource(R.string.roots_title)
        DocumentsUiMode.OPEN_DOCUMENT, DocumentsUiMode.GET_CONTENT -> {
            if (request.allowMultiple) {
                stringResource(R.string.mode_open_multiple)
            } else {
                stringResource(R.string.mode_open_document)
            }
        }
        DocumentsUiMode.OPEN_DOCUMENT_TREE -> stringResource(R.string.mode_open_tree)
        DocumentsUiMode.CREATE_DOCUMENT -> stringResource(R.string.mode_create_document)
    }

    WearRotaryScalingList(listState = listState) {
        item(key = "header") {
            ListHeader {
                Column {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.title3,
                        color = if (request.isPickerMode) WearFileColors.Primary else WearFileColors.OnSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (request.isPickerMode && request.hasRestrictiveMimeFilter) {
                        Text(
                            text = request.mimeTypes.joinToString(", "),
                            style = MaterialTheme.typography.caption3,
                            color = WearFileColors.OnSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (!hasAllFilesAccess) {
            item(key = "permission_banner") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenPermissionHelp,
                    colors = ChipDefaults.chipColors(
                        backgroundColor = WearFileColors.Warning.copy(alpha = 0.2f),
                        contentColor = WearFileColors.Warning,
                        secondaryContentColor = WearFileColors.OnSurface
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = WearFileColors.Warning,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.permission_needed_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = stringResource(R.string.permission_needed_subtitle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        item(key = "section_storage") {
            Text(
                text = stringResource(R.string.storage_roots),
                style = MaterialTheme.typography.caption2,
                color = WearFileColors.OnSurfaceMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
        }

        items(storageRoots, key = { it.id }) { root ->
            val iconSpec = storageRootIconSpec(root.type)
            val title = rootLabel(root.type)
            val space = root.spaceInfo

            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSelectRoot(root) },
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
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                secondaryLabel = space?.let { info ->
                    {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${FileFormatters.formatSize(info.usedBytes)} / ${FileFormatters.formatSize(info.totalBytes)}",
                                style = MaterialTheme.typography.caption3,
                                color = WearFileColors.OnSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(WearFileColors.SurfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(info.usedFraction.coerceIn(0.03f, 1f))
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (info.usedFraction > 0.88f) WearFileColors.Error
                                            else WearFileColors.Primary
                                        )
                                )
                            }
                        }
                    }
                }
            )
        }

        if (quickFolders.isNotEmpty()) {
            item(key = "section_quick") {
                Text(
                    text = stringResource(R.string.quick_folders),
                    style = MaterialTheme.typography.caption2,
                    color = WearFileColors.OnSurfaceMuted,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }

            items(quickFolders, key = { it.id }) { folder ->
                val iconSpec = storageRootIconSpec(folder.type)
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelectRoot(folder) },
                    colors = ChipDefaults.secondaryChipColors(
                        backgroundColor = WearFileColors.Surface
                    ),
                    icon = {
                        Icon(
                            imageVector = iconSpec.icon,
                            contentDescription = null,
                            tint = iconSpec.tint,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = rootLabel(folder.type),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        if (request.isPickerMode) {
            item(key = "cancel_picker") {
                Spacer(modifier = Modifier.height(4.dp))
                CompactChip(
                    onClick = onCancelPicker,
                    colors = ChipDefaults.secondaryChipColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(text = stringResource(R.string.cancel_picker))
                    }
                )
            }
        } else {
            item(key = "saf_diagnostics") {
                Spacer(modifier = Modifier.height(4.dp))
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenSafDiagnostics,
                    colors = ChipDefaults.secondaryChipColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = null,
                            tint = WearFileColors.CodeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.saf_diagnostics_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun rootLabel(type: StorageRootType): String = when (type) {
    StorageRootType.INTERNAL -> stringResource(R.string.storage_internal)
    StorageRootType.APP_FILES -> stringResource(R.string.storage_app_files)
    StorageRootType.DOWNLOADS -> stringResource(R.string.folder_downloads)
    StorageRootType.DOCUMENTS -> stringResource(R.string.folder_documents)
    StorageRootType.PICTURES -> stringResource(R.string.folder_pictures)
    StorageRootType.MUSIC -> stringResource(R.string.folder_music)
    StorageRootType.DCIM -> stringResource(R.string.folder_dcim)
}
