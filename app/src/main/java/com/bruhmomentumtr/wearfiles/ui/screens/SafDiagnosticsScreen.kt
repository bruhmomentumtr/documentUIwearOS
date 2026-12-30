package com.bruhmomentumtr.wearfiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.SafIntentDiagnostic
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors

@Composable
fun SafDiagnosticsScreen(
    diagnostics: List<SafIntentDiagnostic>,
    lastSelfTestResult: String?,
    listState: ScalingLazyListState,
    onRefresh: () -> Unit,
    onSelfTestOpenDocument: () -> Unit,
    onSelfTestOpenTree: () -> Unit
) {
    val blockingPackages = diagnostics.mapNotNull { it.blockingPackage }.distinct()

    WearRotaryScalingList(listState = listState) {
        item(key = "header") {
            ListHeader {
                Text(
                    text = stringResource(R.string.saf_diagnostics_title),
                    style = MaterialTheme.typography.title3,
                    textAlign = TextAlign.Center
                )
            }
        }

        item(key = "test_open_doc") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onSelfTestOpenDocument,
                colors = ChipDefaults.primaryChipColors(
                    backgroundColor = WearFileColors.Primary,
                    contentColor = WearFileColors.OnPrimary
                ),
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.saf_test_open_doc),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        item(key = "test_open_tree") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onSelfTestOpenTree,
                colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.SurfaceElevated),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = WearFileColors.FolderAmber,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.saf_test_open_tree),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        if (lastSelfTestResult != null) {
            item(key = "test_result") {
                Text(
                    text = lastSelfTestResult,
                    style = MaterialTheme.typography.caption2,
                    color = WearFileColors.CodeCyan,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(WearFileColors.Surface)
                        .padding(8.dp)
                )
            }
        }

        items(diagnostics, key = { it.label }) { diag ->
            val winner = diag.resolvedWinner
            val ok = diag.isWearFilesWinning
            val subtitle = when {
                winner == null -> stringResource(R.string.saf_no_handler)
                winner.isSelf -> "Wear Files (p=${winner.priority})"
                winner.packageName == "android" -> "Chooser (${diag.allHandlers.size})"
                else -> "${winner.packageName} (p=${winner.priority})"
            }

            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onRefresh,
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (ok) {
                        WearFileColors.Success.copy(alpha = 0.16f)
                    } else {
                        WearFileColors.Warning.copy(alpha = 0.18f)
                    },
                    contentColor = WearFileColors.OnSurface,
                    secondaryContentColor = if (ok) WearFileColors.Success else WearFileColors.Warning
                ),
                icon = {
                    Icon(
                        imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (ok) WearFileColors.Success else WearFileColors.Warning,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = diag.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                secondaryLabel = {
                    Text(
                        text = subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        if (blockingPackages.isNotEmpty()) {
            item(key = "blocking_hint") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(WearFileColors.Surface)
                        .padding(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.saf_blocker_hint),
                        style = MaterialTheme.typography.caption2,
                        color = WearFileColors.Warning,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    blockingPackages.forEach { pkg ->
                        Text(
                            text = "adb shell pm disable-user --user 0 $pkg",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            color = WearFileColors.CodeCyan,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        item(key = "refresh") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = onRefresh,
                colors = ChipDefaults.secondaryChipColors(backgroundColor = WearFileColors.SurfaceElevated),
                icon = { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(stringResource(R.string.saf_refresh)) }
            )
        }
    }
}
