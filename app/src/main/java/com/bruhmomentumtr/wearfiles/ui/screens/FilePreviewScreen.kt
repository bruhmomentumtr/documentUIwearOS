package com.bruhmomentumtr.wearfiles.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.bruhmomentumtr.wearfiles.R
import com.bruhmomentumtr.wearfiles.data.FileItem
import com.bruhmomentumtr.wearfiles.data.TextPreviewResult
import com.bruhmomentumtr.wearfiles.ui.components.WearRotaryScalingList
import com.bruhmomentumtr.wearfiles.ui.theme.WearFileColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TextPreviewScreen(
    item: FileItem,
    isLoading: Boolean,
    preview: TextPreviewResult?,
    listState: ScalingLazyListState
) {
    WearRotaryScalingList(listState = listState) {
        item(key = "title") {
            ListHeader {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.title3,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        when {
            isLoading -> {
                item(key = "loading") {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(20.dp)
                            .size(28.dp),
                        indicatorColor = WearFileColors.Primary
                    )
                }
            }

            preview == null -> Unit

            preview.isBinary -> {
                item(key = "binary") {
                    Text(
                        text = stringResource(R.string.preview_binary_warning),
                        style = MaterialTheme.typography.body2,
                        color = WearFileColors.Warning,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            else -> {
                if (preview.isTruncated) {
                    item(key = "truncated") {
                        Text(
                            text = stringResource(R.string.preview_truncated),
                            style = MaterialTheme.typography.caption3,
                            color = WearFileColors.Warning,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                val chunks = preview.content.lines().chunked(24)
                chunks.forEachIndexed { idx, lines ->
                    item(key = "chunk_$idx") {
                        Text(
                            text = lines.joinToString("\n"),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = WearFileColors.OnSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImagePreviewScreen(item: FileItem) {
    var bitmap by remember(item.path) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(item.path) { mutableStateOf(false) }
    var showOverlay by remember { mutableStateOf(true) }

    LaunchedEffect(item.path) {
        val decoded = withContext(Dispatchers.IO) {
            decodeSampledBitmap(item.file, maxDimension = 512)
        }
        bitmap = decoded
        failed = decoded == null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { showOverlay = !showOverlay },
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            failed -> {
                Text(
                    text = stringResource(R.string.preview_binary_warning),
                    color = WearFileColors.Error,
                    style = MaterialTheme.typography.body2,
                    textAlign = TextAlign.Center
                )
            }

            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    indicatorColor = WearFileColors.Primary
                )
            }
        }

        if (showOverlay) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.caption3,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

private fun decodeSampledBitmap(file: File, maxDimension: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
}.getOrNull()
