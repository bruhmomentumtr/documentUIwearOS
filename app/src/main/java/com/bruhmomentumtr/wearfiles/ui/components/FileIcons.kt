package com.bruhmomentumtr.wearfiles.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListAnchorType
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import com.bruhmomentumtr.wearfiles.data.FileItem
import com.bruhmomentumtr.wearfiles.data.MimeTypeMatcher
import com.bruhmomentumtr.wearfiles.data.StorageRootType
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors

data class FileIconSpec(
    val icon: ImageVector,
    val tint: Color
)

fun fileIconSpec(item: FileItem): FileIconSpec {
    if (item.isDirectory) {
        return FileIconSpec(Icons.Rounded.Folder, WearFileColors.FolderAmber)
    }
    val mime = item.mimeType.lowercase()
    return when {
        mime.startsWith("image/") -> FileIconSpec(Icons.Rounded.Image, WearFileColors.ImagePink)
        mime.startsWith("audio/") -> FileIconSpec(Icons.Rounded.AudioFile, WearFileColors.AudioPurple)
        mime.startsWith("video/") -> FileIconSpec(Icons.Rounded.VideoFile, WearFileColors.VideoRed)
        mime == "application/pdf" -> FileIconSpec(Icons.Rounded.PictureAsPdf, WearFileColors.PdfCrimson)
        mime == "application/vnd.android.package-archive" -> FileIconSpec(Icons.Rounded.Android, WearFileColors.ApkGreen)
        mime in setOf(
            "application/zip",
            "application/x-tar",
            "application/gzip",
            "application/x-bzip2",
            "application/x-xz",
            "application/x-7z-compressed",
            "application/vnd.rar"
        ) -> FileIconSpec(Icons.Rounded.FolderZip, WearFileColors.ArchiveOrange)

        MimeTypeMatcher.isTextPreviewable(item.name, mime) -> {
            val isCode = item.name.substringAfterLast('.', "").lowercase() in setOf(
                "kt", "kts", "java", "py", "js", "ts", "json", "xml", "yaml", "yml", "sh", "c", "cpp", "rs", "go", "html", "css"
            )
            if (isCode) {
                FileIconSpec(Icons.Rounded.Code, WearFileColors.CodeCyan)
            } else {
                FileIconSpec(Icons.Rounded.Description, WearFileColors.GenericBlue)
            }
        }

        else -> FileIconSpec(Icons.AutoMirrored.Rounded.InsertDriveFile, WearFileColors.GenericBlue)
    }
}

fun storageRootIconSpec(type: StorageRootType): FileIconSpec = when (type) {
    StorageRootType.INTERNAL -> FileIconSpec(Icons.Rounded.Storage, WearFileColors.Primary)
    StorageRootType.APP_FILES -> FileIconSpec(Icons.Rounded.FolderSpecial, WearFileColors.Secondary)
    StorageRootType.DOWNLOADS -> FileIconSpec(Icons.Rounded.Download, WearFileColors.ApkGreen)
    StorageRootType.DOCUMENTS -> FileIconSpec(Icons.Rounded.Description, WearFileColors.GenericBlue)
    StorageRootType.PICTURES -> FileIconSpec(Icons.Rounded.PhotoLibrary, WearFileColors.ImagePink)
    StorageRootType.MUSIC -> FileIconSpec(Icons.Rounded.MusicNote, WearFileColors.AudioPurple)
    StorageRootType.DCIM -> FileIconSpec(Icons.Rounded.PhotoCamera, WearFileColors.FolderAmber)
}

@Composable
fun WearRotaryScalingList(
    listState: ScalingLazyListState,
    modifier: Modifier = Modifier,
    content: ScalingLazyListScope.() -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    ScalingLazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .rotaryScrollable(
                behavior = RotaryScrollableDefaults.behavior(scrollableState = listState),
                focusRequester = focusRequester
            )
            .focusRequester(focusRequester)
            .focusable(),
        contentPadding = PaddingValues(top = 28.dp, bottom = 44.dp, start = 8.dp, end = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        anchorType = ScalingLazyListAnchorType.ItemStart,
        content = content
    )
}
