package com.piroman.elara.ui.lyriccard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.piroman.elara.ui.components.ElaraSheet
import com.piroman.elara.ui.theme.ElaraTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CardPreviewInk = Color(0xFF120D20)
private val CardPreviewAccent = Color(0xFFB9A7FF)

/**
 * Bottom-sheet composer for shareable lyric cards. Shows the exact rendered
 * bitmap that Share/Save will use, with 1-3 line choices derived from the
 * pressed lyric line.
 */
@Composable
internal fun LyricShareSheet(
    request: LyricShareRequest,
    onDismissRequest: () -> Unit
) {
    val options = remember(request) {
        LyricCardRules.lineCountOptions(request.lyrics, request.lineIndex)
    }
    if (options.isEmpty()) {
        ElaraSheet(onDismissRequest = onDismissRequest, title = "Share lyric") {
            Text(
                text = "Choose a lyric line with words to make a card.",
                style = ElaraTheme.type.body,
                color = ElaraTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
        return
    }
    LyricShareCardSheet(
        request = request,
        options = options,
        onDismissRequest = onDismissRequest
    )
}

@Composable
private fun LyricShareCardSheet(
    request: LyricShareRequest,
    options: List<Int>,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lineCount by remember(request) { mutableIntStateOf(options.first()) }
    val selectedLines = remember(request, lineCount) {
        LyricCardRules.selectLines(request.lyrics, request.lineIndex, lineCount)
    }
    val cardCache = remember(request) { mutableMapOf<Int, android.graphics.Bitmap>() }
    var cardBitmap by remember(request) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var rendering by remember(request) { mutableStateOf(true) }
    var renderFailed by remember(request) { mutableStateOf(false) }
    var renderAttempt by remember(request) { mutableIntStateOf(0) }
    var isSaving by remember(request) { mutableStateOf(false) }
    var isSharing by remember(request) { mutableStateOf(false) }

    LaunchedEffect(request, lineCount, renderAttempt) {
        val cached = cardCache[lineCount]
        if (cached != null && !cached.isRecycled) {
            cardBitmap = cached
            renderFailed = false
            rendering = false
            return@LaunchedEffect
        }
        rendering = true
        renderFailed = false
        cardBitmap = null
        try {
            val rendered = LyricCardRenderer.render(
                context = context.applicationContext,
                track = request.track,
                lines = selectedLines
            )
            cardCache[lineCount] = rendered
            cardBitmap = rendered
            rendering = false
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            renderFailed = true
            rendering = false
        }
    }

    val previewBitmap = remember(cardBitmap) { cardBitmap?.asImageBitmap() }
    val caption = remember(request, selectedLines) {
        LyricCardRules.shareCaption(request.track, selectedLines)
    }
    val previewDescription = remember(request, selectedLines) {
        "Lyric card preview: ${selectedLines.joinToString(" ")} — " +
            "${LyricCardRules.title(request.track)} by ${LyricCardRules.artist(request.track)}"
    }

    val saveCurrentCard: suspend () -> Unit = {
        val bitmap = cardBitmap
        if (bitmap != null && !bitmap.isRecycled) {
            isSaving = true
            val saved = try {
                LyricCardStore.saveToGallery(
                    context.applicationContext,
                    bitmap,
                    LyricCardRules.fileName(System.currentTimeMillis())
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                false
            }
            isSaving = false
            Toast.makeText(
                context,
                if (saved) "Saved to Pictures/Elara" else "Couldn't save image",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { saveCurrentCard() }
        } else {
            Toast.makeText(
                context,
                "Storage permission is needed to save images",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val canAct = cardBitmap != null && !rendering && !renderFailed && !isSaving && !isSharing

    val selectLineCount: (Int) -> Unit = { count ->
        if (count != lineCount) {
            lineCount = count
            val cached = cardCache[count]
            cardBitmap = cached
            renderFailed = false
            rendering = cached == null
        }
    }

    val retryRender: () -> Unit = {
        cardCache.remove(lineCount)
        cardBitmap = null
        renderFailed = false
        rendering = true
        renderAttempt += 1
    }

    val onShareClick: () -> Unit = {
        val bitmap = cardBitmap
        if (canAct && bitmap != null) {
            scope.launch {
                isSharing = true
                try {
                    val uri = LyricCardStore.writeShareFile(
                        context.applicationContext,
                        bitmap,
                        LyricCardRules.fileName(System.currentTimeMillis())
                    )
                    val chooser = LyricCardStore.shareIntent(context, uri, caption)
                    context.startActivity(chooser)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Throwable) {
                    Toast.makeText(context, "Couldn't share image", Toast.LENGTH_SHORT).show()
                } finally {
                    isSharing = false
                }
            }
        }
    }

    val onSaveClick: () -> Unit = {
        if (canAct) {
            val needsLegacyPermission =
                Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
            if (needsLegacyPermission) {
                writePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                scope.launch { saveCurrentCard() }
            }
        }
    }

    ElaraSheet(onDismissRequest = onDismissRequest, title = "Share lyric") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val previewWidth = minOf(maxWidth * 0.82f, 300.dp)
                CardPreview(
                    width = previewWidth,
                    bitmap = previewBitmap,
                    rendering = rendering,
                    failed = renderFailed,
                    previewDescription = previewDescription,
                    onRetry = retryRender
                )
            }

            if (options.size > 1) {
                Spacer(modifier = Modifier.height(14.dp))
                LineCountPicker(
                    options = options,
                    selected = lineCount,
                    onSelect = selectLineCount
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CardActionButton(
                    label = if (isSharing) "Sharing…" else "Share",
                    icon = Icons.Default.Share,
                    primary = true,
                    enabled = canAct,
                    onClick = onShareClick,
                    modifier = Modifier.weight(1f)
                )
                CardActionButton(
                    label = if (isSaving) "Saving…" else "Save",
                    icon = Icons.Default.Download,
                    primary = false,
                    enabled = canAct,
                    onClick = onSaveClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CardPreview(
    width: Dp,
    bitmap: ImageBitmap?,
    rendering: Boolean,
    failed: Boolean,
    previewDescription: String,
    onRetry: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .width(width)
            .aspectRatio(LyricCardRenderer.AspectRatio)
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(CardPreviewInk),
        contentAlignment = Alignment.Center
    ) {
        when {
            rendering -> Column(
                modifier = Modifier
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Rendering lyric card"
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = CardPreviewAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Rendering card…",
                    style = ElaraTheme.type.body,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            failed -> Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Couldn't create this card",
                    style = ElaraTheme.type.body,
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = onRetry)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Try again",
                        style = ElaraTheme.type.action,
                        color = CardPreviewAccent,
                        maxLines = 1
                    )
                }
            }

            bitmap != null -> Image(
                bitmap = bitmap,
                contentDescription = previewDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun LineCountPicker(
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { count ->
            val isSelected = count == selected
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(count) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) colors.accent else colors.pillFill)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (count == 1) "1 line" else "$count lines",
                        style = ElaraTheme.type.pillSmall,
                        color = if (isSelected) colors.onAccent else colors.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CardActionButton(
    label: String,
    icon: ImageVector,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    val background = when {
        primary && enabled -> colors.accent
        primary -> colors.accent.copy(alpha = 0.38f)
        else -> colors.pillFill
    }
    val contentColor = when {
        !enabled && primary -> colors.onAccent.copy(alpha = 0.72f)
        !enabled -> colors.textDisabled
        primary -> colors.onAccent
        else -> colors.textPrimary
    }
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = ElaraTheme.type.action,
            color = contentColor,
            maxLines = 1
        )
    }
}
