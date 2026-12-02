package com.photonne.app.ui.upload

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import com.photonne.app.ui.devicebackup.uploadErrorHint
import com.photonne.app.ui.theme.IconSize
import com.photonne.app.ui.theme.ProgressHeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.photonne.app.ui.main.SubscreenFloatingChrome
import com.photonne.app.ui.main.SubscreenScroll
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import com.photonne.app.ui.format.humanBytes
import org.jetbrains.compose.resources.pluralStringResource
import com.photonne.app.resources.upload_batch_done
import com.photonne.app.resources.upload_batch_view
import com.photonne.app.resources.upload_batch_add_to_album
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.photonne.app.resources.Res
import com.photonne.app.resources.upload_item_progress
import com.photonne.app.resources.action_close
import com.photonne.app.resources.action_remove
import com.photonne.app.resources.action_retry
import com.photonne.app.resources.upload_action_add
import com.photonne.app.resources.upload_action_cancel_all
import com.photonne.app.resources.upload_action_clear_finished
import com.photonne.app.resources.upload_empty_subtitle
import com.photonne.app.resources.upload_empty_title
import com.photonne.app.resources.upload_summary
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.theme.EmptyState as SharedEmptyState
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.ui.theme.PhotonneIcons
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.Spacing

@Composable
fun UploadScreen(
    state: UploadUiState,
    onPicked: (List<PickedFile>) -> Unit,
    onPickerError: (String) -> Unit,
    onRetry: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onCancelAll: () -> Unit,
    onClearFinished: () -> Unit,
    onDismissPickerError: () -> Unit,
    onViewBatch: () -> Unit = {},
    onAddBatchToAlbum: () -> Unit = {},
    onDismissBatch: () -> Unit = {},
    title: String = "",
    onBack: () -> Unit = {},
    onChromeVisibleChange: (Boolean) -> Unit = {}
) {
    // Cromo flotante como el resto de subpantallas (antes era la última con la
    // barra acoplada del Scaffold): la cola corre por debajo de la cápsula y
    // esta se esconde al bajar. El recuento de pendientes ya lo dice la
    // cabecera de la lista, así que la cápsula lleva solo el título.
    val reservedTop = com.photonne.app.ui.main.subscreenChromeReservedTop()
    val hazeState = androidx.compose.runtime.remember { dev.chrisbanes.haze.HazeState() }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val pickMedia = rememberMediaPicker(onPicked)
    val onPickFiles: () -> Unit = {
        runCatching { pickMedia() }.onFailure { error ->
            onPickerError(
                when (error) {
                    is MediaPickerUnavailable -> error.message ?: "El selector no está disponible"
                    else -> error.message ?: "No se pudo abrir el selector"
                }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.items.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(top = reservedTop)) {
                state.pickerError?.let { error ->
                    UploadErrorBanner(message = error, onDismiss = onDismissPickerError)
                }
                state.lastBatch?.let { batch ->
                    BatchSummaryCard(
                        count = batch.size,
                        isBusy = state.isBulkMutating,
                        onView = onViewBatch,
                        onAddToAlbum = onAddBatchToAlbum,
                        onDismiss = onDismissBatch
                    )
                }
                ClickableEmptyState(onPickFiles = onPickFiles)
            }
        } else {
            // Una sola lista: cabecera, avisos y filas se desplazan juntos por
            // debajo del cromo.
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                contentPadding = PaddingValues(top = reservedTop, bottom = floatingNavBarReservedHeight())
            ) {
                item(key = "header") {
                    Header(
                        state = state,
                        onPickFiles = onPickFiles,
                        onCancelAll = onCancelAll,
                        onClearFinished = onClearFinished
                    )
                }
                state.pickerError?.let { error ->
                    item(key = "picker-error") {
                        UploadErrorBanner(message = error, onDismiss = onDismissPickerError)
                    }
                }
                state.lastBatch?.let { batch ->
                    item(key = "batch") {
                        BatchSummaryCard(
                            count = batch.size,
                            isBusy = state.isBulkMutating,
                            onView = onViewBatch,
                            onAddToAlbum = onAddBatchToAlbum,
                            onDismiss = onDismissBatch
                        )
                    }
                }
                items(state.items, key = { it.id }) { item ->
                    UploadRow(
                        item = item,
                        onRetry = { onRetry(item.id) },
                        onRemove = { onRemove(item.id) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    )
                }
            }
        }
        SubscreenFloatingChrome(
            title = title,
            onBack = onBack,
            scroll = SubscreenScroll(
                firstVisibleItemIndex = { listState.firstVisibleItemIndex },
                firstVisibleItemScrollOffset = { listState.firstVisibleItemScrollOffset },
                isScrollInProgress = { listState.isScrollInProgress },
                scrollToTopMinIndex = 6,
                onScrollToTop = { listState.animateScrollToItem(0) }
            ),
            hazeState = hazeState,
            onChromeVisibleChange = onChromeVisibleChange
        )
    }
}

