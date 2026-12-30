package com.bruhmomentumtr.wearfiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors

@Composable
fun PermissionHelpScreen(
    hasAllFilesAccess: Boolean,
    packageNameForAdb: String,
    listState: ScalingLazyListState,
    onOpenSettings: () -> Unit
) {
    WearRotaryScalingList(listState = listState) {
        item(key = "header") {
            ListHeader {
                Text(
                    text = stringResource(R.string.permission_help_title),
                    style = MaterialTheme.typography.title3,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (hasAllFilesAccess) {
            item(key = "granted") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {},
                    enabled = false,
                    colors = ChipDefaults.chipColors(
                        disabledBackgroundColor = WearFileColors.Success.copy(alpha = 0.2f),
                        disabledContentColor = WearFileColors.Success
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = WearFileColors.Success,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.permission_granted)) }
                )
            }
        } else {
            item(key = "open_settings") {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenSettings,
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.permission_open_settings)) }
                )
            }
        }

        item(key = "adb_hint") {
            Text(
                text = stringResource(R.string.permission_adb_hint),
                style = MaterialTheme.typography.caption2,
                color = WearFileColors.OnSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        item(key = "adb_cmd") {
            Text(
                text = "adb shell appops set $packageNameForAdb MANAGE_EXTERNAL_STORAGE allow",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = WearFileColors.CodeCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WearFileColors.Surface)
                    .padding(10.dp)
            )
        }
    }
}
