package com.photonne.app.ui.album

import androidx.compose.ui.semantics.Role
import com.photonne.app.resources.album_empty_subtitle_pick
import com.photonne.app.resources.album_action_add_photos
import com.photonne.app.resources.album_add_photos_confirm
import com.photonne.app.resources.album_add_photos_title
import com.photonne.app.resources.album_hero_rules_edit
import com.photonne.app.resources.album_hero_rules
import com.photonne.app.resources.album_action_convert_manual
import com.photonne.app.resources.album_convert_manual_action
import com.photonne.app.resources.album_convert_manual_message
import com.photonne.app.resources.album_convert_manual_title
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.photonne.app.data.api.rememberApiBaseUrl
import com.photonne.app.data.models.AlbumSummary
import com.photonne.app.resources.action_back
import com.photonne.app.ui.error.FullScreenError
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_close
import com.photonne.app.resources.action_delete
import com.photonne.app.resources.action_edit
import com.photonne.app.resources.action_leave
import com.photonne.app.resources.action_share
import com.photonne.app.resources.album_action_album_actions
import com.photonne.app.resources.album_action_removed_recent
import com.photonne.app.resources.album_action_members
import com.photonne.app.resources.summaries_action_album
import com.photonne.app.resources.album_action_pin
import com.photonne.app.resources.album_action_unpin
import com.photonne.app.resources.album_action_sort
import com.photonne.app.resources.album_empty_subtitle
import com.photonne.app.resources.album_empty_title
import com.photonne.app.resources.album_hero_photos
import com.photonne.app.resources.album_hero_shared
import com.photonne.app.ui.grid.AlbumGridScrubber
import com.photonne.app.ui.grid.AssetGrid
import com.photonne.app.ui.grid.rememberAssetGridSelectionGestures
import com.photonne.app.ui.grid.formatLocalizedMonth
import com.photonne.app.ui.main.FloatingDatePill
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.grid.buildAssetYearMarkers
import com.photonne.app.ui.main.ScrollToTopPill
import com.photonne.app.ui.main.subscreenChromeReservedTop
import com.photonne.app.ui.timeline.captureLocalDate
import com.photonne.app.ui.main.ImmersiveChromeEffect
import com.photonne.app.ui.theme.AssetGridSkeleton
import com.photonne.app.ui.theme.EmptyState
import com.photonne.app.ui.theme.IconSize
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PhotonneRefreshableScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.main.HeaderChromePill
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.ui.theme.Spacing
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumDetailScreen(
    album: AlbumSummary,
    onItemClick: (Int) -> Unit,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onManageMembers: () -> Unit,
    onLeave: () -> Unit,
    viewModel: AlbumDetailViewModel,
    /** Opens the rule editor of a smart album the user owns; null hides the "Reglas" chip. */
    onEditRules: (() -> Unit)? = null,
    /** Freezes the smart album into a manual one; null hides the menu entry. */
    onConvertToManual: (() -> Unit)? = null,
    /** Photos were added from here: the album list's count and cover are stale. */
    onAlbumContentsChanged: () -> Unit = {},
    /**
     * Immersive bottom nav: while true the photo grid drives the hide-on-scroll
     * chrome (reported via [onChromeVisibleChange]) and reserves the nav's height
     * at its scroll end so it draws edge-to-edge behind the bar, like Fotos.
     */
    immersive: Boolean = false,
    onChromeVisibleChange: (Boolean) -> Unit = {}
) {
    val apiBaseUrl = rememberApiBaseUrl()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    // Vídeo resumen del álbum: el mismo diálogo que el del año.
    var summarising by rememberSaveable { mutableStateOf(false) }
    if (summarising) {
        com.photonne.app.ui.summaries.VideoSummaryDialog(
            album = com.photonne.app.ui.summaries.SummarySource.Album(album.id, album.name),
            onDismiss = { summarising = false }
        )
    }
    // Fuente de blur de TODO el cromo del álbum (barra superior, scrubber, botón
    // de subir). Su fuente es SOLO la rejilla, así que las cápsulas quedan como
    // HERMANAS de ella y no descendientes — la regla de Haze.
    val albumHazeState = remember { HazeState() }
    val gestures = rememberAssetGridSelectionGestures(viewModel::applySelection)
    // Fijar es personal y vale para cualquier álbum que veo; el estado vive en
    // la lista de álbumes, que es la que reordena.
    val isPinned = rememberAlbumPinned(album.id, fallback = album.isPinned)
    val togglePin = rememberAlbumPinToggle()
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    // "Quitadas recientemente": solo quien puede quitar (y no en un álbum
    // inteligente, donde manda la regla).
    val canReviewRemoved = !album.isSmart && (album.canWrite || album.isOwner)
    var reviewingRemoved by rememberSaveable { mutableStateOf(false) }
    var confirmingConvert by rememberSaveable { mutableStateOf(false) }
    // "Añadir fotos": en un álbum normal que puedo editar (en uno inteligente manda la regla).
    val canAddPhotos = !album.isSmart && (album.canWrite || album.isOwner)
    var pickingPhotos by rememberSaveable { mutableStateOf(false) }
    if (pickingPhotos) {
        LibraryPicker(
            title = stringResource(Res.string.album_add_photos_title, heroTitleFor(state, album)),
            confirmLabel = { count -> pluralStringResource(Res.plurals.album_add_photos_confirm, count, count) },
            onDismiss = { pickingPhotos = false },
            onConfirm = { ids ->
                viewModel.addFromLibrary(ids).also { added -> if (added) onAlbumContentsChanged() }
            }
        )
    }
    if (confirmingConvert && onConvertToManual != null) {
        val count = if (state.albumId == album.id && !state.isLoading) state.items.size else album.assetCount
        com.photonne.app.ui.library.ConfirmActionDialog(
            title = stringResource(Res.string.album_convert_manual_title),
            message = pluralStringResource(Res.plurals.album_convert_manual_message, count, count),
            confirmLabel = stringResource(Res.string.album_convert_manual_action),
            isDestructive = false,
            isSubmitting = false,
            onDismiss = { confirmingConvert = false },
            onConfirm = {
                confirmingConvert = false
                onConvertToManual()
            }
        )
    }
    val albumsViewModel: AlbumsViewModel = koinViewModel()
    var isScrubbing by remember { mutableStateOf(false) }
    // La misma barra se acopla arriba (sobre la portada del hero) y flota como
    // cápsula al bajar, y se esconde/vuelve con el scroll igual que en Fotos.
    val chromeVisible = if (immersive) {
        ImmersiveChromeEffect(
            firstVisibleItemIndex = { gridState.firstVisibleItemIndex },
            firstVisibleItemScrollOffset = { gridState.firstVisibleItemScrollOffset },
            isScrollInProgress = { gridState.isScrollInProgress },
            onChromeVisibleChange = onChromeVisibleChange
        )
    } else {
        // Con una selección activa manda la cápsula AssetSelectionTopBar del
        // Scaffold y esta barra no se dibuja; fuera de inmersivo no hay nada que
        // ocultar.
        true
    }
    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeVisible) 1f else 0f,
        animationSpec = tween(durationMillis = com.photonne.app.ui.theme.MotionDurations.CHROME_MS),
        label = "albumChromeAlpha"
    )
    val atTop by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        }
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Lo que ocupa la barra arriba: status bar + un alto de app-bar estándar. La
    // rejilla NO lo reserva (la portada del hero sube a sangre por debajo, y la
    // barra se apoya encima), pero el scrubber sí arranca por debajo para no
    // montarse sobre la cápsula de acciones. Misma medida que las subpantallas
    // flotantes, así que sale del helper compartido en vez de re-derivar el +64.
    val reservedTop = subscreenChromeReservedTop()
    // Con una selección activa la nav flotante deja su sitio a la cápsula de
    // acciones, que mide lo mismo: la rejilla sigue a sangre por debajo y sigue
    // reservando el mismo hueco, aunque `immersive` ya esté apagado (la barra no
    // se esconde al hacer scroll mientras haya algo seleccionado).
    val gridContentPadding = if (immersive || state.isSelectionActive) {
        PaddingValues(bottom = floatingNavBarReservedHeight())
    } else PaddingValues(0.dp)

    LaunchedEffect(album.id) { viewModel.open(album.id, album.name, album.description) }

    // The view model outlives the screen and open() runs in an effect, so the
    // first frames (the enter transition) still hold the previous album: until
    // it switches, everything comes from [album] and the grid is a skeleton.
    val isCurrentAlbum = state.albumId == album.id
    val heroTitle = state.albumName?.takeIf { isCurrentAlbum } ?: album.name
    val heroDescription = if (isCurrentAlbum) state.albumDescription ?: album.description else album.description
    // While items load, use the cached count from the AlbumSummary so the
    // hero doesn't flash "0 fotos"; once loaded, the live list is the source
    // of truth (so removing everything correctly reads 0).
    val heroAssetCount = if (isCurrentAlbum && !state.isLoading) {
        state.items.size
    } else {
        album.assetCount
    }

    val hero: @Composable () -> Unit = {
        Column {
            AlbumHero(
                title = heroTitle,
                description = heroDescription,
                assetCount = heroAssetCount,
                createdAt = album.createdAt,
                isShared = album.isShared,
                coverUrl = album.coverThumbnailUrl?.let { resolveAlbumCover(it, apiBaseUrl) },
                onEditRules = onEditRules
            )
        }
    }

    PhotonneRefreshableScreen(
        indicatorTopPadding = reservedTop,
        isRefreshing = state.isLoading && state.items.isNotEmpty(),
        onRefresh = viewModel::refresh
    ) {
      // El cromo superior envuelve TODAS las ramas: el hero también se pinta
      // mientras carga / si falla / si el álbum está vacío, y sin esto esas
      // pantallas se quedarían sin botón de volver.
      Box(modifier = Modifier.fillMaxSize()) {
        when {
            !isCurrentAlbum || (state.isLoading && state.items.isEmpty()) ->
                Column(modifier = Modifier.fillMaxSize()) {
                    hero()
                    // Mismo esqueleto que el detalle de carpeta: la rejilla se
                    // anuncia con su forma en vez de un spinner centrado.
                    AssetGridSkeleton(modifier = Modifier.fillMaxSize())
                }
            state.error?.userMessage != null && state.items.isEmpty() ->
                Column(modifier = Modifier.fillMaxSize()) {
                    hero()
                    FullScreenError(error = state.error, onRetry = viewModel::refresh)
                }
            state.items.isEmpty() ->
                Column(modifier = Modifier.fillMaxSize()) {
                    hero()
                    EmptyState(
                        icon = PhotonneIcons.Album,
                        title = stringResource(Res.string.album_empty_title),
                        subtitle = stringResource(
                            if (canAddPhotos) Res.string.album_empty_subtitle_pick else Res.string.album_empty_subtitle
                        ),
                        actionLabel = if (canAddPhotos) stringResource(Res.string.album_action_add_photos) else null,
                        onAction = if (canAddPhotos) { { pickingPhotos = true } } else null
                    )
                }
            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    // Solid backdrop: the grid's 2dp inter-cell gaps are
                    // transparent and the detail draws over the albums list, so
                    // without this the previous screen bleeds through the lines.
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                val displayItems = state.displayItems
                AssetGrid(
                    items = displayItems,
                    baseUrl = apiBaseUrl,
                    gridState = gridState,
                    contentPadding = gridContentPadding,
                    onItemClick = { index ->
                        if (state.isSelectionActive) {
                            displayItems.getOrNull(index)?.let { viewModel.toggleSelection(it.id) }
                        } else {
                            onItemClick(index)
                        }
                    },
                    onItemLongClick = { index ->
                        displayItems.getOrNull(index)?.let { viewModel.toggleSelection(it.id) }
                    },
                    selectedIds = state.selection,
                    dragSelect = gestures.dragSelect,
                    modifier = Modifier.fillMaxWidth().hazeSource(albumHazeState),
                    header = hero
                )
                // Carril de años cuando el orden ACTUAL del álbum resulta ser
                // cronológico (lo detecta buildAssetYearMarkers por monotonía),
                // sea "orden de álbum" o "por fecha"; barajado → sin carril.
                val albumYearMarkers = remember(displayItems) {
                    buildAssetYearMarkers(displayItems)
                }
                AlbumGridScrubber(
                    gridState = gridState,
                    cellCount = displayItems.size,
                    headerCount = 1,
                    yearMarkers = albumYearMarkers,
                    hazeState = albumHazeState,
                    // Always surface the capture month of the topmost photo so the
                    // user can see "which date am I in" — the whole point of the
                    // scrubber. In album/custom order it isn't strictly monotonic,
                    // but it still answers the question and is discoverable without
                    // first opening the sort sheet.
                    labelForCellIndex = { i ->
                        displayItems.getOrNull(i)?.fileCreatedAt
                            ?.captureLocalDate()?.let(::formatLocalizedMonth)
                    },
                    onDraggingChange = { dragging -> isScrubbing = dragging },
                    // Arranca la pista por debajo del cromo superior (status bar +
                    // cápsula de acciones), que se ceñe a la esquina superior
                    // derecha: si no, la asa sube por detrás de la cápsula y se
                    // solapan.
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = reservedTop + Spacing.sm)
                        .padding(bottom = gridContentPadding.calculateBottomPadding())
                )

                // Abajo al centro, para no chocar con el asa del scrubber que
                // baja pegada al borde derecho.
                ScrollToTopPill(
                    firstVisibleItemIndex = { gridState.firstVisibleItemIndex },
                    isScrollInProgress = { gridState.isScrollInProgress },
                    minIndex = SCROLL_TO_TOP_MIN_CELL,
                    onScrollToTop = {
                        if (gridState.firstVisibleItemIndex > SCROLL_TO_TOP_SNAP_CELL) {
                            gridState.scrollToItem(SCROLL_TO_TOP_SNAP_CELL)
                        }
                        gridState.animateScrollToItem(0)
                    },
                    suppressed = isScrubbing || state.isSelectionActive,
                    hazeState = albumHazeState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = gridContentPadding.calculateBottomPadding() + 8.dp)
                )

                // Mes de la foto de arriba, flotando centrado arriba en scroll
                // normal; al arrastrar el scrubber la fecha vuelve al mango.
                val topDateLabel by remember(displayItems) {
                    derivedStateOf {
                        displayItems.getOrNull(
                            (gridState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                        )?.fileCreatedAt?.captureLocalDate()?.let(::formatLocalizedMonth).orEmpty()
                    }
                }
                FloatingDatePill(
                    label = topDateLabel,
                    isScrollInProgress = { gridState.isScrollInProgress },
                    suppressed = isScrubbing || state.isSelectionActive,
                    hazeState = albumHazeState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = reservedTop + Spacing.sm)
                )
            }
        }

        // Cromo superior (se salta entero durante la selección, donde manda la
        // cápsula AssetSelectionTopBar vía el slot del Scaffold, en su sitio).
        if (!state.isSelectionActive) {
            // Scrim permanente de la status bar, para que el reloj y los
            // indicadores del móvil sigan legibles sobre las fotos una vez la
            // portada del hero se ha ido hacia arriba.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 16.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(PhotonneColors.scrimStatusBar, Color.Transparent)
                        )
                    )
            )
            if (chromeAlpha > 0.01f) {
                // Saltada cuando está fundida a cero: si no, se comería toques
                // destinados a las fotos de debajo.
                AlbumDetailTopBar(
                    atTop = atTop,
                    canEdit = album.canWrite || album.isOwner,
                    // El servidor deja borrar a quien tenga CanDelete, no solo
                    // al dueño.
                    canDelete = album.isOwner || album.canDelete,
                    canShare = album.canWrite || album.isOwner,
                    canManageMembers = album.isOwner || album.canManagePermissions,
                    canLeave = !album.isOwner,
                    isPinned = isPinned,
                    onTogglePin = { togglePin(album.id) },
                    onBack = onBack,
                    onSort = { showSortSheet = true },
                    onShare = onShare,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onManageMembers = onManageMembers,
                    onLeave = onLeave,
                    onVideoSummary = { summarising = true },
                    onConvertToManual = onConvertToManual?.let { { confirmingConvert = true } },
                    onAddPhotos = if (canAddPhotos) { { pickingPhotos = true } } else null,
                    onReviewRemoved = if (canReviewRemoved) {
                        { reviewingRemoved = true }
                    } else null,
                    hazeState = albumHazeState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer { alpha = chromeAlpha }
                )
            }
        }
      }
    }

    if (reviewingRemoved) {
        RemovedPhotosSheet(
            viewModel = viewModel,
            onDismiss = { reviewingRemoved = false },
            onRestored = { count -> albumsViewModel.applyAssetsAdded(album.id, count) }
        )
    }

    if (showSortSheet) {
        AlbumDetailSortSheet(
            sort = state.sort,
            direction = state.direction,
            onDismiss = { showSortSheet = false },
            onSortChange = viewModel::setSort,
            onDirectionChange = viewModel::setDirection
        )
    }
}

