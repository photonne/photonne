package com.photonne.app.ui.utilities

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.photonne.app.resources.selection_action_trash
import com.photonne.app.ui.main.SubscreenFloatingChrome
import com.photonne.app.ui.main.SubscreenScroll
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.main.subscreenChromeReservedTop
import com.photonne.app.ui.theme.IconSize
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.photonne.app.data.models.TimelineItem
import com.photonne.app.resources.Res
import com.photonne.app.resources.selection_deleted_permanently_done
import com.photonne.app.resources.trash_disabled_delete_confirm
import com.photonne.app.resources.trash_disabled_delete_message
import com.photonne.app.resources.trash_disabled_delete_title
import com.photonne.app.resources.action_undo
import com.photonne.app.resources.selection_trash_done
import com.photonne.app.resources.utilities_duplicates_action_auto_select
import com.photonne.app.resources.utilities_duplicates_action_clear
import com.photonne.app.resources.utilities_duplicates_confirm_message
import com.photonne.app.resources.utilities_duplicates_confirm_title
import com.photonne.app.resources.utilities_duplicates_empty
import com.photonne.app.resources.utilities_duplicates_group_assets
import com.photonne.app.resources.utilities_duplicates_favorite
import com.photonne.app.resources.utilities_duplicates_keep_one
import com.photonne.app.resources.utilities_duplicates_keep_only
import com.photonne.app.resources.utilities_duplicates_open_detail
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.photonne.app.resources.utilities_duplicates_summary
import com.photonne.app.ui.error.FullScreenError
import com.photonne.app.ui.library.ConfirmActionDialog
import com.photonne.app.ui.main.LocalSnackbarController
import com.photonne.app.ui.theme.EmptyState
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PhotonneRefreshableScreen
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.format.humanBytes
import com.photonne.app.ui.theme.ListRowsSkeleton
import com.photonne.app.ui.theme.SecondaryActionButton
import com.photonne.app.ui.theme.Spacing

