package com.bruhmomentumtr.wearfiles.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

object WearFileColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1A1E26)
    val SurfaceElevated = Color(0xFF252B36)
    val Primary = Color(0xFF58C4FF)
    val PrimaryVariant = Color(0xFF1E88E5)
    val OnPrimary = Color(0xFF001D32)
    val Secondary = Color(0xFF4DD0E1)
    val OnSurface = Color(0xFFF2F5FA)
    val OnSurfaceMuted = Color(0xFFA0AEC0)
    val Error = Color(0xFFFF6B6B)
    val Warning = Color(0xFFFFB74D)
    val Success = Color(0xFF66BB6A)

    // File type accent colors
    val FolderAmber = Color(0xFFFFCA28)
    val ImagePink = Color(0xFFF06292)
    val AudioPurple = Color(0xFFBA68C8)
    val VideoRed = Color(0xFFEF5350)
    val CodeCyan = Color(0xFF4DD0E1)
    val ArchiveOrange = Color(0xFFFF8A65)
    val PdfCrimson = Color(0xFFE57373)
    val ApkGreen = Color(0xFF81C784)
    val GenericBlue = Color(0xFF90CAF9)
}

private val WearColorPalette = Colors(
    primary = WearFileColors.Primary,
    primaryVariant = WearFileColors.PrimaryVariant,
    secondary = WearFileColors.Secondary,
    secondaryVariant = WearFileColors.PrimaryVariant,
    background = WearFileColors.Background,
    surface = WearFileColors.Surface,
    error = WearFileColors.Error,
    onPrimary = WearFileColors.OnPrimary,
    onSecondary = WearFileColors.OnPrimary,
    onBackground = WearFileColors.OnSurface,
    onSurface = WearFileColors.OnSurface,
    onSurfaceVariant = WearFileColors.OnSurfaceMuted,
    onError = Color.Black
)

@Composable
fun WearFilesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = WearColorPalette,
        content = content
    )
}