/**
 * Top chrome for an open album, mirroring the timeline's: at the very top it
 * rides bare over the hero's darkened cover, and once the grid is scrolled it
 * dissolves into frosted capsules hugging the top corners, so the photos read
 * through them. The caller supplies [atTop] and fades the whole thing via a
 * `graphicsLayer { alpha }`.
 *
 * Two capsules rather than the timeline's one: the album needs a back button on
 * the leading side, where the timeline has its wordmark. The icons are rendered
 * once and never move between the two states — only the backdrop behind them
 * crossfades, and their tint follows it.
 */
@Composable
private fun AlbumDetailTopBar(
    atTop: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    canShare: Boolean,
    canManageMembers: Boolean,
    canLeave: Boolean,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onBack: () -> Unit,
    onSort: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onManageMembers: () -> Unit,
    onLeave: () -> Unit,
    onVideoSummary: () -> Unit,
    /** Null → sin "Convertir en álbum normal" en el menú. */
    onConvertToManual: (() -> Unit)? = null,
    /** Null → sin "Añadir fotos" en el menú. */
    onAddPhotos: (() -> Unit)? = null,
    /** Null → sin "Quitadas recientemente" en el menú. */
    onReviewRemoved: (() -> Unit)? = null,
    /**
     * Fuente de blur de las cápsulas, pasada explícitamente (es la rejilla que
     * scrollea por detrás). Sin ella las cápsulas caen al gris de reserva.
     */
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val dockedFraction by animateFloatAsState(
        targetValue = if (atTop) 1f else 0f,
        animationSpec = tween(durationMillis = com.photonne.app.ui.theme.MotionDurations.CHROME_MS),
        label = "albumTopBarDocked"
    )
    // Acoplados sobre la portada oscurecida los iconos van en blanco; con el
    // cristal esmerilado detrás toman el color de contenido del cromo (casi
    // blanco en oscuro, casi negro en claro, que es lo legible sobre el gris).
    val iconTint = lerp(MaterialTheme.colorScheme.onSurface, PhotonneColors.onScrim, dockedFraction)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = Spacing.sm, start = Spacing.sm, end = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        HeaderChromePill(dockedFraction = dockedFraction, hazeState = hazeState) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = PhotonneIcons.Back,
                    contentDescription = stringResource(Res.string.action_back),
                    tint = iconTint
                )
            }
        }
        HeaderChromePill(dockedFraction = dockedFraction, hazeState = hazeState) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSort) {
                    Icon(
                        imageVector = PhotonneIcons.Sort,
                        contentDescription = stringResource(Res.string.album_action_sort),
                        tint = iconTint
                    )
                }
                if (canShare) {
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = PhotonneIcons.Share,
                            contentDescription = stringResource(Res.string.action_share),
                            tint = iconTint
                        )
                    }
                }
                // Siempre hay menú: Fijar vale para cualquier álbum que veo.
                AlbumActionsOverflowMenu(
                    isPinned = isPinned,
                    onTogglePin = onTogglePin,
                    canEdit = canEdit,
                    canDelete = canDelete,
                    canManageMembers = canManageMembers,
                    canLeave = canLeave,
                    tint = iconTint,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onManageMembers = onManageMembers,
                    onLeave = onLeave,
                    onVideoSummary = onVideoSummary,
                    onConvertToManual = onConvertToManual,
                    onAddPhotos = onAddPhotos,
                    onReviewRemoved = onReviewRemoved
                )
            }
        }
    }
}