@Composable
fun UtilitiesDuplicatesScreen(
    title: String,
    onBack: () -> Unit,
    viewModel: UtilitiesDuplicatesViewModel,
    baseUrl: String,
    onOpenAsset: (index: Int, items: List<TimelineItem>) -> Unit,
    /** Restaura de la papelera los ids que acaba de borrar el Deshacer. */
    onUndoTrash: (List<String>) -> Unit = {},
    /**
     * Confirmación de borrado abierta. Vive en el host porque el botón que la
     * abre es la cápsula de confirmar, que sustituye a la nav (como las barras
     * de selección) y la pinta el host en su hueco.
     */
    confirmOpen: Boolean = false,
    onConfirmOpenChange: (Boolean) -> Unit = {},
    onChromeVisibleChange: (Boolean) -> Unit = {}
) {
    val reservedTop = subscreenChromeReservedTop()
    val hazeState = remember { HazeState() }
    val listState = rememberLazyListState()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.ensureLoaded() }
    var confirmError by remember { mutableStateOf<String?>(null) }
    val snackbar = LocalSnackbarController.current
    val undoLabel = stringResource(Res.string.action_undo)
    val keepOneMessage = stringResource(Res.string.utilities_duplicates_keep_one)
    val trashDoneMessage = pluralStringResource(
        Res.plurals.selection_trash_done,
        state.totalSelectedCount,
        state.totalSelectedCount
    )

    Box(modifier = Modifier.fillMaxSize()) {
        PhotonneRefreshableScreen(
            indicatorTopPadding = reservedTop,
            isRefreshing = state.isLoading && state.groups.isNotEmpty(),
            onRefresh = viewModel::refresh
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading && state.groups.isEmpty() ->
                    ListRowsSkeleton(contentPadding = PaddingValues(top = reservedTop), thumbnailSize = 72.dp)
                state.error != null && state.groups.isEmpty() ->
                    // Bajo el cromo flotante — antes un fallo de carga caía en
                    // la rama vacía y decía "no hay duplicados".
                    FullScreenError(
                        error = state.error,
                        onRetry = viewModel::refresh,
                        modifier = Modifier.padding(top = reservedTop)
                    )
                state.groups.isEmpty() ->
                    EmptyState(
                        icon = PhotonneIcons.Copy,
                        title = stringResource(Res.string.utilities_duplicates_empty)
                    )
                else ->
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp + reservedTop,
                            bottom = floatingNavBarReservedHeight()
                        ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxSize().hazeSource(hazeState)
                    ) {
                        item("summary") {
                            // Neutra como las tarjetas de grupo: primaryContainer
                            // es "algo está en marcha" en el resto de la app.
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(Spacing.lg)) {
                                    Text(
                                        stringResource(
                                            Res.string.utilities_duplicates_summary,
                                            state.groups.size,
                                            humanBytes(state.totalWastedBytes)
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(Spacing.md))
                                    // Apilados: a medio ancho la etiqueta larga se
                                    // partía en varias líneas en móvil.
                                    SecondaryActionButton(
                                        label = stringResource(Res.string.utilities_duplicates_action_auto_select),
                                        onClick = viewModel::autoSelectKeepingBest,
                                        enabled = !state.isDeleting
                                    )
                                    if (state.totalSelectedCount > 0) {
                                        TextButton(
                                            onClick = viewModel::clearSelection,
                                            enabled = !state.isDeleting,
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(stringResource(Res.string.utilities_duplicates_action_clear))
                                        }
                                    }
                                }
                            }
                        }

                        items(state.groups, key = { it.group.hash }) { view ->
                            DuplicateGroupCard(
                                view = view,
                                baseUrl = baseUrl,
                                onToggle = { assetId ->
                                    if (!viewModel.toggleAsset(view.group.hash, assetId)) {
                                        snackbar?.show(keepOneMessage)
                                    }
                                },
                                onKeepOnly = { assetId -> viewModel.keepOnly(view.group.hash, assetId) },
                                onOpenAsset = { index ->
                                    onOpenAsset(index, view.group.assets)
                                }
                            )
                        }
                    }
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
                scrollToTopMinIndex = 4,
                onScrollToTop = { listState.animateScrollToItem(0) }
            ),
            hazeState = hazeState,
            onChromeVisibleChange = onChromeVisibleChange
        )
    }

    // Papelera apagada en el servidor ⇒ borrado definitivo, sin Deshacer.
    val trashEnabled = com.photonne.app.ui.actions.rememberServerTrashEnabled()
    val deletedDoneMessage = pluralStringResource(
        Res.plurals.selection_deleted_permanently_done,
        state.totalSelectedCount,
        state.totalSelectedCount
    )
    if (confirmOpen) {
        ConfirmActionDialog(
            title = stringResource(
                if (trashEnabled) Res.string.utilities_duplicates_confirm_title
                else Res.string.trash_disabled_delete_title
            ),
            message = pluralStringResource(
                if (trashEnabled) Res.plurals.utilities_duplicates_confirm_message
                else Res.plurals.trash_disabled_delete_message,
                state.totalSelectedCount,
                state.totalSelectedCount
            ),
            confirmLabel = stringResource(
                if (trashEnabled) Res.string.selection_action_trash
                else Res.string.trash_disabled_delete_confirm
            ),
            isDestructive = true,
            isSubmitting = state.isDeleting,
            errorMessage = confirmError,
            onDismiss = {
                onConfirmOpenChange(false)
                confirmError = null
            },
            onConfirm = {
                confirmError = null
                viewModel.deleteSelected { deleted, error ->
                    if (error != null) {
                        // El diálogo sigue abierto con el error, listo para
                        // reintentar sin volver a montar la selección.
                        confirmError = error.userMessage
                    } else {
                        onConfirmOpenChange(false)
                        if (trashEnabled) {
                            snackbar?.show(trashDoneMessage, undoLabel) {
                                onUndoTrash(deleted)
                            }
                        } else {
                            snackbar?.show(deletedDoneMessage)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun DuplicateGroupCard(
    view: DuplicateGroupView,
    baseUrl: String,
    onToggle: (String) -> Unit,
    onKeepOnly: (String) -> Unit,
    onOpenAsset: (index: Int) -> Unit
) {
    // What every copy's folder shares is muted; what sets each apart stands out.
    val folders = remember(view.group.assets) {
        splitFolders(view.group.assets.map { folderOf(it.fullPath) })
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Spacing.md)) {
            Text(
                stringResource(
                    Res.string.utilities_duplicates_group_assets,
                    view.group.assets.size,
                    humanBytes(view.group.totalSize)
                ),
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(Modifier.height(Spacing.sm))
            // Each copy is rendered as a row inside the group card so
            // the full path is readable on one line of meta — and we
            // avoid nesting a scrollable grid inside the outer
            // LazyColumn.
            view.group.assets.forEachIndexed { index, asset ->
                if (index > 0) Spacer(Modifier.height(Spacing.sm))
                DuplicateAssetRow(
                    asset = asset,
                    folder = folders[index],
                    baseUrl = baseUrl,
                    isSelected = asset.id in view.selectedAssetIds,
                    onToggle = { onToggle(asset.id) },
                    onKeepOnly = { onKeepOnly(asset.id) },
                    onOpen = { onOpenAsset(index) }
                )
            }
        }
    }
}

@Composable
private fun DuplicateAssetRow(
    asset: TimelineItem,
    folder: FolderSplit,
    baseUrl: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onKeepOnly: () -> Unit,
    onOpen: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                } else Color.Transparent,
                shape = MaterialTheme.shapes.small
            )
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else Color.Transparent,
                    shape = MaterialTheme.shapes.extraSmall
                )
        ) {
            if (asset.hasThumbnails) {
                AsyncImage(
                    model = "$baseUrl/api/assets/${asset.id}/thumbnail?size=Small",
                    contentDescription = asset.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (asset.isVideo) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Spacing.xxs)
                        .size(IconSize.sm)
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.xxs)
                        .background(Color.White, shape = CircleShape)
                        .size(IconSize.chip)
                )
            }
        }

        Spacer(Modifier.size(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                asset.fileName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    humanBytes(asset.fileSize),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
                if (asset.isFavorite) {
                    Spacer(Modifier.size(6.dp))
                    Icon(
                        imageVector = PhotonneIcons.FavoriteActive,
                        contentDescription = stringResource(Res.string.utilities_duplicates_favorite),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(IconSize.xs)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = PhotonneIcons.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(IconSize.xs)
                )
                Spacer(Modifier.size(4.dp))
                val onSurface = MaterialTheme.colorScheme.onSurface
                Text(
                    buildAnnotatedString {
                        append(folder.common)
                        if (folder.own.isNotEmpty()) {
                            withStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.SemiBold)) {
                                append(folder.own)
                            }
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            TextButton(
                onClick = onKeepOnly,
                contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = 0.dp)
            ) {
                Text(
                    stringResource(Res.string.utilities_duplicates_keep_only),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        IconButton(onClick = onOpen) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = stringResource(Res.string.utilities_duplicates_open_detail),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