@Composable
private fun Header(
    state: UploadUiState,
    onPickFiles: () -> Unit,
    onCancelAll: () -> Unit,
    onClearFinished: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = onPickFiles) {
                Icon(PhotonneIcons.Add, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(Res.string.upload_action_add))
            }
            if (state.isUploading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(IconSize.md),
                    strokeWidth = 2.dp
                )
            }
            Spacer(Modifier.weight(1f))
            if (state.pendingCount > 0) {
                TextButton(onClick = onCancelAll) {
                    Text(stringResource(Res.string.upload_action_cancel_all))
                }
            }
            if (state.items.size > state.pendingCount) {
                TextButton(onClick = onClearFinished) {
                    Text(stringResource(Res.string.upload_action_clear_finished))
                }
            }
        }
        Text(
            stringResource(
                Res.string.upload_summary,
                state.doneCount,
                state.skippedCount,
                state.failedCount,
                state.pendingCount
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    HorizontalDivider()
}

/**
 * Resumen al terminar una tanda: lo subido ya está en el servidor y lo normal
 * es querer verlo o meterlo en un álbum — antes había que ir a buscarlo al
 * timeline entre todo lo demás.
 */
@Composable
private fun BatchSummaryCard(
    count: Int,
    isBusy: Boolean,
    onView: () -> Unit,
    onAddToAlbum: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
    ) {
        Column(modifier = Modifier.padding(start = Spacing.lg, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = PhotonneColors.success,
                    modifier = Modifier.size(IconSize.md)
                )
                Spacer(Modifier.size(Spacing.sm))
                Text(
                    pluralStringResource(Res.plurals.upload_batch_done, count, count),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_close))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                TextButton(onClick = onView) {
                    Text(stringResource(Res.string.upload_batch_view))
                }
                TextButton(onClick = onAddToAlbum, enabled = !isBusy) {
                    Text(stringResource(Res.string.upload_batch_add_to_album))
                }
            }
        }
    }
}

@Composable
private fun ClickableEmptyState(onPickFiles: () -> Unit) {
    SharedEmptyState(
        icon = Icons.Outlined.AddPhotoAlternate,
        title = stringResource(Res.string.upload_empty_title),
        subtitle = stringResource(Res.string.upload_empty_subtitle),
        modifier = Modifier
            .fillMaxSize()
            .clickable(role = Role.Button, 
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPickFiles
            )
    )
}

@Composable
private fun UploadErrorBanner(message: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error
        )
        Text(
            message,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
        IconButton(onClick = onDismiss) {
            Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_close))
        }
    }
}

@Composable
private fun UploadRow(
    item: UploadItem,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Thumbnail(item)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // PhotoKit only tells the size once the file is read for upload.
            if (item.sizeBytes > 0) {
                Text(
                    humanBytes(item.sizeBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.status == UploadStatus.Uploading) {
                val fraction = uploadFraction(item)
                if (fraction != null) {
                    // How far this file is, in bytes: a big video used to show
                    // the same endless bar for minutes.
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.xs)
                            .height(ProgressHeight.inline)
                    )
                    Text(
                        stringResource(
                            Res.string.upload_item_progress,
                            humanBytes(item.sentBytes),
                            humanBytes(item.sizeBytes)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.xs)
                            .height(ProgressHeight.inline)
                    )
                }
            }
            val failureText = item.failureReason?.let { uploadErrorHint(it) } ?: item.errorMessage
            failureText?.takeIf { item.status == UploadStatus.Failed }?.let { message ->
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        RowAction(item = item, onRetry = onRetry, onRemove = onRemove)
    }
}

@Composable
private fun Thumbnail(item: UploadItem) {
    val isImage = item.mimeType.startsWith("image/", ignoreCase = true)
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val thumbnail = item.content?.thumbnailModel
        if (isImage && thumbnail != null) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (isImage) Icons.Outlined.Image else Icons.Outlined.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(IconSize.lg)
            )
        }
        when (item.status) {
            UploadStatus.Done -> ThumbStatusOverlay(
                Icons.Filled.CheckCircle,
                PhotonneColors.success
            )
            UploadStatus.Skipped -> ThumbStatusOverlay(
                Icons.Filled.CheckCircle,
                PhotonneColors.onScrimMuted
            )
            UploadStatus.Failed -> ThumbStatusOverlay(
                Icons.Filled.ErrorOutline,
                MaterialTheme.colorScheme.error
            )
            UploadStatus.Cancelled -> ThumbStatusOverlay(
                Icons.Filled.ErrorOutline,
                PhotonneColors.onScrimMuted
            )
            else -> Unit
        }
    }
}

@Composable
private fun BoxScope.ThumbStatusOverlay(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(PhotonneColors.scrimLight),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(IconSize.lg)
        )
    }
}

@Composable
private fun RowAction(
    item: UploadItem,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    when (item.status) {
        UploadStatus.Uploading -> CircularProgressIndicator(
            modifier = Modifier.size(IconSize.md),
            strokeWidth = 2.dp
        )
        UploadStatus.Queued -> IconButton(onClick = onRemove) {
            Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_remove))
        }
        UploadStatus.Failed, UploadStatus.Cancelled -> Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onRetry) {
                Icon(PhotonneIcons.Refresh, contentDescription = stringResource(Res.string.action_retry))
            }
            IconButton(onClick = onRemove) {
                Icon(PhotonneIcons.Close, contentDescription = stringResource(Res.string.action_remove))
            }
        }
        UploadStatus.Done, UploadStatus.Skipped -> Unit
    }
}

/** The share of [item] already sent, or null while unknown (no size or nothing sent yet). */
internal fun uploadFraction(item: UploadItem): Float? =
    if (item.sizeBytes > 0 && item.sentBytes > 0) (item.sentBytes.toFloat() / item.sizeBytes).coerceIn(0f, 1f)
    else null