/**
 * Edge-to-edge album cover hero: a darkened, blurred cover carrying the title,
 * count and date. Mirrors the PWA mobile layout (cover background → gradient →
 * title + count + date → description). The back/sort/overflow controls are NOT
 * here — they float above it in [AlbumDetailTopBar], which outlives the hero's
 * trip up the scroll.
 */
@Composable
private fun AlbumHero(
    title: String,
    description: String?,
    assetCount: Int,
    createdAt: Instant,
    isShared: Boolean,
    coverUrl: String?,
    onEditRules: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp)
            .background(MaterialTheme.colorScheme.primary)
    ) {
        if (coverUrl != null) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(8.dp)
            )
        }

        // Darkening gradient so the white title stays readable on any cover
        // (and, at rest, the docked chrome's white icons with it).
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PhotonneColors.scrimLight,
                            PhotonneColors.scrimHeavy
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PhotonneColors.onScrim,
                    fontWeight = FontWeight.Bold
                )
                if (isShared) {
                    Spacer(Modifier.width(Spacing.sm))
                    Icon(
                        imageVector = PhotonneIcons.Members,
                        contentDescription = stringResource(Res.string.album_hero_shared),
                        tint = PhotonneColors.onScrimMuted,
                        modifier = Modifier.size(IconSize.md)
                    )
                }
            }

            Spacer(Modifier.size(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroMetaItem(
                    icon = {
                        Icon(
                            imageVector = PhotonneIcons.Photos,
                            contentDescription = null,
                            tint = PhotonneColors.onScrimMuted,
                            modifier = Modifier.size(IconSize.sm)
                        )
                    },
                    text = pluralStringResource(
                        Res.plurals.album_hero_photos,
                        assetCount,
                        assetCount
                    )
                )
                HeroMetaItem(
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = PhotonneColors.onScrimMuted,
                            modifier = Modifier.size(IconSize.sm)
                        )
                    },
                    text = formatLocalizedMonth(
                        createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date
                    )
                )
            }

            if (!description.isNullOrBlank()) {
                Spacer(Modifier.size(12.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PhotonneColors.onScrimMuted
                )
            }

            // Las reglas viven detrás de este chip: abre el editor del álbum inteligente.
            if (onEditRules != null) {
                Spacer(Modifier.size(12.dp))
                val rulesLabel = stringResource(Res.string.album_hero_rules_edit)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    modifier = Modifier
                        .clip(com.photonne.app.ui.theme.PillShape)
                        .background(PhotonneColors.scrimMedium)
                        .clickable(role = Role.Button, onClickLabel = rulesLabel, onClick = onEditRules)
                        .padding(horizontal = Spacing.md, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = PhotonneColors.onScrim,
                        modifier = Modifier.size(IconSize.sm)
                    )
                    Text(
                        text = stringResource(Res.string.album_hero_rules),
                        style = MaterialTheme.typography.labelLarge,
                        color = PhotonneColors.onScrim
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetaItem(icon: @Composable () -> Unit, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = PhotonneColors.onScrimMuted
        )
    }
}

@Composable
private fun AlbumActionsOverflowMenu(
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    canEdit: Boolean,
    canDelete: Boolean,
    canManageMembers: Boolean,
    canLeave: Boolean,
    tint: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onManageMembers: () -> Unit,
    onLeave: () -> Unit,
    onVideoSummary: () -> Unit,
    onConvertToManual: (() -> Unit)? = null,
    onAddPhotos: (() -> Unit)? = null,
    onReviewRemoved: (() -> Unit)? = null
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(
                imageVector = PhotonneIcons.More,
                contentDescription = stringResource(Res.string.album_action_album_actions),
                tint = tint
            )
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false }
        ) {
            // Primero, como en la cápsula de selección: es la acción más ligera.
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (isPinned) Res.string.album_action_unpin else Res.string.album_action_pin
                        )
                    )
                },
                leadingIcon = {
                    Icon(
                        if (isPinned) PhotonneIcons.PinActive else PhotonneIcons.Pin,
                        contentDescription = null
                    )
                },
                onClick = { menuOpen = false; onTogglePin() }
            )
            if (onAddPhotos != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.album_action_add_photos)) },
                    leadingIcon = { Icon(PhotonneIcons.Add, contentDescription = null) },
                    onClick = { menuOpen = false; onAddPhotos() }
                )
            }
            // Cualquiera que vea el álbum puede pedir su resumen: va a su biblioteca.
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.summaries_action_album)) },
                leadingIcon = { Icon(PhotonneIcons.VideoSummary, contentDescription = null) },
                onClick = { menuOpen = false; onVideoSummary() }
            )
            if (canEdit) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_edit)) },
                    leadingIcon = { Icon(PhotonneIcons.Edit, contentDescription = null) },
                    onClick = { menuOpen = false; onEdit() }
                )
            }
            if (onConvertToManual != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.album_action_convert_manual)) },
                    leadingIcon = { Icon(PhotonneIcons.Album, contentDescription = null) },
                    onClick = { menuOpen = false; onConvertToManual() }
                )
            }
            if (onReviewRemoved != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.album_action_removed_recent)) },
                    leadingIcon = { Icon(PhotonneIcons.RecentlyRemoved, contentDescription = null) },
                    onClick = { menuOpen = false; onReviewRemoved() }
                )
            }
            if (canManageMembers) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.album_action_members)) },
                    leadingIcon = {
                        Icon(PhotonneIcons.Members, contentDescription = null)
                    },
                    onClick = { menuOpen = false; onManageMembers() }
                )
            }
            if (canLeave) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_leave)) },
                    leadingIcon = {
                        Icon(PhotonneIcons.Logout, contentDescription = null)
                    },
                    onClick = { menuOpen = false; onLeave() }
                )
            }
            if (canDelete) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(Res.string.action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            PhotonneIcons.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = { menuOpen = false; onDelete() }
                )
            }
        }
    }
}

/**
 * Cells scrolled past before the back-to-top pill can appear. The album grid
 * indexes CELLS (the timeline's list indexes rows), so this counts ~3 rows at
 * the usual 3-4 adaptive columns, plus the hero at index 0.
 */
private const val SCROLL_TO_TOP_MIN_CELL = 12

/** Where the tap teleports to before animating the rest of the way up — the
 * same ~12 rows of composition the timeline is willing to animate through. */
private const val SCROLL_TO_TOP_SNAP_CELL = 48

private fun resolveAlbumCover(coverUrl: String, baseUrl: String): String {
    if (coverUrl.startsWith("http://", ignoreCase = true) ||
        coverUrl.startsWith("https://", ignoreCase = true)
    ) {
        return coverUrl
    }
    val sep = if (coverUrl.startsWith("/")) "" else "/"
    return "$baseUrl$sep$coverUrl"
}

/** The album's name as the hero shows it: the live one once this album is the open one. */
private fun heroTitleFor(state: AlbumDetailUiState, album: AlbumSummary): String =
    state.albumName?.takeIf { state.albumId == album.id } ?: album.name
