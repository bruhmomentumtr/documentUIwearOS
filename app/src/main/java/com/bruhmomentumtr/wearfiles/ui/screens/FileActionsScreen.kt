package com.bruhmomentumtr.wearfiles.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.data.FileFormatters
import com.bruhmomentumtr.wearfiles.data.FileItem
import com.bruhmomentumtr.wearfiles.data.MimeTypeMatcher
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.components.fileIconSpec
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors

@Composable
fun FileActionsScreen(
    item: FileItem,
    isSelected: Boolean,
    listState: ScalingLazyListState,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onViewText: () -> Unit,
    onViewImage: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onToggleSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val iconSpec = fileIconSpec(item)
    val canTextPreview = !item.isDirectory && MimeTypeMatcher.isTextPreviewable(item.name, item.mimeType)
    val canImagePreview = !item.isDirectory && MimeTypeMatcher.isImagePreviewable(item.mimeType)

    WearRotaryScalingList(listState = listState) {
        item(key = "header") {
            ListHeader {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = iconSpec.icon,
                        contentDescription = null,
                        tint = iconSpec.tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.title3,
                        color = WearFileColors.OnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${FileFormatters.formatSize(item.sizeBytes)} · ${item.mimeType}",
                        style = MaterialTheme.typography.caption3,
                        color = WearFileColors.OnSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (canTextPreview) {
            item(key = "view_text") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onViewText,
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    ),
                    icon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    label = { Text(stringResource(R.string.action_view_text)) }
                )
            }
        }

        if (canImagePreview) {
            item(key = "view_image") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onViewImage,
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    ),
                    icon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    label = { Text(stringResource(R.string.action_view_image)) }
                )
            }
        }

        if (!item.isDirectory) {
            item(key = "share") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onShare,
                    colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.SurfaceElevated),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = WearFileColors.Secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.action_share)) }
                )
            }

            item(key = "open_external") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenExternal,
                    colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.Surface),
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = WearFileColors.Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.action_open)) }
                )
            }
        }

        item(key = "select") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onToggleSelect,
                colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.Surface),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = WearFileColors.Secondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        stringResource(
                            if (isSelected) R.string.action_deselect else R.string.action_select
                        )
                    )
                }
            )
        }

        item(key = "copy") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onCopy,
                colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.Surface),
                icon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text(stringResource(R.string.action_copy)) }
            )
        }

        item(key = "move") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onMove,
                colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.Surface),
                icon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text(stringResource(R.string.action_move)) }
            )
        }

        item(key = "rename") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onRename,
                colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.Surface),
                icon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text(stringResource(R.string.action_rename)) }
            )
        }

        item(key = "delete") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onDelete,
                colors = ChipDefaults.chipColors(
                    backgroundColor = WearFileColors.Error.copy(alpha = 0.22f),
                    contentColor = WearFileColors.Error
                ),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = WearFileColors.Error,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = { Text(stringResource(R.string.action_delete)) }
            )
        }

        item(key = "details_path") {
            Text(
                text = "${item.path}\n${FileFormatters.formatShortDate(item.lastModified)}",
                style = MaterialTheme.typography.caption3,
                color = WearFileColors.OnSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
