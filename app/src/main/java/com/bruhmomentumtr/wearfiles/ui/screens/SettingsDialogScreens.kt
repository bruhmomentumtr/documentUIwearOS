package com.bruhmomentumtr.wearfiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.RadioButton
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.ToggleChipDefaults
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.data.SortOption
import com.bruhmomentumtr.wearfiles.ui.TextInputPurpose
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors
import java.io.File

@Composable
fun SortOptionsScreen(
    currentSort: SortOption,
    showHidden: Boolean,
    showMimeFilterToggle: Boolean,
    enforceMimeFilter: Boolean,
    listState: ScalingLazyListState,
    onSelectSort: (SortOption) -> Unit,
    onToggleHidden: (Boolean) -> Unit,
    onToggleShowAllMime: (Boolean) -> Unit
) {
    val sortItems = listOf(
        SortOption.NAME_ASC to R.string.sort_name_asc,
        SortOption.NAME_DESC to R.string.sort_name_desc,
        SortOption.DATE_DESC to R.string.sort_date_desc,
        SortOption.SIZE_DESC to R.string.sort_size_desc
    )

    WearRotaryScalingList(listState = listState) {
        item(key = "header") {
            ListHeader {
                Text(
                    text = stringResource(R.string.action_sort),
                    style = MaterialTheme.typography.title3,
                    textAlign = TextAlign.Center
                )
            }
        }

        sortItems.forEach { (option, labelRes) ->
            item(key = option.name) {
                ToggleChip(
                    modifier = Modifier.fillMaxWidth(),
                    checked = currentSort == option,
                    onCheckedChange = { onSelectSort(option) },
                    colors = ToggleChipDefaults.toggleChipColors(
                        uncheckedStartBackgroundColor = WearFileColors.Surface,
                        uncheckedEndBackgroundColor = WearFileColors.Surface
                    ),
                    label = { Text(stringResource(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    toggleControl = { RadioButton(selected = currentSort == option) }
                )
            }
        }

        item(key = "hidden_toggle") {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = showHidden,
                onCheckedChange = onToggleHidden,
                colors = ToggleChipDefaults.toggleChipColors(
                    uncheckedStartBackgroundColor = WearFileColors.Surface,
                    uncheckedEndBackgroundColor = WearFileColors.Surface
                ),
                label = {
                    Text(
                        text = stringResource(R.string.show_hidden_files),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                toggleControl = { Switch(checked = showHidden) }
            )
        }

        if (showMimeFilterToggle) {
            item(key = "mime_toggle") {
                val showAll = !enforceMimeFilter
                ToggleChip(
                    modifier = Modifier.fillMaxWidth(),
                    checked = showAll,
                    onCheckedChange = { onToggleShowAllMime(!it) },
                    colors = ToggleChipDefaults.toggleChipColors(
                        uncheckedStartBackgroundColor = WearFileColors.Surface,
                        uncheckedEndBackgroundColor = WearFileColors.Surface
                    ),
                    label = {
                        Text(
                            text = stringResource(R.string.filter_all_files),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    toggleControl = { Switch(checked = showAll) }
                )
            }
        }
    }
}

@Composable
fun TextInputScreen(
    purpose: TextInputPurpose,
    initialText: String,
    listState: ScalingLazyListState,
    onLaunchRemoteInput: (prompt: String, onResult: (String) -> Unit) -> Unit,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    var value by remember(purpose, initialText) { mutableStateOf(initialText) }
    val prompt = when (purpose) {
        TextInputPurpose.NEW_FOLDER -> stringResource(R.string.input_new_folder_prompt)
        TextInputPurpose.RENAME -> stringResource(R.string.input_rename_prompt)
        TextInputPurpose.CREATE_FILENAME -> stringResource(R.string.input_filename_prompt)
        TextInputPurpose.SEARCH -> stringResource(R.string.input_search_prompt)
    }

    WearRotaryScalingList(listState = listState) {
        item(key = "header") {
            ListHeader {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.title3,
                    textAlign = TextAlign.Center
                )
            }
        }

        item(key = "watch_keyboard") {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onLaunchRemoteInput(prompt) { entered ->
                        value = entered
                        onSubmit(entered)
                    }
                },
                colors = ChipDefaults.primaryChipColors(
                    backgroundColor = WearFileColors.Primary,
                    contentColor = WearFileColors.OnPrimary
                ),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = { Text(stringResource(R.string.input_keyboard)) }
            )
        }

        item(key = "inline_field") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(WearFileColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = WearFileColors.OnSurface,
                        fontSize = 13.sp
                    ),
                    cursorBrush = SolidColor(WearFileColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.secondaryButtonColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    )
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.input_cancel))
                }
                Button(
                    onClick = { onSubmit(value) },
                    colors = ButtonDefaults.primaryButtonColors(
                        backgroundColor = WearFileColors.Primary,
                        contentColor = WearFileColors.OnPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.input_save))
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteScreen(
    files: List<File>,
    listState: ScalingLazyListState,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val summary = if (files.size == 1) {
        files.first().name
    } else {
        stringResource(R.string.items_count, files.size)
    }

    WearRotaryScalingList(listState = listState) {
        item(key = "title") {
            ListHeader {
                Text(
                    text = stringResource(R.string.confirm_delete_title),
                    style = MaterialTheme.typography.title3,
                    color = WearFileColors.Error,
                    textAlign = TextAlign.Center
                )
            }
        }

        item(key = "body") {
            Text(
                text = stringResource(R.string.confirm_delete_body, summary),
                style = MaterialTheme.typography.body2,
                color = WearFileColors.OnSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        item(key = "buttons") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.secondaryButtonColors(
                        backgroundColor = WearFileColors.SurfaceElevated
                    )
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.confirm_no))
                }
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.primaryButtonColors(
                        backgroundColor = WearFileColors.Error,
                        contentColor = WearFileColors.Background
                    )
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.confirm_yes))
                }
            }
        }
    }
}
