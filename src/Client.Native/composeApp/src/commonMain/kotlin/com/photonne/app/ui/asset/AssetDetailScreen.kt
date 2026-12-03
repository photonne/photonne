package com.photonne.app.ui.asset

import com.photonne.app.resources.asset_detail_tag_photos
import com.photonne.app.resources.asset_detail_open_folder
import com.photonne.app.resources.asset_detail_place_photos
import com.photonne.app.resources.asset_detail_camera_photos
import com.photonne.app.resources.asset_detail_month_in_timeline
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.TextButton
import androidx.compose.runtime.derivedStateOf
import com.photonne.app.resources.asset_ai_scenes
import com.photonne.app.resources.asset_ai_objects
import com.photonne.app.resources.asset_detail_text_title
import com.photonne.app.resources.asset_detail_text_copy
import com.photonne.app.resources.asset_detail_text_copied
import com.photonne.app.resources.asset_detail_text_more
import com.photonne.app.resources.asset_detail_text_less
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Camera
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Iso
import androidx.compose.material.icons.outlined.ShutterSpeed
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.MotionPhotosOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.photonne.app.resources.action_back
import com.photonne.app.resources.asset_detail_empty
import com.photonne.app.resources.asset_detail_video_unsupported
import com.photonne.app.resources.asset_detail_description
import com.photonne.app.resources.asset_detail_description_placeholder
import com.photonne.app.resources.asset_detail_capture_date
import com.photonne.app.resources.asset_detail_open_info
import com.photonne.app.resources.asset_detail_created
import com.photonne.app.resources.asset_detail_size
import com.photonne.app.resources.asset_detail_iso
import com.photonne.app.resources.asset_detail_aperture
import com.photonne.app.resources.asset_detail_shutter
import com.photonne.app.resources.asset_detail_focal_length
import com.photonne.app.resources.asset_detail_camera
import com.photonne.app.resources.asset_detail_view_faces
import com.photonne.app.resources.asset_detail_folder
import com.photonne.app.resources.asset_detail_same_people
import com.photonne.app.resources.asset_detail_same_day
import com.photonne.app.resources.asset_detail_tag_add
import com.photonne.app.resources.asset_detail_tag_dialog_title
import com.photonne.app.resources.asset_detail_tag_placeholder
import com.photonne.app.resources.asset_detail_tags_label
import com.photonne.app.resources.asset_auto_tag_live_photo
import com.photonne.app.resources.asset_auto_tag_burst
import com.photonne.app.resources.asset_auto_tag_panorama
import com.photonne.app.resources.asset_auto_tag_screenshot
import com.photonne.app.resources.asset_auto_tag_hdr
import com.photonne.app.resources.asset_auto_tag_portrait
import com.photonne.app.resources.asset_auto_tag_motion_part
import com.photonne.app.resources.motion_frames_saved
import com.photonne.app.resources.asset_detail_faces_count
import com.photonne.app.resources.action_cancel
import com.photonne.app.resources.asset_live_badge
import com.photonne.app.resources.asset_live_play
import com.photonne.app.resources.asset_quality_original
import com.photonne.app.resources.asset_quality_preview
import com.photonne.app.ui.format.humanBytes
import com.photonne.app.ui.main.ChromeBaseGrayDark
import com.photonne.app.ui.main.LocalSnackbarController
import com.photonne.app.ui.main.CompactNavBarContentHeight
import com.photonne.app.ui.main.FloatingNavBarBottomMargin
import com.photonne.app.ui.main.FloatingNavBarHorizontalMargin
import com.photonne.app.ui.main.ChromePill
import com.photonne.app.ui.map.MapAttribution
import com.photonne.app.ui.map.MapBackgroundDark
import com.photonne.app.ui.map.MapBackgroundLight
import com.photonne.app.ui.map.cartoTileTemplate
import com.photonne.app.ui.map.MapPinColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.photonne.app.data.api.rememberApiBaseUrl
import com.photonne.app.data.auth.TokenStorage
import com.photonne.app.data.models.AssetDetail
import com.photonne.app.data.models.TimelineItem
import com.photonne.app.data.models.toTimelineItem
import com.photonne.app.ui.image.AssetThumbnailImage
import com.photonne.app.ui.platform.OrientationController
import com.photonne.app.resources.asset_action_details
import com.photonne.app.resources.selection_label_share
import com.photonne.app.resources.selection_action_add_to_album
import com.photonne.app.resources.action_remove
import com.photonne.app.resources.action_edit
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_close
import com.photonne.app.resources.add_to_album_title
import com.photonne.app.resources.asset_action_archive
import com.photonne.app.resources.asset_action_download
import com.photonne.app.resources.asset_action_edit_date
import com.photonne.app.resources.asset_action_edit_description
import com.photonne.app.resources.asset_action_analyze
import com.photonne.app.resources.asset_action_faces
import com.photonne.app.resources.asset_action_more
import com.photonne.app.resources.asset_action_open_in_maps
import com.photonne.app.resources.asset_action_delete_device
import com.photonne.app.resources.asset_action_trash
import com.photonne.app.resources.archive_action_unarchive
import com.photonne.app.resources.asset_purge_message
import com.photonne.app.resources.trash_action_delete_forever
import com.photonne.app.resources.trash_action_restore
import com.photonne.app.resources.trash_disabled_delete_title
import com.photonne.app.resources.asset_action_show_original
import com.photonne.app.resources.asset_action_show_preview
import com.photonne.app.resources.asset_metadata_location
import com.photonne.app.resources.asset_metadata_open_map
import com.photonne.app.resources.map_attribution
import com.photonne.app.resources.map_attribution_osm
import com.photonne.app.resources.slideshow_exit
import com.photonne.app.resources.slideshow_next
import com.photonne.app.resources.slideshow_pause
import com.photonne.app.resources.slideshow_play
import com.photonne.app.resources.action_retry
import com.photonne.app.resources.asset_video_failed
import com.photonne.app.resources.asset_video_mute
import com.photonne.app.resources.asset_video_unmute
import com.photonne.app.resources.slideshow_previous
import com.photonne.app.resources.slideshow_start
import com.photonne.app.ui.theme.IconSize
import com.photonne.app.ui.theme.LocalSharedTransitionScope
import com.photonne.app.ui.theme.ChromeElevation
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PillShape
import com.photonne.app.ui.util.openExternalUrl
import com.photonne.app.ui.util.formatPlaceName
import com.photonne.app.ui.timeline.captureLocalDateTime
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.widthIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.tan
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import com.photonne.app.ui.platform.KeepScreenOn
import com.photonne.app.ui.theme.Spacing
import com.photonne.app.ui.theme.SheetHeader
import androidx.compose.ui.focus.focusRequester
import com.photonne.app.ui.theme.CompactPrimaryButton
import com.photonne.app.ui.theme.CompactSecondaryButton
import com.photonne.app.ui.theme.SheetActions

private const val PAGER_PREFETCH_THRESHOLD = 8
private const val PAGER_DISABLE_THRESHOLD = 1.05f
private val PAGER_PAGE_SPACING = 16.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AssetDetailScreen(
    items: List<TimelineItem>,
    startIndex: Int,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
    /** Hay elementos ANTES del primero (meses más recientes del timeline). */
    hasPrevious: Boolean = false,
    onLoadPrevious: () -> Unit = {},
    onFavoriteChanged: (assetId: String, isFavorite: Boolean) -> Unit,
    onAddToAlbum: (TimelineItem) -> Unit = {},
    onAssetTrashed: (assetId: String) -> Unit = {},
    onAssetArchived: (assetId: String) -> Unit = {},
    /**
     * Where the viewer was opened from. Archive swaps Archive for Unarchive;
     * Trash leaves only Restore and Delete permanently (the asset is not
     * editable or favouritable while in the trash).
     */
    mode: AssetViewerMode = AssetViewerMode.Default,
    onAssetUnarchived: (assetId: String) -> Unit = {},
    onAssetRestored: (assetId: String) -> Unit = {},
    onAssetPurged: (assetId: String) -> Unit = {},
    onOpenFaces: (assetId: String) -> Unit = {},
    /** Toque en una cara con persona asignada (tira del panel de info). */
    onOpenPerson: (personId: String) -> Unit = {},
    /** Toque en una escena / un objeto del panel: búsqueda filtrada por ella. */
    onSearchScene: (label: String) -> Unit = {},
    onSearchObject: (label: String) -> Unit = {},
    /** Tags, camera, place, folder, month and map of the info panel. */
    metadataLinks: ViewerMetadataLinks = ViewerMetadataLinks(),
    /** Bumped by the host when the faces sheet closes, so the inline faces of
     *  the visible asset are re-read (the sheet may have changed them). */
    facesRevision: Int = 0,
    onPageChanged: (assetId: String) -> Unit = {},
    onOpenAsset: (TimelineItem) -> Unit = {},
    onShare: (TimelineItem) -> Unit = {},
    onDownload: (TimelineItem) -> Unit = {},
    /**
     * Moves a DEVICE-LOCAL entry to the system trash (MediaStore trash /
     * Photos "Recently Deleted"). The platform shows its own consent
     * dialog, so the button fires this directly with no in-app confirm.
     * Null hides the action (host without device-library support).
     */
    onDeleteFromDevice: ((TimelineItem) -> Unit)? = null,
    /**
     * Clave de CARTO del servidor: con ella el mapa de la ubicación usa las
     * mismas teselas que la página Mapa, en el tema de la app. Null o vacía →
     * OpenStreetMap (CARTO sin clave devuelve teselas "API KEY REQUIRED").
     */
    mapTileApiKey: String? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val viewModel: AssetDetailViewModel = koinViewModel()
    val apiBaseUrl = rememberApiBaseUrl()
    val tokenStorage: TokenStorage = koinInject()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()

    // Los fallos de acción del visor (favorito, etiqueta, fecha, descripción…)
    // solo se pintaban como una línea roja al fondo del panel de info, que
    // suele estar cerrado, y nunca se limpiaban. Puente único al snackbar.
    val actionSnackbar = LocalSnackbarController.current
    LaunchedEffect(state.error) {
        state.error?.let { error ->
            actionSnackbar?.show(error.userMessage)
            viewModel.clearError()
        }
    }

    // Fuente de blur del cromo del visor. Su fuente es el pager de la foto, así
    // que las barras (superior + acciones + slideshow) son HERMANAS de la foto y
    // la difuminan de verdad. Vive fuera de MainScaffold → estado propio, pasado
    // por parámetro a cada cápsula (no por composition local).
    val viewerHazeState = remember { HazeState() }

    val pagerState = rememberPagerState(initialPage = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) {
        items.size
    }

    val pageKey: ((Int) -> Any)? = remember(items) {
        val unique = items.mapTo(HashSet(items.size)) { it.id }.size == items.size
        if (unique) { page -> items[page].id } else null
    }

    var currentScale by remember { mutableStateOf(1f) }
    val showOriginal = remember { mutableStateMapOf<String, Boolean>() }

    var slideshowActive by remember { mutableStateOf(false) }
    var slideshowPaused by remember { mutableStateOf(false) }
    var slideshowIntervalSec by remember { mutableStateOf(5) }
    // Un pase de fotos no genera toques: sin esto la pantalla se apagaba a
    // mitad (los vídeos ya lo hacían por su cuenta en Android).
    KeepScreenOn(enabled = slideshowActive && !slideshowPaused)
    val coroutineScope = rememberCoroutineScope()

    // Swipe-to-dismiss: vertical drag offset of the whole pager. Driven by an
    // Animatable so a sub-threshold release can spring back smoothly.
    val density = LocalDensity.current
    val dismissOffsetY = remember { Animatable(0f) }

    // Info "continuation" panel (One UI style): a single progress value in
    // [0,1] drives the asset shrinking into a fixed header (portrait) or a
    // left pane (landscape) while the metadata panel fills the rest and
    // scrolls. 0 = full asset, 1 = info fully open. An upward swipe opens it;
    // an at-the-top downward drag inside the metadata closes it (a SEPARATE
    // gesture from the swipe-down-to-dismiss that closes the whole viewer).
    val infoProgress = remember { Animatable(0f) }
    val infoDragPx = with(density) { 320.dp.toPx() }
    // A deliberately slowish settle so the asset (and the video, which can only
    // crop in one binary native step near the end) eases into the 1:1 top
    // position instead of snapping — especially noticeable on a fast flick up.
    val infoSpring = remember {
        tween<Float>(durationMillis = 420, easing = FastOutSlowInEasing)
    }

    // Atrás deshace POR CAPAS en vez de cerrar el visor entero: primero el
    // zoom, luego el panel de info, luego el pase automático, y solo entonces
    // se cierra. Incrementar el tick anima el zoom de vuelta a 1x en la página.
    var zoomResetTick by remember { mutableIntStateOf(0) }
    // "Elegir fotograma" tapa el visor entero: Atrás la cierra a ella primero.
    var showFramePicker by remember { mutableStateOf(false) }
    com.photonne.app.ui.navigation.PlatformBackHandler(enabled = true) {
        when {
            showFramePicker -> showFramePicker = false
            currentScale > 1.05f -> zoomResetTick++
            infoProgress.value > 0.05f ->
                coroutineScope.launch { infoProgress.animateTo(0f, infoSpring) }
            slideshowActive -> {
                slideshowActive = false
                slideshowPaused = false
            }
            else -> onBack()
        }
    }

    // Immersive mode: a single tap on the asset toggles all chrome (top bar +
    // bottom strip/actions) so the asset can be viewed edge to edge, matching
    // the iOS Photos / Google Photos gallery. Starts visible.
    var chromeVisible by remember { mutableStateOf(true) }
    // Alto medido de cada cápsula flotante, inset del sistema y márgenes
    // incluidos: es el hueco del que el asset se aparta para dejarle sitio.
    var topChromeHeightPx by remember { mutableStateOf(0) }
    val topChromeHeight = with(density) { topChromeHeightPx.toDp() }
    var bottomChromeHeightPx by remember { mutableStateOf(0) }
    val bottomChromeHeight = with(density) { bottomChromeHeightPx.toDp() }

    // The slideshow advances in a loop INSIDE one effect. It must not be keyed on
    // pagerState.currentPage: the pager flips that at the half-way point of the
    // very animation this effect is running, which would restart the effect and
    // cancel animateScrollToPage mid-flight, freezing the asset half-way across
    // the screen. currentPage is read inside the coroutine instead, so each hop
    // starts from wherever the user (or the previous hop) left the pager.
    // El pase automático no corta un vídeo a medias: tras el intervalo, si el
    // vídeo actual sigue reproduciéndose espera a que acabe (o se pause).
    var currentVideoPlaybackForSlideshow by remember {
        mutableStateOf<VideoPlayback?>(null)
    }
    LaunchedEffect(
        slideshowActive,
        slideshowPaused,
        slideshowIntervalSec,
        items.size
    ) {
        if (!slideshowActive || slideshowPaused || items.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(slideshowIntervalSec * 1000L)
            while (true) {
                val playback = currentVideoPlaybackForSlideshow ?: break
                if (!playback.isReady || playback.durationMs <= 0L) break
                if (!playback.isPlaying) break
                if (playback.positionMs >= playback.durationMs - 500L) break
                delay(250L)
            }
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    // hasMore puede cambiar sin que cambie la lista (el visor sigue una fuente
    // viva que carga páginas o meses): el efecto lee siempre el valor actual.
    val currentHasMore by androidx.compose.runtime.rememberUpdatedState(hasMore)
    val currentOnLoadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    val currentHasPrevious by androidx.compose.runtime.rememberUpdatedState(hasPrevious)
    val currentOnLoadPrevious by androidx.compose.runtime.rememberUpdatedState(onLoadPrevious)
    LaunchedEffect(pagerState, items) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { index ->
                currentScale = 1f
                items.getOrNull(index)?.let {
                    viewModel.select(it.id)
                    // Inform the host (App.kt) which asset is now front-and-
                    // center so the matching grid thumbnail stays hidden under
                    // the shared-element morph until the user closes the viewer.
                    onPageChanged(it.id)
                }
                // Warm the neighbours so their info panel is ready when the user
                // swipes to them (otherwise sliding reveals empty text first).
                viewModel.prefetch(
                    listOfNotNull(items.getOrNull(index - 1)?.id, items.getOrNull(index + 1)?.id)
                )
                if (currentHasMore && index >= items.size - PAGER_PREFETCH_THRESHOLD) {
                    currentOnLoadMore()
                }
                if (currentHasPrevious && index < PAGER_PREFETCH_THRESHOLD) {
                    currentOnLoadPrevious()
                }
            }
    }

    var showOverflow by remember { mutableStateOf(false) }
    var showEditDescription by remember { mutableStateOf(false) }
    var showEditDate by remember { mutableStateOf(false) }
    var showTrashConfirm by remember { mutableStateOf(false) }
    var showPurgeConfirm by remember { mutableStateOf(false) }
    val currentItem = items.getOrNull(pagerState.currentPage)
    val isTrashMode = mode == AssetViewerMode.Trash
    // Descripción, fecha y etiquetas solo si el servidor las aceptaría (fuera
    // del espacio personal respondía 403). Hasta tener el detalle no se
    // ofrecen: sin él tampoco hay valor que editar.
    val currentCanEdit = !isTrashMode && currentItem != null &&
        (state.detail?.takeIf { it.id == currentItem.id }?.canEdit ?: false)
    // Elegir fotograma: foto en movimiento cuya carpeta admite fotos nuevas
    // del usuario (el fotograma se guarda junto a la original).
    val currentCanPickFrame = !isTrashMode && currentItem != null && currentItem.isLivePhoto &&
        (state.detail?.takeIf { it.id == currentItem.id }?.canSaveMotionFrame ?: false)
    // Archivar o desarchivar según de dónde se abrió el visor.
    val archiveToggle: () -> Unit = {
        currentItem?.let { item ->
            if (mode == AssetViewerMode.Archive) {
                viewModel.unarchive(item.id) { id -> onAssetUnarchived(id) }
            } else {
                viewModel.archive(item.id) { id -> onAssetArchived(id) }
            }
        }
    }
    LaunchedEffect(facesRevision) {
        if (facesRevision > 0) currentItem?.let { viewModel.refreshFaces(it.id) }
    }
    // Texto, objetos y escenas: solo con el panel de info abierto (y para la
    // foto que se está viendo), nunca al pasar fotos con el panel cerrado.
    val infoPanelOpen by remember { derivedStateOf { infoProgress.value > 0f } }
    LaunchedEffect(infoPanelOpen, currentItem?.id) {
        if (infoPanelOpen) currentItem?.let { viewModel.loadAiExtras(it.id) }
    }
    val currentIsFavorite = state.detail
        ?.takeIf { it.id == currentItem?.id }?.isFavorite
        ?: currentItem?.isFavorite ?: false
    // Per-photo AI analysis: images only (the ML pipeline skips videos) and
    // the owner's only (the server's retry endpoint is owner-scoped). Device-
    // only entries have nothing on the server to analyse.
    var showAiSheet by remember { mutableStateOf(false) }
    val canAnalyze = currentItem != null &&
        !isTrashMode &&
        !currentItem.isVideo &&
        !currentItem.id.startsWith("device:") &&
        (state.detail?.takeIf { it.id == currentItem.id }?.isOwner ?: true)
    val currentShowingOriginal = currentItem?.let { showOriginal[it.id] == true } == true

    // Orientation: the app is portrait-locked everywhere EXCEPT here. While the
    // viewer is on screen the phone's own rotation drives it (honouring the
    // system rotation lock), for photos and videos alike; leaving snaps back to
    // portrait. The layout follows the real window shape — see `landscapeMode`
    // inside the BoxWithConstraints below — so there is no toggle to keep in sync.
    DisposableEffect(Unit) {
        OrientationController.allowAutoRotate()
        onDispose { OrientationController.lockPortrait() }
    }

    // We deliberately do NOT use Scaffold's topBar/bottomBar slots: those
    // constrain the content area to the space between the bars, so the photo
    // never lives *behind* the bar — making any translucency meaningless
    // (the bar would just blend with the Scaffold's black container, not
    // with the photo). Instead the pager fills the whole screen and the
    // bars are stacked on top inside the same Box. Both bars render a
    // semi-transparent blurred backdrop unconditionally, so the real photo
    // the pager is drawing underneath always bleeds through.
    // Containing the viewer in a Transparent Scaffold (rather than an opaque
    // black one) lets the dismiss drag fade the backdrop and reveal the grid
    // sitting behind this overlay — the iOS/Google Photos swipe-down effect.
    Scaffold(
        containerColor = Color.Transparent
    ) { _ ->
        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(Res.string.asset_detail_empty), color = Color.White)
            }
            return@Scaffold
        }

        // Distance that maps to a full fade; threshold past which release closes.
        val dismissDistancePx = with(density) { 240.dp.toPx() }
        val dismissThresholdPx = with(density) { 110.dp.toPx() }
        val dismissProgress = (abs(dismissOffsetY.value) / dismissDistancePx).coerceIn(0f, 1f)
        val backgroundAlpha = 1f - dismissProgress * 0.9f
        val pageScale = 1f - dismissProgress * 0.15f
        // Chrome fades out both while dragging to dismiss AND when the user
        // toggles immersive mode with a tap. animateFloatAsState gives the tap a
        // smooth cross-fade; the drag contribution stays frame-accurate.
        val chromeToggleAlpha by animateFloatAsState(
            targetValue = if (chromeVisible) 1f else 0f,
            label = "chromeToggleAlpha"
        )
        val chromeAlpha = (1f - dismissProgress) * chromeToggleAlpha * (1f - infoProgress.value)

        // Settles the info panel fully open or closed by position (no velocity,
        // matching the dismiss-by-distance convention). Shared by the drive
        // gesture's release and each page's close connection.
        suspend fun settleInfo() {
            infoProgress.animateTo(if (infoProgress.value >= 0.45f) 1f else 0f, infoSpring)
        }

        // Atajos de teclado para cribar (escritorio, o un teclado en la
        // tableta): ← → pasan foto, Espacio reproduce o pausa un vídeo (o
        // pasa a la siguiente), F marca favorito, A archiva o desarchiva y
        // Supr / Retroceso manda a la papelera (en la Papelera, borrar para
        // siempre). Con la papelera del servidor encendida Supr no pregunta:
        // se puede deshacer, y preguntar en cada foto haría la criba lenta.
        val shortcutsFocus = remember { androidx.compose.ui.focus.FocusRequester() }
        // De vuelta al visor tras un diálogo u hoja (que se llevan el foco),
        // los atajos tienen que seguir respondiendo sin tener que hacer clic.
        val anyOverlay = showTrashConfirm || showPurgeConfirm || showEditDate ||
            showEditDescription || showOverflow || showAiSheet || showFramePicker
        LaunchedEffect(anyOverlay, currentItem?.id) {
            if (!anyOverlay) runCatching { shortcutsFocus.requestFocus() }
        }
        val shortcutTrashEnabled = com.photonne.app.ui.actions.rememberServerTrashEnabled()
        val onShortcut: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = handler@{ event ->
            if (event.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@handler false
            val item = currentItem ?: return@handler false
            val shortcut = viewerShortcutFor(event.key) ?: return@handler false
            // Una foto que solo está en el dispositivo no tiene nada de esto
            // en el servidor: solo se puede pasar.
            if (item.isLocalOnly && shortcut !in setOf(ViewerShortcut.Previous, ViewerShortcut.Next)) {
                return@handler false
            }
            when (shortcut) {
                ViewerShortcut.Previous, ViewerShortcut.Next -> {
                    val target = pagerState.currentPage + if (shortcut == ViewerShortcut.Next) 1 else -1
                    if (target in 0 until items.size) {
                        coroutineScope.launch { pagerState.animateScrollToPage(target) }
                    }
                }
                ViewerShortcut.PlayOrNext -> {
                    val playback = currentVideoPlaybackForSlideshow
                    if (item.isVideo && playback != null) {
                        playback.togglePlay()
                    } else if (pagerState.currentPage + 1 < items.size) {
                        coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                }
                ViewerShortcut.Favorite -> if (!isTrashMode) {
                    viewModel.toggleFavorite(item.id) { confirmed -> onFavoriteChanged(item.id, confirmed) }
                }
                ViewerShortcut.Archive -> if (!isTrashMode) archiveToggle()
                ViewerShortcut.Trash -> when {
                    isTrashMode -> showPurgeConfirm = true
                    shortcutTrashEnabled -> viewModel.trash(item.id) { id -> onAssetTrashed(id) }
                    else -> showTrashConfirm = true
                }
            }
            true
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(shortcutsFocus)
                .focusable()
                .onPreviewKeyEvent(onShortcut)
        ) {
            val progress = infoProgress.value
            val infoOpen = progress > 0f
            // Landscape layout = the window is wider than tall, whatever got it
            // there (the sensor on a phone, a wide window on desktop).
            val landscapeMode = maxWidth > maxHeight

            // La píldora de foto en movimiento vive DENTRO de la página del pager
            // y la cápsula superior fuera, así que nadie coordina sus alturas: se
            // ancla al alto medido del cromo en vez de a un número afinado a ojo.
            // OJO: topChromeHeight es SÓLO la cápsula. onSizeChanged va detrás de
            // los paddings en su cadena, así que mide el contenido de dentro, no
            // el inset ni el margen; hay que sumarlos aquí para saber por dónde
            // acaba. Con el cromo oculto la píldora se recoge bajo la status bar,
            // que es donde deja de haber nada que esquivar.
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val chromeCapsuleTop = statusBarTop + FloatingNavBarBottomMargin
            val badgeTopTarget = if (chromeVisible && !infoOpen) {
                chromeCapsuleTop + topChromeHeight + FloatingNavBarBottomMargin
            } else {
                chromeCapsuleTop
            }
            // Animar sólo una vez medido el cromo: si entrase en composición antes,
            // arrancaría en el valor sin medir y la píldora bajaría deslizándose
            // en cada apertura del visor. Al aparecer ya con la medida buena, su
            // valor inicial es el definitivo y sólo animan los cambios reales.
            val badgeTopInset = if (topChromeHeightPx == 0) {
                badgeTopTarget
            } else {
                animateDpAsState(targetValue = badgeTopTarget, label = "badgeTopInset").value
            }
            // Info open shrinks the asset to a 1:1 SQUARE. Portrait: a top header
            // (side = screen width) that shares ONE vertical scroll with the
            // metadata below it — so once 1:1 is reached, continuing to scroll
            // carries the asset up together with the content. Landscape: a left
            // pane (side = screen height) with the metadata as an independent,
            // scrollable right pane. The asset isn't deformed: it crops
            // (zoom-to-fill), interpolated from Fit so opening is a smooth
            // progressive zoom rather than an instant jump.
            val headerHeightDp = maxHeight - (maxHeight - maxWidth) * progress
            val mediaWidthDp = maxWidth - (maxWidth - maxHeight) * progress
            val rightPaneWidthDp = (maxWidth - maxHeight) * progress
            val metadataMinHeightDp = maxHeight - headerHeightDp
            val authHeaders = remember(tokenStorage) { authHeadersFor(tokenStorage) }

            // El asset va a sangre y el cromo se le apoya encima. Se probó a que
            // le dejara sitio (caja = pantalla menos cromo) y no salió: la foto
            // quedaba descolgada de la barra superior, y como el inset tenía que
            // apagarse con el zoom para no mover la caja bajo la transformación de
            // la imagen, cruzar el umbral de zoom daba un salto donde antes había
            // un gesto continuo. El cromo se lee igual porque cada pieza trae su
            // propio fondo sólido.

            // One playback for whichever video is current, hoisted here so both
            // the surface (in the pager page) and the controls (in the bottom
            // chrome) drive the same instance. Null for photos, so no player is
            // ever spun up for a still; recreated as the current video changes
            // and released when it leaves composition. autoPlay makes landing on
            // a video start it without a tap, like the native gallery.
            val currentVideoUrl: String? = currentItem
                ?.takeIf { it.isVideo && isVideoPlaybackSupported }
                // /playback: the server's H.264 copy when the original won't
                // play smoothly here (HEVC, 4K, AVI…), the original otherwise.
                ?.let { it.localUri ?: "$apiBaseUrl/api/assets/${it.id}/playback" }
            val currentVideoHeaders = if (currentItem?.localUri != null) emptyMap() else authHeaders
            val videoPlayback: VideoPlayback? = currentVideoUrl?.let { url ->
                rememberVideoPlayback(url, currentVideoHeaders, autoPlay = true)
            }
            // El silencio es del visor, no de cada vídeo: si lo quitas en uno,
            // el siguiente también empieza sin sonido.
            var videoMuted by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(videoPlayback, videoMuted) {
                videoPlayback?.mute(videoMuted)
            }
            // Espejo para el bucle del pase automático, que vive fuera de este
            // scope: con él espera a que el vídeo termine en vez de cortarlo.
            SideEffect { currentVideoPlaybackForSlideshow = videoPlayback }
            DisposableEffect(Unit) {
                onDispose { currentVideoPlaybackForSlideshow = null }
            }

            // Vertical-drive gesture (drag up = open info, drag down = dismiss
            // the viewer), active only while fully closed. Shared by both
            // orientations; only the rendered branch attaches it.
            val driveModifier = Modifier.pointerInput(items.size) {
                detectVerticalDriveGesture(
                    isEnabled = {
                        currentScale <= PAGER_DISABLE_THRESHOLD &&
                            !slideshowActive &&
                            infoProgress.value == 0f
                    },
                    onDrag = { dy, directionUp ->
                        if (directionUp) {
                            coroutineScope.launch {
                                infoProgress.snapTo((infoProgress.value - dy / infoDragPx).coerceIn(0f, 1f))
                            }
                        } else {
                            coroutineScope.launch {
                                dismissOffsetY.snapTo(dismissOffsetY.value + dy)
                            }
                        }
                    },
                    onRelease = { directionUp, totalY ->
                        if (directionUp) {
                            coroutineScope.launch { settleInfo() }
                        } else if (abs(totalY) > dismissThresholdPx) {
                            onBack()
                        } else {
                            coroutineScope.launch { dismissOffsetY.animateTo(0f) }
                        }
                    }
                )
            }

            // The fading black backdrop. Everything else stacks on top.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(PhotonneColors.scrimHeavy.copy(alpha = backgroundAlpha))
            )

            // Swipe-to-dismiss transform (offset + scale) applied to the WHOLE
            // pager so the current asset isn't clipped while dragged down. A
            // no-op while info is open (dismissOffsetY = 0, pageScale = 1).
            val dismissTransform = Modifier.graphicsLayer {
                translationY = dismissOffsetY.value
                scaleX = pageScale
                scaleY = pageScale
            }

            // The pager is the OUTER container: each page holds the full
            // per-asset info view (1:1 header + metadata), so paging in info
            // mode slides the asset AND its info together. The vertical scroll
            // and the close gesture live per page.
            HorizontalPager(
                state = pagerState,
                // Pages keyed by asset id: when the timeline prepends a newer
                // month, the pager keeps the current photo (its index shifts)
                // instead of showing whatever now sits at the old index. Only
                // with unique ids — a duplicate key would crash the layout.
                key = pageKey,
                // Paging stays enabled in info mode (the whole page slides);
                // only disabled while zoomed.
                userScrollEnabled = currentScale <= PAGER_DISABLE_THRESHOLD,
                pageSpacing = PAGER_PAGE_SPACING,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(viewerHazeState)
                    .then(dismissTransform)
            ) { page ->
                val item = items[page]
                val isCurrent = page == pagerState.currentPage
                val pageDetail = details[item.id]
                val pageScroll = rememberScrollState()
                // Close-on-overscroll connection bound to THIS page's scroll.
                val pageConn = remember(pageScroll) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            val dy = available.y
                            val p = infoProgress.value
                            val midTransition = p > 0f && p < 1f
                            val closingFromTop = p >= 1f && dy > 0f && pageScroll.value == 0
                            if (midTransition || closingFromTop) {
                                coroutineScope.launch {
                                    infoProgress.snapTo((p - dy / infoDragPx).coerceIn(0f, 1f))
                                }
                                return Offset(0f, dy)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            if (infoProgress.value < 1f) {
                                settleInfo()
                                return available
                            }
                            return Velocity.Zero
                        }
                    }
                }

                val renderAsset: @Composable () -> Unit = {
                    AssetPage(
                        item = item,
                        baseUrl = apiBaseUrl,
                        showOriginal = showOriginal[item.id] == true,
                        isCurrent = isCurrent,
                        authHeaders = authHeaders,
                        onScaleChange = { newScale -> if (isCurrent) currentScale = newScale },
                        onZoomedPastThreshold = { showOriginal[item.id] = true },
                        onToggleChrome = { chromeVisible = !chromeVisible },
                        zoomEnabled = !infoOpen,
                        resetZoomTick = if (isCurrent) zoomResetTick else 0,
                        infoOpen = infoOpen,
                        // Video can't interpolate its crop (native binary
                        // gravity), so keep it fit (positioning) until the box is
                        // almost square, then crop — so it fills the 1:1 it's
                        // already in instead of jumping mid-transition.
                        videoFillCrop = progress >= 0.92f,
                        contentScale = blendedContentScale(progress),
                        // The current video's playback (null otherwise); the page
                        // renders its surface, the bottom chrome its controls.
                        videoPlayback = if (isCurrent) videoPlayback else null,
                        // On iOS the surface paints over Compose, so inset it to
                        // clear the visible chrome (full-screen once chrome hides);
                        // Android composes in z-order and needs no inset. Es el
                        // único sitio donde el asset se aparta del cromo: para la
                        // foto no hace falta porque Compose la compone debajo.
                        videoTopInset = if (
                            videoSurfaceRendersOnTop && chromeVisible && !landscapeMode && !infoOpen
                        ) topChromeHeight else 0.dp,
                        videoBottomInset = if (
                            videoSurfaceRendersOnTop && chromeVisible && !infoOpen
                        ) bottomChromeHeight else 0.dp,
                        badgeTopInset = badgeTopInset,
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                }

                val renderMetadata: @Composable () -> Unit = {
                    AssetMetadataPanel(
                        fallback = item,
                        detail = pageDetail,
                        isLoading = isCurrent && state.isLoading,
                        errorMessage = if (isCurrent) state.error?.userMessage else null,
                        baseUrl = apiBaseUrl,
                        mapTileApiKey = mapTileApiKey,
                        faces = if (isCurrent) state.faces else emptyList(),
                        facesFailed = isCurrent && state.facesFailed,
                        samePersonAssets = if (isCurrent) state.samePersonAssets else emptyList(),
                        sameDayAssets = if (isCurrent) state.sameDayAssets else emptyList(),
                        canEdit = !isTrashMode && pageDetail?.canEdit == true,
                        onEditDescription = { showEditDescription = true },
                        onEditDate = { showEditDate = true },
                        onOpenFaces = { onOpenFaces(item.id) },
                        onOpenPerson = onOpenPerson,
                        recognizedText = if (isCurrent) state.recognizedText else null,
                        objectLabels = if (isCurrent) state.objectLabels else emptyList(),
                        sceneLabels = if (isCurrent) state.sceneLabels else emptyList(),
                        onSearchScene = onSearchScene,
                        onSearchObject = onSearchObject,
                        // In the trash the photos those links lead to don't include this one.
                        links = if (isTrashMode) ViewerMetadataLinks() else metadataLinks,
                        onAddTag = { tag -> viewModel.addTag(item.id, tag) },
                        onRemoveTag = { tag -> viewModel.removeTag(item.id, tag) },
                        tagSuggestions = viewModel::userTagSuggestions,
                        onOpenAsset = onOpenAsset
                    )
                }

                if (landscapeMode) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(mediaWidthDp)
                                .then(driveModifier)
                        ) { renderAsset() }
                        if (infoOpen) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(rightPaneWidthDp)
                                    .nestedScroll(pageConn),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.verticalScroll(pageScroll)) {
                                    renderMetadata()
                                }
                            }
                        }
                    }
                } else {
                    // Portrait: header + metadata in ONE vertical scroll so the
                    // square asset scrolls up together with the info; the
                    // nestedScroll connection (outside verticalScroll, so it
                    // intercepts as a parent) closes info at the top.
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(pageConn)
                            .verticalScroll(pageScroll, enabled = infoOpen)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(headerHeightDp)
                                .then(driveModifier)
                        ) { renderAsset() }
                        if (infoOpen) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = metadataMinHeightDp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                renderMetadata()
                            }
                        }
                    }
                }
            }

            // Abrir el panel de info: el botón Detalles y la cápsula de fecha y
            // lugar hacen lo mismo.
            val openInfo: () -> Unit = {
                coroutineScope.launch { infoProgress.animateTo(1f, infoSpring) }
            }

            // Fecha y lugar de la cápsula superior. Misma fuente que el panel de
            // info (fecha EXIF, si no la de captura), y la del TimelineItem
            // mientras el detalle no ha llegado o para un asset solo del
            // dispositivo, que siempre trae la suya.
            val currentDetail = currentItem?.let { item ->
                state.detail?.takeIf { it.id == item.id } ?: details[item.id]
            }
            val capsuleDate = currentItem?.let { item ->
                formatCaptureDateTime(
                    currentDetail?.exif?.dateTaken ?: currentDetail?.fileCreatedAt ?: item.fileCreatedAt
                )
            }
            val capsulePlace = currentDetail?.exif?.let {
                formatPlaceName(it.placeName, it.placeCountryCode)
            }

            // Un solo modelo de acciones para las dos disposiciones (Lote N1).
            val currentViewerActions = currentItem?.let { item ->
                viewerActions(
                    item = item,
                    mode = mode,
                    isFavorite = currentIsFavorite,
                    onToggleFavorite = {
                        viewModel.toggleFavorite(item.id) { confirmed ->
                            onFavoriteChanged(item.id, confirmed)
                        }
                    },
                    onShare = { onShare(item) },
                    onTrashRequest = { showTrashConfirm = true },
                    onShowInfo = openInfo,
                    onAddToAlbum = { onAddToAlbum(item) },
                    onDownload = { onDownload(item) },
                    onEditDescription = if (currentCanEdit) {
                        { showEditDescription = true }
                    } else null,
                    onEditDate = if (currentCanEdit) { { showEditDate = true } } else null,
                    onOpenFaces = { onOpenFaces(item.id) },
                    onAnalyze = if (canAnalyze) { { showAiSheet = true } } else null,
                    onPickFrame = if (currentCanPickFrame) { { showFramePicker = true } } else null,
                    onArchive = archiveToggle,
                    onRestore = {
                        viewModel.restore(item.id) { id -> onAssetRestored(id) }
                    },
                    onPurgeRequest = { showPurgeConfirm = true },
                    onDeleteFromDevice = onDeleteFromDevice?.let { handler ->
                        { handler(item) }
                    }
                )
            }.orEmpty()

            // Skip the top bar entirely once faded out so it can't intercept
            // taps meant for the asset underneath (immersive mode).
            if (chromeAlpha > 0.01f) {
            // Cromo superior partido en dos cápsulas — volver a la izquierda,
            // acciones a la derecha — como el resto de la app. Cada una se ciñe a
            // sus iconos, así que la foto se ve por el hueco de en medio en vez de
            // quedar tapada por una barra de lado a lado.
            //
            // El inset del sistema y los márgenes van fuera de las Surfaces
            // (patrón de la nav flotante). Sin título: el nombre del fichero vive
            // en el panel de info, que es donde se va a buscar.
            //
            // La medida es sólo el alto de las cápsulas: onSizeChanged va detrás de
            // los paddings, así que no ve ni el inset ni el margen. Quien necesite
            // el borde inferior del cromo tiene que sumarlos.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(
                        start = FloatingNavBarHorizontalMargin,
                        end = FloatingNavBarHorizontalMargin,
                        top = FloatingNavBarBottomMargin
                    )
                    .onSizeChanged { topChromeHeightPx = it.height }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Atrás + fecha y lugar en la misma cápsula. Cede ancho a las
                    // acciones (weight sin fill): con poco sitio el texto se corta
                    // con elipsis en vez de empujar la cápsula de la derecha.
                    ViewerChromeCapsule(
                        hazeState = viewerHazeState,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                PhotonneIcons.Back,
                                contentDescription = stringResource(Res.string.action_back)
                            )
                        }
                        if (capsuleDate != null) {
                            ViewerDatePlaceLabel(
                                date = capsuleDate,
                                place = capsulePlace,
                                onClick = openInfo,
                                modifier = Modifier.widthIn(
                                    max = if (landscapeMode) 200.dp else 240.dp
                                )
                            )
                        }
                      }
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    ViewerChromeCapsule(hazeState = viewerHazeState) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        val isLocalOnly = currentItem?.isLocalOnly == true
                        if (currentItem != null && !currentItem.isVideo && !isLocalOnly) {
                            val originalToggleLabel = stringResource(
                                if (currentShowingOriginal) Res.string.asset_action_show_preview
                                else Res.string.asset_action_show_original
                            )
                            IconButton(
                                onClick = {
                                    showOriginal[currentItem.id] = !currentShowingOriginal
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = originalToggleLabel
                                }
                            ) {
                                Text(
                                    text = stringResource(
                                        if (currentShowingOriginal) Res.string.asset_quality_original
                                        else Res.string.asset_quality_preview
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (currentShowingOriginal) {
                                        MaterialTheme.colorScheme.primary
                                    } else Color.White
                                )
                            }
                        }
                        if (items.size > 1 && !slideshowActive) {
                            IconButton(onClick = {
                                slideshowActive = true
                                slideshowPaused = false
                            }) {
                                Icon(
                                    Icons.Outlined.Slideshow,
                                    contentDescription = stringResource(Res.string.slideshow_start)
                                )
                            }
                        }
                        // Landscape: the bottom action bar is hidden, so the
                        // SAME action model moves up here (Lote N1): identical
                        // inline icons and ⋮ contents, in the same order.
                        if (landscapeMode && currentItem != null) {
                            ViewerActionButtons(
                                actions = currentViewerActions,
                                showOverflow = showOverflow,
                                onShowOverflowChange = { showOverflow = it }
                            )
                        }
                      }
                    }
                }
            }
            }

            if (currentItem != null && !slideshowActive && chromeAlpha > 0.01f) {
                // Sin velo: nada se apoya ya sobre la foto, así que no hay nada que
                // velar. Las piezas se separan entre sí con el mismo aire que las
                // separa del asset.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .graphicsLayer { alpha = chromeAlpha }
                        .onSizeChanged { bottomChromeHeightPx = it.height },
                    verticalArrangement = Arrangement.spacedBy(ChromeGap)
                ) {
                    // On a video, a floating play/pause + time readout and a
                    // full-width scrubber sit ABOVE the filmstrip — which stays
                    // visible so you never lose your place in the gallery while
                    // a clip is playing. You navigate by swiping the asset.
                    if (currentItem.isVideo && videoPlayback != null) {
                        VideoControlsRow(
                            playback = videoPlayback,
                            muted = videoMuted,
                            onToggleMute = { videoMuted = !videoMuted }
                        )
                        VideoScrubber(videoPlayback)
                    }
                    if (items.size > 1) {
                        AssetThumbnailStrip(
                            items = items,
                            pagerState = pagerState,
                            baseUrl = apiBaseUrl,
                            onThumbnailClick = { index ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    // Portrait keeps the full action bar at the bottom. In
                    // landscape these actions move UP into the top bar's floating
                    // overflow, leaving only the thumbnail strip down here.
                    if (!landscapeMode) {
                        AssetActionsBottomBar(
                            actions = currentViewerActions,
                            hazeState = viewerHazeState,
                            showOverflow = showOverflow,
                            onShowOverflowChange = { showOverflow = it }
                        )
                    }
                }
            }

            // Como el resto del cromo del visor, los controles del pase se
            // desvanecen con chromeAlpha (antes lo ignoraban y quedaban fijos).
            if (slideshowActive && chromeAlpha > 0.01f) {
                SlideshowControls(
                    isPaused = slideshowPaused,
                    hazeState = viewerHazeState,
                    intervalSec = slideshowIntervalSec,
                    onTogglePause = { slideshowPaused = !slideshowPaused },
                    onPrevious = {
                        coroutineScope.launch {
                            val prev = (pagerState.currentPage - 1 + items.size) % items.size
                            pagerState.animateScrollToPage(prev)
                        }
                    },
                    onNext = {
                        coroutineScope.launch {
                            val next = (pagerState.currentPage + 1) % items.size
                            pagerState.animateScrollToPage(next)
                        }
                    },
                    onSetInterval = { slideshowIntervalSec = it },
                    onExit = {
                        slideshowActive = false
                        slideshowPaused = false
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = Spacing.xl)
                        .graphicsLayer { alpha = chromeAlpha }
                )
            }

            if (showFramePicker && currentItem != null) {
                val savedMessage = stringResource(Res.string.motion_frames_saved)
                MotionFramePicker(
                    assetId = currentItem.id,
                    baseUrl = apiBaseUrl,
                    onClose = { showFramePicker = false },
                    onSaved = {
                        showFramePicker = false
                        actionSnackbar?.show(savedMessage)
                    }
                )
            }
        }
    }

    if (showAiSheet && currentItem != null) {
        AssetAiSheet(
            assetId = currentItem.id,
            onDismiss = { showAiSheet = false },
            // Faces, tags and the AI description live in the detail and its
            // extras; a finished pass makes the cached copy stale.
            onAnalysisFinished = { viewModel.reload(currentItem.id) },
        )
    }

    if (showEditDescription && currentItem != null) {
        val current = state.detail.takeIf { it?.id == currentItem.id }?.caption
        EditDescriptionDialog(
            initialDescription = current,
            onDismiss = { showEditDescription = false },
            onConfirm = { value ->
                viewModel.updateDescription(currentItem.id, value)
                showEditDescription = false
            }
        )
    }

    if (showEditDate && currentItem != null) {
        val detail = state.detail.takeIf { it?.id == currentItem.id }
        // Prefer the stored capture date; fall back to the filesystem creation
        // date so an asset with no EXIF date can still be given one.
        val initial = detail?.exif?.dateTaken ?: detail?.fileCreatedAt ?: currentItem.fileCreatedAt
        EditCaptureDateDialog(
            initialDate = initial,
            isReadOnly = detail?.isReadOnly ?: false,
            onDismiss = { showEditDate = false },
            onConfirm = { instant, writeToFile ->
                viewModel.updateCaptureDate(currentItem.id, instant, writeToFile)
                showEditDate = false
            },
            onRequestSuggestion = { viewModel.captureDateSuggestion(currentItem.id) }
        )
    }

    val trashEnabled = com.photonne.app.ui.actions.rememberServerTrashEnabled()
    if (showTrashConfirm && currentItem != null) {
        TrashAssetDialog(
            fileName = currentItem.fileName,
            permanent = !trashEnabled,
            onDismiss = { showTrashConfirm = false },
            onConfirm = {
                showTrashConfirm = false
                viewModel.trash(currentItem.id) { id -> onAssetTrashed(id) }
            }
        )
    }
    if (showPurgeConfirm && currentItem != null) {
        com.photonne.app.ui.library.ConfirmActionDialog(
            title = stringResource(Res.string.trash_disabled_delete_title),
            message = stringResource(Res.string.asset_purge_message, currentItem.fileName),
            confirmLabel = stringResource(Res.string.trash_action_delete_forever),
            isDestructive = true,
            isSubmitting = false,
            onDismiss = { showPurgeConfirm = false },
            onConfirm = {
                showPurgeConfirm = false
                viewModel.purge(currentItem.id) { id -> onAssetPurged(id) }
            }
        )
    }
}

/** Where the viewer was opened from; decides which actions it offers. */
enum class AssetViewerMode { Default, Archive, Trash }

/**
 * Fuente viva del visor: la lista de origen sigue creciendo (páginas, meses del
 * timeline) después de abrirlo. [items] y [hasMore] leen estado de Compose, así
 * que quien los invoque en composición se recompone al llegar datos nuevos; el
 * anfitrión AÑADE al final lo que no estaba. [prepended] (solo el timeline, al
 * ir hacia meses más recientes) se antepone: el pager sigue la página por id,
 * así que la foto actual no se mueve aunque cambie su índice.
 */
class AssetViewerFeed(
    val items: () -> List<com.photonne.app.data.models.TimelineItem>,
    val hasMore: () -> Boolean,
    val loadMore: () -> Unit,
    val prepended: () -> List<com.photonne.app.data.models.TimelineItem> = { emptyList() },
    val hasPrevious: () -> Boolean = { false },
    val loadPrevious: () -> Unit = {}
)

/**
 * A [ContentScale] that blends from [ContentScale.Fit] (fraction 0) to
 * [ContentScale.Crop] (fraction 1). Driving [fraction] with the info-open
 * progress turns the square-crop into a smooth progressive zoom instead of an
 * instant Fit→Crop pop at the start of the gesture.
 */
private fun blendedContentScale(fraction: Float): ContentScale =
    if (fraction <= 0f) {
        ContentScale.Fit
    } else {
        object : ContentScale {
            override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
                val fit = ContentScale.Fit.computeScaleFactor(srcSize, dstSize)
                val fill = ContentScale.Crop.computeScaleFactor(srcSize, dstSize)
                return ScaleFactor(
                    lerp(fit.scaleX, fill.scaleX, fraction),
                    lerp(fit.scaleY, fill.scaleY, fraction)
                )
            }
        }
    }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AssetPage(
    item: TimelineItem,
    baseUrl: String,
    showOriginal: Boolean,
    isCurrent: Boolean,
    authHeaders: Map<String, String>,
    onScaleChange: (Float) -> Unit,
    /**
     * Se dispara la primera vez que el zoom supera [AUTO_ORIGINAL_SCALE] con la
     * versión Large en pantalla: el llamador marca el original como pedido.
     * Solo tiene sentido para fotos del servidor; las locales ya son originales.
     */
    onZoomedPastThreshold: () -> Unit = {},
    onToggleChrome: () -> Unit = {},
    zoomEnabled: Boolean = true,
    /** Se incrementa para animar el zoom de la página actual de vuelta a 1x. */
    resetZoomTick: Int = 0,
    infoOpen: Boolean = false,
    videoFillCrop: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    videoPlayback: VideoPlayback? = null,
    videoTopInset: androidx.compose.ui.unit.Dp = 0.dp,
    videoBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    badgeTopInset: androidx.compose.ui.unit.Dp = 0.dp,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val sharedScope = LocalSharedTransitionScope.current
    // Only attach the shared-element modifier while AnimatedVisibility is
    // actually transitioning (open or close). Keeping it on during stable
    // display would place the page in the shared overlay and decouple it
    // from the pager's swipe motion, making swipes feel choppy.
    val transition = animatedVisibilityScope?.transition
    val isTransitioning = transition != null &&
        transition.currentState != transition.targetState
    val sharedMod: Modifier = if (
        sharedScope != null &&
        animatedVisibilityScope != null &&
        isCurrent &&
        isTransitioning
    ) {
        with(sharedScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "asset-${item.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    androidx.compose.animation.core.tween(durationMillis = com.photonne.app.ui.theme.MotionDurations.OVERLAY_MS)
                }
            )
        }
    } else {
        Modifier
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
      Box(modifier = Modifier.fillMaxSize().then(sharedMod), contentAlignment = Alignment.Center) {
        // Local-only entries don't exist on the server: render directly from
        // the device URI. Photos go through Coil; videos play in place off the
        // same local URI (content:// on Android, photokit:/asset on iOS) using
        // the shared platform player — mirroring DeviceAssetPreviewScreen so the
        // interleaved timeline behaves like the device-folder preview.
        val localUri = item.localUri
        if (localUri != null) {
            when {
                item.isVideo && isVideoPlaybackSupported && isCurrent &&
                    !isTransitioning && videoPlayback != null -> {
                    VideoPage(
                        playback = videoPlayback,
                        fillCrop = videoFillCrop,
                        onTap = onToggleChrome,
                        topInset = videoTopInset,
                        bottomInset = videoBottomInset
                    )
                }
                else -> {
                    val model = item.localThumbnailModel ?: localUri
                    ZoomablePagerImage(
                        model = model,
                        contentDescription = item.fileName,
                        onScaleChange = onScaleChange,
                        zoomEnabled = zoomEnabled,
                        contentScale = contentScale,
                        onTap = onToggleChrome,
                        resetZoomTick = resetZoomTick
                    )
                    if (item.isVideo && !isVideoPlaybackSupported) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(Res.string.asset_detail_video_unsupported),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(Spacing.lg)
                            )
                            VideoUnavailableHelpAction()
                        }
                    }
                }
            }
            return@Box
        }
        // Cadena de calidad por zoom: Large llega por defecto; al ampliar más de
        // AUTO_ORIGINAL_SCALE se pide el original sin tocar nada. Sticky por
        // diseño (el mapa showOriginal no vuelve a false al reducir): el original
        // ya está en caché y bajar a Large solo desperdiciaría nitidez.
        val serverScaleChange: (Float) -> Unit = { newScale ->
            if (newScale >= AUTO_ORIGINAL_SCALE && !showOriginal) onZoomedPastThreshold()
            onScaleChange(newScale)
        }
        when {
            item.isVideo && isVideoPlaybackSupported && isCurrent &&
                !isTransitioning && videoPlayback != null -> {
                VideoPage(
                    playback = videoPlayback,
                    fillCrop = videoFillCrop,
                    onTap = onToggleChrome,
                    topInset = videoTopInset,
                    bottomInset = videoBottomInset
                )
            }
            item.isVideo -> {
                // Non-current pages and while a shared-element transition is
                // morphing the page bounds: render the still poster so Compose
                // can animate it cleanly. The live surface mounts only on the
                // current, settled page (its playback is non-null only there).
                AssetThumbnailImage(
                    item = item,
                    baseUrl = baseUrl,
                    size = "Large",
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
                if (!isVideoPlaybackSupported) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(Res.string.asset_detail_video_unsupported),
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        VideoUnavailableHelpAction()
                    }
                }
            }
            item.isLivePhoto && isVideoPlaybackSupported -> {
                LivePhotoPage(
                    item = item,
                    baseUrl = baseUrl,
                    showOriginal = showOriginal,
                    enabled = isCurrent && !isTransitioning,
                    authHeaders = authHeaders,
                    onScaleChange = serverScaleChange,
                    zoomEnabled = zoomEnabled,
                    contentScale = contentScale,
                    onTap = onToggleChrome,
                    badgeTopInset = badgeTopInset
                )
            }
            else -> {
                val largeUrl = "$baseUrl/api/assets/${item.id}/thumbnail?size=Large"
                val imageUrl = if (showOriginal) {
                    "$baseUrl/api/assets/${item.id}/content"
                } else largeUrl
                val smallUrl = "$baseUrl/api/assets/${item.id}/thumbnail?size=Small"
                ZoomablePagerImage(
                    model = imageUrl,
                    contentDescription = item.fileName,
                    onScaleChange = serverScaleChange,
                    zoomEnabled = zoomEnabled,
                    contentScale = contentScale,
                    onTap = onToggleChrome,
                    resetZoomTick = resetZoomTick,
                    memoryCacheKey = if (showOriginal) "$imageUrl|Original" else "$imageUrl|Large",
                    // Carga progresiva: mientras llega esta versión se pinta la
                    // inmediatamente menor, que la rejilla ya dejó en caché.
                    placeholderCacheKey = if (showOriginal) "$largeUrl|Large" else "$smallUrl|Small"
                )
            }
        }
      }
    }
}

/**
 * The current video inside a pager page: the bare [VideoSurface] plus a
 * transparent tap layer that toggles the viewer chrome. The surface itself adds
 * no gestures, so a horizontal drag falls through to the pager (swipe to the
 * next asset) and only the tap is consumed here. Aspect-fit by default so a
 * portrait clip fills and a landscape clip letterboxes; [fillCrop] zoom-fills
 * for the 1:1 info header. Playback (autoplay, position, controls) is owned by
 * the caller, which also paints the transport controls in the bottom chrome.
 */
@Composable
private fun VideoPage(
    playback: VideoPlayback,
    fillCrop: Boolean,
    onTap: () -> Unit,
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
    bottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    // The inset keeps the surface clear of the chrome on platforms where it
    // paints over Compose (iOS); zero elsewhere, so the surface is full-bleed
    // and the controls float over it.
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topInset, bottom = bottomInset)
    ) {
        // Con el vídeo caído la superficie se quita: en iOS se pinta encima de
        // Compose con fondo negro opaco y taparía el aviso.
        if (!playback.hasFailed) {
            VideoSurface(
                playback = playback,
                fillCrop = fillCrop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // isReady existía en la interfaz pero nadie lo leía en común: sin esto
        // un vídeo que aún bufferea parece una pantalla negra muerta.
        if (!playback.hasFailed && !playback.isReady) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = PhotonneColors.onScrimMuted,
                modifier = Modifier.align(Alignment.Center).size(32.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }
        )
        // Encima de la capa de toques para que el botón reciba el suyo. Sale
        // aunque el vídeo ya estuviera listo: un corte de red a mitad también
        // lo tumba.
        if (playback.hasFailed) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = stringResource(Res.string.asset_video_failed),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { playback.retry() }) {
                    Text(stringResource(Res.string.action_retry), color = Color.White)
                }
            }
        }
    }
}

/**
 * Floating transport row shown above the scrubber for the current video:
 * play/pause and the current / total time. Mirrors the native gallery, where
 * these float over the clip rather than living in a player chrome bar.
 */
@Composable
private fun VideoControlsRow(
    playback: VideoPlayback,
    muted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        IconButton(onClick = { playback.togglePlay() }) {
            Icon(
                imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playback.isPlaying) {
                    stringResource(Res.string.slideshow_pause)
                } else {
                    stringResource(Res.string.slideshow_play)
                },
                tint = Color.White
            )
        }
        IconButton(onClick = onToggleMute) {
            Icon(
                imageVector = if (muted) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = if (muted) {
                    stringResource(Res.string.asset_video_unmute)
                } else {
                    stringResource(Res.string.asset_video_mute)
                },
                tint = Color.White
            )
        }
        Text(
            text = "${formatClock(playback.positionMs)} / ${formatClock(playback.durationMs)}",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/**
 * The bottom thumbnail strip's stand-in while a video is current: a draggable
 * timeline. While the finger is down it shows the dragged position and holds it
 * (so the playhead ticker doesn't fight the drag); on release it seeks.
 */
@Composable
private fun VideoScrubber(
    playback: VideoPlayback,
    modifier: Modifier = Modifier
) {
    val duration = playback.durationMs.coerceAtLeast(1L)
    var dragValue by remember(playback) { mutableStateOf<Float?>(null) }
    val value = dragValue ?: (playback.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    Slider(
        value = value,
        onValueChange = {
            dragValue = it
            // Busca EN VIVO mientras se arrastra (antes solo al soltar, así que
            // el frame no seguía al dedo y frotar era a ciegas).
            playback.seekTo((it * duration).toLong())
        },
        onValueChangeFinished = {
            dragValue?.let { playback.seekTo((it * duration).toLong()) }
            dragValue = null
        },
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.md),
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
        )
    )
}

/** Formats a duration in milliseconds as m:ss (e.g. 0:07, 3:12). */
private fun formatClock(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

/** How a Live Photo's motion clip is currently playing, if at all. */
private enum class MotionPlay { None, Hold, TapOnce }

/**
 * A Live Photo still with two ways to bring it to life:
 *  - press-and-hold, mirroring iOS Photos: the looping clip plays for as long
 *    as the finger stays down ([MotionPlay.Hold]);
 *  - a tappable "Ver foto en movimiento" pill that plays the clip through
 *    exactly once, like a short video, then reverts to the still
 *    ([MotionPlay.TapOnce]) — the discoverable affordance.
 *
 * The zoomable still is always present; whichever trigger is active mounts the
 * motion clip on top, and the pill flips to an active "LIVE" badge while it
 * plays.
 *
 * The hold detector lives in its own [pointerInput] layered over the image.
 * It only claims the gesture once the press survives the system long-press
 * timeout without moving past touch slop, so quick taps, double-tap-zoom and
 * pinch still reach [ZoomablePagerImage] underneath. The pill is drawn above
 * that layer, so a tap on it never reaches the hold detector. While the still
 * is zoomed in the hold is off altogether: there the user is inspecting and
 * panning, and only the pill brings the photo to life.
 */
@Composable
private fun LivePhotoPage(
    item: TimelineItem,
    baseUrl: String,
    showOriginal: Boolean,
    enabled: Boolean,
    authHeaders: Map<String, String>,
    onScaleChange: (Float) -> Unit,
    zoomEnabled: Boolean = true,
    contentScale: ContentScale = ContentScale.Fit,
    onTap: (() -> Unit)? = null,
    badgeTopInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    var motionPlay by remember(item.id) { mutableStateOf(MotionPlay.None) }
    val playing = motionPlay != MotionPlay.None

    // The zoom/pan the user applied to the still, mirrored onto the clip so
    // playing a zoomed-in Live Photo doesn't snap back to 1x.
    var motionScale by remember(item.id) { mutableStateOf(1f) }
    var motionOffset by remember(item.id) { mutableStateOf(Offset.Zero) }

    // Stop playing the moment the page stops being the active/stable one.
    LaunchedEffect(enabled) {
        if (!enabled) motionPlay = MotionPlay.None
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val imageUrl = if (showOriginal) {
            "$baseUrl/api/assets/${item.id}/content"
        } else {
            "$baseUrl/api/assets/${item.id}/thumbnail?size=Large"
        }
        // The press-and-hold detector lives in the SAME modifier chain as the
        // zoom/pan/tap detectors (not a Box layered on top): overlapping a
        // separate pointerInput Box was shadowing the still's zoom gestures, so
        // pinch and double-tap did nothing on a Live Photo. Same node → all the
        // detectors cooperate and the still zooms like any other photo.
        // Con zoom no hay mantener pulsado: moverse por la foto ampliada lleva
        // pausas que lo disparaban sin querer.
        val holdModifier = if (enabled && motionScale <= 1f) {
            Modifier.pointerInput(item.id) {
                detectLivePhotoHold(
                    onHoldStart = { motionPlay = MotionPlay.Hold },
                    // Only the hold clears itself on release; a tap-once
                    // clip keeps playing until it reaches its end.
                    onHoldEnd = { if (motionPlay == MotionPlay.Hold) motionPlay = MotionPlay.None }
                )
            }
        } else {
            Modifier
        }
        ZoomablePagerImage(
            model = imageUrl,
            contentDescription = item.fileName,
            onScaleChange = onScaleChange,
            zoomEnabled = zoomEnabled,
            contentScale = contentScale,
            onTap = onTap,
            onTransformChange = { s, o -> motionScale = s; motionOffset = o },
            modifier = holdModifier
        )

        if (playing && enabled) {
            MotionPhotoPlayer(
                url = "$baseUrl/api/assets/${item.id}/motion",
                headers = authHeaders,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = motionScale
                        scaleY = motionScale
                        translationX = motionOffset.x
                        translationY = motionOffset.y
                    },
                loop = motionPlay == MotionPlay.Hold,
                onPlaybackEnded = { if (motionPlay == MotionPlay.TapOnce) motionPlay = MotionPlay.None }
            )
        }

        LivePhotoBadge(
            active = playing,
            // Idle: a tappable pill that plays the clip once. While playing it
            // just confirms "LIVE" (hold releases on lift; tap-once auto-reverts).
            label = stringResource(
                if (playing) Res.string.asset_live_badge else Res.string.asset_live_play
            ),
            onClick = if (enabled && !playing) {
                { motionPlay = MotionPlay.TapOnce }
            } else null,
            // El inset ya trae dentro el hueco del sistema: aplicar aquí el de la
            // status bar lo contaría dos veces.
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = Spacing.md, top = badgeTopInset)
        )
    }
}

/**
 * Detects a vertical drag and routes it by direction, without stealing the
 * HorizontalPager's left/right swipes or the zoom/pan gestures.
 *
 * Strategy: accumulate movement from the first touch; the first axis to cross
 * touch slop wins. If horizontal wins (or a second finger lands, i.e. a pinch),
 * we bow out and never consume, leaving the pager/zoom in control. If vertical
 * wins — and [isEnabled] still holds — we claim the gesture and lock its
 * direction (the sign at claim time): an upward drag opens the info panel, a
 * downward drag dismisses the viewer. Each dy is forwarded to [onDrag] with the
 * locked direction; the total is reported to [onRelease] on lift so the caller
 * can settle.
 */
private suspend fun PointerInputScope.detectVerticalDriveGesture(
    isEnabled: () -> Boolean,
    onDrag: (dy: Float, directionUp: Boolean) -> Unit,
    onRelease: (directionUp: Boolean, totalDragY: Float) -> Unit
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        var claimed = false
        var directionUp = false
        var accumX = 0f
        var accumY = 0f

        while (true) {
            val event = awaitPointerEvent()

            // A second finger means the user is pinching to zoom — never drive.
            if (event.changes.count { it.pressed } > 1) {
                if (claimed) onRelease(directionUp, accumY)
                return@awaitEachGesture
            }

            val change = event.changes.firstOrNull() ?: break
            val delta = change.positionChange()
            accumX += delta.x
            accumY += delta.y

            if (!claimed) {
                if (!isEnabled()) return@awaitEachGesture
                if (abs(accumX) > slop && abs(accumX) >= abs(accumY)) {
                    // Horizontal intent — hand off to the pager.
                    return@awaitEachGesture
                }
                if (abs(accumY) > slop && abs(accumY) > abs(accumX)) {
                    claimed = true
                    directionUp = accumY < 0
                }
            }

            if (claimed) {
                onDrag(delta.y, directionUp)
                change.consume()
            }

            if (event.changes.all { !it.pressed }) break
        }

        if (claimed) onRelease(directionUp, accumY)
    }
}

/**
 * Waits for a press that is held (without panning past touch slop) for the
 * system long-press timeout, fires [onHoldStart], then [onHoldEnd] once the
 * finger lifts or the gesture cancels. Never consumes the pointer, so the
 * underlying zoom/pan/tap detectors keep working.
 *
 * The timeout is the platform's long-press one (~400-500 ms), not a shorter
 * custom value: most drags start with a brief pause before the finger moves,
 * and a short gate read that pause as a hold.
 *
 * A second finger means the user is pinching, not holding: the gesture is
 * abandoned before it starts (and an already-running hold ends), otherwise
 * settling two fingers on the photo would play the clip instead of zooming.
 * Likewise, moving past touch slop once the hold is running ends it: the user
 * is now dragging (info panel, dismiss, pan), not watching the clip.
 */
private suspend fun PointerInputScope.detectLivePhotoHold(
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        var started = false

        try {
            // Hold gate: poll for the threshold while watching for movement.
            // withTimeout returns null-ish via cancellation if the finger
            // lifts/moves first, so we model it by hand with a deadline.
            val holdResult = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var totalPan = 0f
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.any { !it.pressed }) return@withTimeoutOrNull false
                    if (event.changes.count { it.pressed } > 1) return@withTimeoutOrNull false
                    totalPan += event.changes.sumOf { it.positionChange().getDistance().toDouble() }.toFloat()
                    if (totalPan > slop) return@withTimeoutOrNull false
                }
                @Suppress("UNREACHABLE_CODE")
                true
            }

            // Timed out *still pressed and steady* → treat as a hold.
            if (holdResult == null && down.pressed) {
                started = true
                onHoldStart()
            } else {
                return@awaitEachGesture
            }

            // Hold active: wait for release/cancel, or bail if a second finger
            // lands (the user switched to a pinch mid-hold) or the finger
            // starts dragging.
            var heldPan = 0f
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.all { !it.pressed }) break
                if (event.changes.count { it.pressed } > 1) break
                heldPan += event.changes.sumOf { it.positionChange().getDistance().toDouble() }.toFloat()
                if (heldPan > slop) break
            }
        } finally {
            if (started) onHoldEnd()
        }
    }
}

@Composable
private fun LivePhotoBadge(
    active: Boolean,
    modifier: Modifier = Modifier,
    label: String,
    onClick: (() -> Unit)? = null
) {
    // Vive DENTRO del pager (descendiente de la fuente de blur) → no puede
    // difuminar de verdad; cae al gris sólido de reserva. Es un badge, no un
    // menú, así que basta con unificar el color y va sin sombra.
    ChromePill(
        modifier = if (onClick != null) modifier.clickable(role = Role.Button, onClick = onClick) else modifier,
        elevation = 0.dp,
        baseColor = ViewerChromeColor,
        contentColor = PhotonneColors.onScrim
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Icon(
                imageVector = Icons.Outlined.MotionPhotosOn,
                contentDescription = null,
                tint = PhotonneColors.onScrim,
                modifier = Modifier.size(IconSize.sm)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PhotonneColors.onScrim
            )
        }
    }
}

@Composable
private fun AssetMetadataPanel(
    fallback: TimelineItem,
    detail: AssetDetail?,
    isLoading: Boolean,
    errorMessage: String?,
    baseUrl: String,
    mapTileApiKey: String?,
    faces: List<com.photonne.app.data.models.Face>,
    facesFailed: Boolean,
    samePersonAssets: List<com.photonne.app.data.models.PersonAsset>,
    sameDayAssets: List<com.photonne.app.data.models.PersonAsset>,
    /** False → description, date and tags are shown read-only (the server
     *  would reject the edit). */
    canEdit: Boolean,
    onEditDescription: () -> Unit,
    onEditDate: () -> Unit,
    onOpenFaces: () -> Unit,
    onOpenPerson: (personId: String) -> Unit,
    recognizedText: String?,
    objectLabels: List<String>,
    sceneLabels: List<String>,
    onSearchScene: (String) -> Unit,
    onSearchObject: (String) -> Unit,
    links: ViewerMetadataLinks,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    tagSuggestions: suspend () -> List<String>,
    onOpenAsset: (TimelineItem) -> Unit
) {
    val exif = detail?.exif
    // Scrolling is owned by the caller's container (the portrait collapsing
    // column or the landscape pane), so this is plain content.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Keep the content clear of the device's navigation bar at the
            // bottom, then add comfortable top/bottom breathing room so it
            // doesn't butt up against the asset above or the system buttons.
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Text(
            text = detail?.fileName ?: fallback.fileName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2
        )

        // Editable description + capture date — only for server-backed assets
        // (a local-only asset has no detail and can't be edited).
        if (detail != null && canEdit) {
            MetadataEditableRow(
                leadingIcon = null,
                label = stringResource(Res.string.asset_detail_description),
                value = detail.caption?.takeIf { it.isNotBlank() },
                placeholder = stringResource(Res.string.asset_detail_description_placeholder),
                onClick = onEditDescription
            )
            val captureDate = exif?.dateTaken ?: detail.fileCreatedAt
            MetadataEditableRow(
                leadingIcon = Icons.Outlined.DateRange,
                label = stringResource(Res.string.asset_detail_capture_date),
                value = formatInstant(captureDate.toString()),
                placeholder = "",
                onClick = onEditDate
            )
            links.onMonth?.let { onMonth ->
                MetadataActionRow(
                    leadingIcon = PhotonneIcons.Photos,
                    label = stringResource(Res.string.asset_detail_month_in_timeline),
                    onClick = { onMonth(captureDate) }
                )
            }
        } else if (detail != null) {
            // Solo lectura: mismos datos, sin la invitación a editarlos.
            detail.caption?.takeIf { it.isNotBlank() }?.let {
                MetadataRow(stringResource(Res.string.asset_detail_description), it)
            }
            val captureDate = exif?.dateTaken ?: detail.fileCreatedAt
            MetadataRow(
                stringResource(Res.string.asset_detail_capture_date),
                formatInstant(captureDate.toString())
            )
            links.onMonth?.let { onMonth ->
                MetadataActionRow(
                    leadingIcon = PhotonneIcons.Photos,
                    label = stringResource(Res.string.asset_detail_month_in_timeline),
                    onClick = { onMonth(captureDate) }
                )
            }
        } else {
            MetadataRow(stringResource(Res.string.asset_detail_created), formatInstant(fallback.fileCreatedAt.toString()))
        }

        // Technical EXIF as a 2-column grid of stat cells — placed ABOVE the
        // map so the headline numbers (resolution, size…) read first.
        val stats = buildList {
            val width = exif?.width ?: fallback.width
            val height = exif?.height ?: fallback.height
            if (width != null && height != null) {
                val megapixels = width.toLong() * height.toLong() / 1_000_000.0
                add(StatCell(icon = Icons.Outlined.AspectRatio, value = "${formatOneDecimal(megapixels)} MP", label = "$width × $height"))
            }
            add(StatCell(icon = Icons.Outlined.Storage, value = humanBytes(detail?.fileSize ?: fallback.fileSize), label = stringResource(Res.string.asset_detail_size)))
            exif?.iso?.let { add(StatCell(icon = Icons.Outlined.Iso, value = "ISO $it", label = stringResource(Res.string.asset_detail_iso))) }
            exif?.aperture?.let { add(StatCell(icon = Icons.Outlined.Camera, value = "f/$it", label = stringResource(Res.string.asset_detail_aperture))) }
            exif?.shutterSpeed?.let { add(StatCell(icon = Icons.Outlined.ShutterSpeed, value = formatShutter(it), label = stringResource(Res.string.asset_detail_shutter))) }
            exif?.focalLength?.let { add(StatCell(icon = Icons.Outlined.CenterFocusStrong, value = "${it.roundToInt()} mm", label = stringResource(Res.string.asset_detail_focal_length))) }
        }
        ExifGrid(stats)

        exif?.cameraDisplay?.let {
            val model = exif.cameraModel
            val onCamera = links.onCamera
            MetadataInfoRow(
                leadingIcon = Icons.Outlined.PhotoCamera,
                label = stringResource(Res.string.asset_detail_camera),
                value = it,
                onClick = if (onCamera != null && !model.isNullOrBlank()) {
                    { onCamera(exif.cameraMake, model) }
                } else null,
                clickLabel = stringResource(Res.string.asset_detail_camera_photos)
            )
        }

        // Location: a cropped map centred exactly on the point (now below EXIF).
        val lat = exif?.latitude
        val lon = exif?.longitude
        if (lat != null && lon != null) {
            formatPlaceName(exif.placeName, exif.placeCountryCode)?.let { place ->
                val placeId = exif.placeId
                val onPlace = links.onPlace
                val placePhotos = stringResource(Res.string.asset_detail_place_photos)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = if (onPlace != null && placeId != null) {
                        Modifier.clickable(role = Role.Button, onClickLabel = placePhotos) { onPlace(placeId, exif.placeName ?: place) }
                    } else Modifier
                ) {
                    Icon(
                        imageVector = PhotonneIcons.Location,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(IconSize.md)
                    )
                    Text(
                        text = place,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            LocationMap(
                latitude = lat,
                longitude = lon,
                tileApiKey = mapTileApiKey,
                onOpenMap = links.onMap?.let { open -> { open(lat, lon) } }
            )
        }

        // Detected faces — thumbnails inline; tapping the card opens the full
        // faces sheet. Nothing while they load or when the asset has none (the
        // overflow menu still reaches the sheet); the plain row only comes back
        // if the request failed, so the sheet stays reachable from here.
        if (detail != null && faces.isNotEmpty()) {
            FacesSection(
                faces = faces,
                baseUrl = baseUrl,
                onOpenFaces = onOpenFaces,
                onOpenPerson = onOpenPerson
            )
        } else if (detail != null && facesFailed) {
            MetadataActionRow(
                leadingIcon = Icons.Outlined.Face,
                label = stringResource(Res.string.asset_detail_view_faces),
                onClick = onOpenFaces
            )
        }

        // Editable tags: auto tags fixed, user tags removable, plus "+ Añadir".
        if (detail != null && canEdit) {
            EditableTagsSection(
                userTags = detail.userTags,
                autoTags = detail.autoTags,
                onTagClick = links.onTag,
                onAddTag = onAddTag,
                onRemoveTag = onRemoveTag,
                tagSuggestions = tagSuggestions
            )
        } else if (detail != null) {
            val onTag = links.onTag
            if (onTag != null && (detail.autoTags.isNotEmpty() || detail.userTags.isNotEmpty())) {
                // Solo lectura, pero cada etiqueta sigue llevando a sus fotos.
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        stringResource(Res.string.asset_detail_tags_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        detail.autoTags.forEach { tag ->
                            TagChip(label = autoTagLabel(tag), onRemove = null, onClick = { onTag(tag) })
                        }
                        detail.userTags.forEach { tag -> TagChip(label = tag, onRemove = null, onClick = { onTag(tag) }) }
                    }
                }
            } else {
                val tags = detail.autoTags.map { autoTagLabel(it) } + detail.userTags
                if (tags.isNotEmpty()) {
                    MetadataRow(stringResource(Res.string.asset_detail_tags_label), tags.joinToString(", "))
                }
            }
        } else {
            // Sin detalle no se sabe cuáles son automáticas: se traducen las que
            // coinciden con el enum del servidor y el resto sale tal cual.
            val tags = fallback.tags.map { autoTagLabel(it) }
            if (tags.isNotEmpty()) {
                MetadataRow(stringResource(Res.string.asset_detail_tags_label), tags.joinToString(", "))
            }
        }

        // Lo que ha visto la IA. Cada sección solo aparece si hay algo: se
        // carga perezosamente al abrir el panel y nunca bloquea lo de arriba.
        if (detail != null) {
            recognizedText?.let { RecognizedTextSection(text = it) }
            if (sceneLabels.isNotEmpty()) {
                AiLabelsSection(
                    title = stringResource(Res.string.asset_ai_scenes),
                    labels = sceneLabels,
                    onClick = onSearchScene
                )
            }
            if (objectLabels.isNotEmpty()) {
                AiLabelsSection(
                    title = stringResource(Res.string.asset_ai_objects),
                    labels = objectLabels,
                    onClick = onSearchObject
                )
            }
        }

        detail?.folderPath?.let { path ->
            val folderId = detail.folderId
            val onFolder = links.onFolder
            if (onFolder != null && folderId != null) {
                MetadataInfoRow(
                    leadingIcon = PhotonneIcons.Folder,
                    label = stringResource(Res.string.asset_detail_folder),
                    value = path,
                    onClick = { onFolder(folderId) },
                    clickLabel = stringResource(Res.string.asset_detail_open_folder)
                )
            } else {
                MetadataRow(stringResource(Res.string.asset_detail_folder), path)
            }
        }

        // Related assets: more of the same people, then more from the same day.
        if (samePersonAssets.isNotEmpty()) {
            RelatedAssetsRow(
                title = stringResource(Res.string.asset_detail_same_people),
                items = samePersonAssets,
                baseUrl = baseUrl,
                onOpenAsset = onOpenAsset
            )
        }
        if (sameDayAssets.isNotEmpty()) {
            RelatedAssetsRow(
                title = stringResource(Res.string.asset_detail_same_day),
                items = sameDayAssets,
                baseUrl = baseUrl,
                onOpenAsset = onOpenAsset
            )
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(20.dp).padding(Spacing.sm))
            }
        }
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private data class StatCell(val icon: ImageVector, val value: String, val label: String)

/** Numeric EXIF laid out as cards, two per row. */
@Composable
private fun ExifGrid(cells: List<StatCell>) {
    if (cells.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        cells.chunked(2).forEach { rowCells ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                rowCells.forEach { cell ->
                    ExifStatCard(cell = cell, modifier = Modifier.weight(1f))
                }
                if (rowCells.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ExifStatCard(cell: StatCell, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = cell.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.md)
            )
            Column {
                Text(
                    text = cell.value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = cell.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Detected faces as a horizontal strip of circular thumbnails. The whole
 * section is tappable (and a trailing chevron makes that obvious) so it opens
 * the full faces sheet where the user assigns/edits people. Cada cara con
 * persona asignada abre esa persona; la hoja queda para editar.
 */
@Composable
private fun FacesSection(
    faces: List<com.photonne.app.data.models.Face>,
    baseUrl: String,
    onOpenFaces: () -> Unit,
    onOpenPerson: (personId: String) -> Unit
) {
    Surface(
        onClick = onOpenFaces,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Face,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.md)
                )
                Text(
                    text = pluralStringResource(Res.plurals.asset_detail_faces_count, faces.size, faces.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = PhotonneIcons.Chevron,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.md)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(faces, key = { _, f -> f.id }) { _, face ->
                    // Una cara con persona lleva a esa persona; sin persona,
                    // a la hoja de caras, que es donde se asigna.
                    val personId = face.personId
                    AsyncImage(
                        model = "$baseUrl/api/faces/${face.id}/thumbnail",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable (role = Role.Button) {
                                if (personId != null) onOpenPerson(personId) else onOpenFaces()
                            }
                    )
                }
            }
        }
    }
}

/**
 * Tag chips: ML/auto tags first (fixed, no remove), then user tags (each with
 * an ✕ to remove), then a "+ Añadir" chip that opens a small add dialog.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun EditableTagsSection(
    userTags: List<String>,
    autoTags: List<String>,
    onTagClick: ((String) -> Unit)?,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    tagSuggestions: suspend () -> List<String>
) {
    var showAddDialog by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(Res.string.asset_detail_tags_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            autoTags.forEach { tag ->
                TagChip(label = autoTagLabel(tag), onRemove = null, onClick = onTagClick?.let { { it(tag) } })
            }
            userTags.forEach { tag ->
                TagChip(label = tag, onRemove = { onRemoveTag(tag) }, onClick = onTagClick?.let { { it(tag) } })
            }
            AddTagChip(onClick = { showAddDialog = true })
        }
    }
    if (showAddDialog) {
        AddTagDialog(
            existingTags = userTags,
            loadSuggestions = tagSuggestions,
            onDismiss = { showAddDialog = false },
            onConfirm = { value ->
                showAddDialog = false
                onAddTag(value)
            }
        )
    }
}

/**
 * Texto reconocido en la foto (OCR), copiable. Si es largo se muestra recortado
 * con "Ver todo": un ticket o una captura pueden traer cientos de líneas.
 */
@Composable
private fun RecognizedTextSection(text: String) {
    var expanded by remember(text) { mutableStateOf(false) }
    val isLong = remember(text) {
        text.length > RECOGNIZED_TEXT_COLLAPSED_CHARS ||
            text.count { it == '\n' } >= RECOGNIZED_TEXT_COLLAPSED_LINES
    }
    val clipboard = LocalClipboardManager.current
    val snackbar = LocalSnackbarController.current
    val copiedMessage = stringResource(Res.string.asset_detail_text_copied)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.asset_detail_text_title),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                clipboard.setText(AnnotatedString(text))
                snackbar?.show(copiedMessage)
            }) {
                Icon(
                    PhotonneIcons.Copy,
                    contentDescription = stringResource(Res.string.asset_detail_text_copy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.md)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (expanded || !isLong) Int.MAX_VALUE else RECOGNIZED_TEXT_COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis
        )
        if (isLong) {
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    stringResource(
                        if (expanded) Res.string.asset_detail_text_less
                        else Res.string.asset_detail_text_more
                    )
                )
            }
        }
    }
}

private const val RECOGNIZED_TEXT_COLLAPSED_LINES = 4
private const val RECOGNIZED_TEXT_COLLAPSED_CHARS = 240

/** Escenas u objetos como chips; tocar uno abre la búsqueda filtrada por él. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AiLabelsSection(title: String, labels: List<String>, onClick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            labels.forEach { label ->
                Surface(
                    onClick = { onClick(label) },
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TagChip(label: String, onRemove: (() -> Unit)?, onClick: (() -> Unit)? = null) {
    val tagPhotos = stringResource(Res.string.asset_detail_tag_photos, label)
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        // El nombre lleva a sus fotos; la ✕, si la hay, sigue siendo su propio botón.
        modifier = if (onClick != null) {
            Modifier.clip(PillShape).clickable(role = Role.Button, onClickLabel = tagPhotos, onClick = onClick)
        } else Modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = if (onRemove != null) 6.dp else 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (onRemove != null) {
                Icon(
                    imageVector = PhotonneIcons.Close,
                    contentDescription = "${stringResource(Res.string.action_remove)} $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        // Zona táctil de 28 dp; el glifo se queda en 16 con el padding.
                        .size(28.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .clickable (role = Role.Button) { onRemove() }
                        .padding(6.dp)
                )
            }
        }
    }
}

@Composable
private fun AddTagChip(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Icon(
                imageVector = PhotonneIcons.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(IconSize.sm)
            )
            Text(
                text = stringResource(Res.string.asset_detail_tag_add),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * Texto de una etiqueta automática (enum `AssetTagType` del servidor, que llega
 * con su nombre en inglés: "LivePhoto", "HDR"…). Lo que no sea del enum —una
 * etiqueta de usuario en el fallback sin detalle— se devuelve tal cual.
 */
@Composable
private fun autoTagLabel(tag: String): String = when (tag.lowercase()) {
    "livephoto" -> stringResource(Res.string.asset_auto_tag_live_photo)
    "burst" -> stringResource(Res.string.asset_auto_tag_burst)
    "panorama" -> stringResource(Res.string.asset_auto_tag_panorama)
    "screenshot" -> stringResource(Res.string.asset_auto_tag_screenshot)
    "hdr" -> stringResource(Res.string.asset_auto_tag_hdr)
    "portrait" -> stringResource(Res.string.asset_auto_tag_portrait)
    "motionphotopart" -> stringResource(Res.string.asset_auto_tag_motion_part)
    else -> tag
}

/** Máximo de sugerencias bajo el campo: más no caben sin tapar el teclado. */
private const val TAG_SUGGESTION_LIMIT = 6

/**
 * "Añadir etiqueta": un campo y sus sugerencias, en hoja como el resto de
 * formularios de un campo (descripción, renombrar). Antes era un AlertDialog
 * con dos TextButton, en la misma pantalla que la hoja de la descripción.
 */
@OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class
)
@Composable
private fun AddTagDialog(
    existingTags: List<String>,
    loadSuggestions: suspend () -> List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    // Las etiquetas propias (GET /api/tags) se piden al abrir y se filtran al
    // teclear; tocar una la añade directamente, sin reescribirla.
    var known by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) { known = loadSuggestions() }
    val suggestions = remember(text, known, existingTags) {
        val query = text.trim()
        known.asSequence()
            .filter { candidate -> existingTags.none { it.equals(candidate, ignoreCase = true) } }
            .filter { query.isEmpty() || it.contains(query, ignoreCase = true) }
            .filterNot { it.equals(query, ignoreCase = true) }
            .take(TAG_SUGGESTION_LIMIT)
            .toList()
    }
    // Foco inicial en el campo: la hoja existe para escribirlo.
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            SheetHeader(stringResource(Res.string.asset_detail_tag_dialog_title))
            androidx.compose.material3.OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                    if (text.isNotBlank()) onConfirm(text)
                }),
                placeholder = { Text(stringResource(Res.string.asset_detail_tag_placeholder)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
            )
            if (suggestions.isNotEmpty()) {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    suggestions.forEach { suggestion ->
                        androidx.compose.material3.SuggestionChip(
                            onClick = { onConfirm(suggestion) },
                            label = { Text(suggestion) }
                        )
                    }
                }
            }
            SheetActions {
                CompactSecondaryButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = onDismiss
                )
                CompactPrimaryButton(
                    label = stringResource(Res.string.asset_detail_tag_add),
                    onClick = { onConfirm(text) },
                    enabled = text.isNotBlank()
                )
            }
        }
    }
}

/**
 * A labelled horizontal strip of related-asset thumbnails (e.g. "Mismas
 * personas", "Mismo día"). Tapping a thumbnail opens that asset.
 */
@Composable
private fun RelatedAssetsRow(
    title: String,
    items: List<com.photonne.app.data.models.PersonAsset>,
    baseUrl: String,
    onOpenAsset: (TimelineItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            itemsIndexed(items, key = { _, a -> a.id }) { _, asset ->
                val item = asset.toTimelineItem()
                AssetThumbnailImage(
                    item = item,
                    baseUrl = baseUrl,
                    size = "Small",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable (role = Role.Button) { onOpenAsset(item) }
                )
            }
        }
    }
}

/** A tappable card (description, capture date) that opens an edit dialog. */
@Composable
private fun MetadataEditableRow(
    leadingIcon: ImageVector?,
    label: String,
    value: String?,
    placeholder: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.md)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = value ?: placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = PhotonneIcons.Edit,
                contentDescription = stringResource(Res.string.action_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.chip)
            )
        }
    }
}

/** A non-interactive labelled card (e.g. camera). */
@Composable
private fun MetadataInfoRow(
    leadingIcon: ImageVector,
    label: String,
    value: String,
    /** Leads to the photos that share this detail; null = plain info. */
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .let { if (onClick != null) it.clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick) else it },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.md)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            if (onClick != null) {
                Icon(
                    imageVector = PhotonneIcons.Chevron,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(IconSize.md)
                )
            }
        }
    }
}

/** A tappable navigation card (e.g. faces) with a trailing chevron. */
@Composable
private fun MetadataActionRow(leadingIcon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.md)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = PhotonneIcons.Chevron,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(IconSize.md)
            )
        }
    }
}

/**
 * A cropped map centred exactly on [latitude]/[longitude] with the pin in
 * the dead centre. With the server's CARTO key it uses the same tiles as the
 * Map page (dark or light following the app theme, at @2x); without it, OSM. The tiles are laid out as an adjacent grid (Column of Rows)
 * — so the layout itself guarantees they meet edge-to-edge with no seam — sized
 * with requiredSize so the box constraints don't clip the grid (which once
 * blanked the map), anchored top-left with an unbounded wrapContentSize, and
 * the WHOLE grid is shifted by a single offset to centre the point.
 */
@Composable
private fun LocationMap(
    latitude: Double,
    longitude: Double,
    tileApiKey: String?,
    /** The app's own map; null → an external map, as before. */
    onOpenMap: (() -> Unit)? = null
) {
    val mapsUrl = "https://www.google.com/maps/?q=$latitude,$longitude"
    val useCarto = !tileApiKey.isNullOrBlank()
    val darkTiles = useCarto && MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tileTemplate = remember(darkTiles, tileApiKey) {
        if (useCarto) cartoTileTemplate(darkTiles, tileApiKey).replace(".png", "@2x.png")
        else OSM_TILE_TEMPLATE
    }
    val density = LocalDensity.current
    val n = 1 shl MAP_ZOOM
    val worldX = (longitude + 180.0) / 360.0 * n
    val latRad = latitude * PI / 180.0
    val worldY = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
    val centerTileX = floor(worldX).toInt()
    val centerTileY = floor(worldY).toInt()
    val fracX = worldX - centerTileX
    val fracY = worldY - centerTileY

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            stringResource(Res.string.asset_metadata_location),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(MAP_HEIGHT_DP)
                .clip(MaterialTheme.shapes.large)
                .background(
                    when {
                        !useCarto -> MaterialTheme.colorScheme.surfaceVariant
                        darkTiles -> MapBackgroundDark
                        else -> MapBackgroundLight
                    }
                )
                .clickable (role = Role.Button) { if (onOpenMap != null) onOpenMap() else openExternalUrl(mapsUrl) }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tilePx = with(density) { MAP_TILE_DP.toPx() }
                val boxWpx = with(density) { maxWidth.toPx() }
                val boxHpx = with(density) { maxHeight.toPx() }
                // Tiles needed on each side of the centre tile to cover the box.
                val halfX = ceil(boxWpx / 2f / tilePx).toInt() + 1
                val halfY = ceil(boxHpx / 2f / tilePx).toInt() + 1
                // Single shift so the exact point lands at the box centre.
                val gridOffsetX = (boxWpx / 2.0 - (halfX + fracX) * tilePx).roundToInt()
                val gridOffsetY = (boxHpx / 2.0 - (halfY + fracY) * tilePx).roundToInt()
                Column(
                    modifier = Modifier
                        // Anchor the oversized grid at the top-left: otherwise
                        // Compose centres a child larger than its constraints,
                        // that centring stacks on top of gridOffset and the map
                        // shows the wrong spot (and a blank band at the bottom
                        // or right when the point sits past mid-tile).
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredSize(
                            width = MAP_TILE_DP * (2 * halfX + 1),
                            height = MAP_TILE_DP * (2 * halfY + 1)
                        )
                        .offset { IntOffset(gridOffsetX, gridOffsetY) }
                ) {
                    for (dy in -halfY..halfY) {
                        Row {
                            for (dx in -halfX..halfX) {
                                val tileX = (((centerTileX + dx) % n) + n) % n
                                val tileY = (centerTileY + dy).coerceIn(0, n - 1)
                                val subdomain = "abcd"[(tileX + tileY) % 4]
                                AsyncImage(
                                    model = tileTemplate
                                        .replace("{s}", subdomain.toString())
                                        .replace("{z}", MAP_ZOOM.toString())
                                        .replace("{x}", tileX.toString())
                                        .replace("{y}", tileY.toString()),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(MAP_TILE_DP)
                                )
                            }
                        }
                    }
                }
            }
            // Condición de uso de las teselas: atribución sobre el mapa.
            MapAttribution(
                text = stringResource(
                    if (useCarto) Res.string.map_attribution else Res.string.map_attribution_osm
                ),
                modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.sm)
            )
            Icon(
                imageVector = PhotonneIcons.MapPin,
                contentDescription = stringResource(Res.string.asset_metadata_open_map),
                tint = MapPinColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-15).dp)
                    .size(34.dp)
            )
            // Bottom bar inside the card: coordinates on the left, the
            // "open in maps" action on the right.
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(Spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(PhotonneColors.scrimMedium, shape = MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 6.dp, vertical = Spacing.xxs)
                ) {
                    Text(
                        text = formatGps(latitude, longitude),
                        color = PhotonneColors.onScrim,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Row(
                    modifier = Modifier
                        // Altura táctil mínima razonable para un chip de acción.
                        .heightIn(min = 36.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(PhotonneColors.scrimMedium)
                        .clickable (role = Role.Button) { openExternalUrl(mapsUrl) }
                        .padding(horizontal = 10.dp, vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Icon(
                        imageVector = PhotonneIcons.Location,
                        contentDescription = null,
                        tint = PhotonneColors.onScrim,
                        modifier = Modifier.size(IconSize.sm)
                    )
                    Text(
                        text = stringResource(Res.string.asset_action_open_in_maps),
                        color = PhotonneColors.onScrim,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

/**
 * Zoom a partir del cual el visor pide el original por sí solo (punto 23).
 * 2x es donde la versión Large (2048 px de lado) empieza a verse blanda en
 * una pantalla de móvil actual; por debajo no se distingue del original.
 */
private const val AUTO_ORIGINAL_SCALE = 2f

private const val MAP_ZOOM = 16
private const val OSM_TILE_TEMPLATE = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
private val MAP_TILE_DP = 180.dp
private val MAP_HEIGHT_DP = 200.dp

private fun formatOneDecimal(value: Double): String =
    ((value * 10).roundToInt() / 10.0).toString()

private fun formatShutter(seconds: Double): String =
    if (seconds >= 1.0) "${formatOneDecimal(seconds)} s"
    else "1/${(1.0 / seconds).roundToInt()} s"

private fun formatGps(lat: Double, lon: Double): String {
    fun round5(value: Double): String {
        val rounded = (value * 100000).toLong() / 100000.0
        return rounded.toString()
    }
    return "${round5(lat)}, ${round5(lon)}"
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

// Reutiliza el formateador compartido (separador según configuración regional)
// en lugar del "." a fuego que llevaba la copia local.

/**
 * Fecha localizada ("17 sept 2026 12:33") en vez del ISO crudo
 * "2026-09-17 12:33:11" que imprimía antes. Si el texto no parsea (metadatos
 * rotos), se enseña tal cual: peor es esconderlo.
 */
private fun formatInstant(iso: String): String =
    runCatching {
        formatCaptureDateTime(kotlin.time.Instant.parse(iso))
    }.getOrElse {
        iso.substringBefore('.').removeSuffix("Z").replace('T', ' ')
    }

/**
 * Fecha de captura localizada ("12 jun 2024 18:42"). Las fechas de captura son
 * hora de pared naíf etiquetada como UTC (ver captureLocalDateTime): se leen en
 * UTC y se re-anclan a la zona del sistema solo para que el formateador de la
 * plataforma, que pinta en zona local, devuelva esa misma hora sin desplazarla.
 */
private fun formatCaptureDateTime(instant: kotlin.time.Instant): String =
    com.photonne.app.ui.settings.formatProfileDateTime(
        instant.captureLocalDateTime().toInstant(TimeZone.currentSystemDefault())
    )

private fun authHeadersFor(tokenStorage: TokenStorage): Map<String, String> {
    val token = tokenStorage.getAccessToken().orEmpty()
    return if (token.isBlank()) emptyMap() else mapOf("Authorization" to "Bearer $token")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlideshowControls(
    isPaused: Boolean,
    hazeState: HazeState? = null,
    intervalSec: Int,
    onTogglePause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSetInterval: (Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Misma cápsula de cristal que el resto del cromo del visor; es hermana
    // del pager, así que difumina la foto de verdad.
    ChromePill(
        modifier = modifier,
        hazeState = hazeState,
        elevation = ChromeElevation.nav,
        baseColor = ViewerChromeColor,
        contentColor = PhotonneColors.onScrim
    ) {
        Row(
            // Misma altura vertical que el resto de cápsulas flotantes.
            modifier = Modifier
                .height(CompactNavBarContentHeight)
                .padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            IconButton(onClick = onTogglePause) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = stringResource(
                        if (isPaused) Res.string.slideshow_play else Res.string.slideshow_pause
                    ),
                    tint = Color.White
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(Res.string.slideshow_previous),
                    tint = Color.White
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = stringResource(Res.string.slideshow_next),
                    tint = Color.White
                )
            }
            listOf(3, 5, 10).forEach { sec ->
                FilterChip(
                    selected = intervalSec == sec,
                    onClick = { onSetInterval(sec) },
                    label = { Text("${sec}s") }
                )
            }
            IconButton(onClick = onExit) {
                Icon(
                    PhotonneIcons.Close,
                    contentDescription = stringResource(Res.string.slideshow_exit),
                    tint = Color.White
                )
            }
        }
    }
}

/**
 * Horizontal thumbnail strip that sits above [AssetActionsBottomBar], separada de
 * él por [ChromeGap]. La tira no tiene cuerpo propio: solo ocluyen las miniaturas,
 * y la foto se ve entre sus huecos. Lo que sí son es opacas — ver la rampa de
 * escala más abajo.
 *
 * The strip's scroll position is driven by the pager (not the user) so the
 * centered slot stays aligned with the currently visible photo while the
 * user swipes. Each slot scales based on its continuous distance from
 * `pagerState.currentPage + currentPageOffsetFraction`, producing the
 * iOS/Android-style grow/shrink animation as items move through the center.
 */
@Composable
private fun AssetThumbnailStrip(
    items: List<TimelineItem>,
    pagerState: PagerState,
    baseUrl: String,
    onThumbnailClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val stripState = rememberLazyListState()
    val density = LocalDensity.current
    // Narrow slots pack the strip densely and let a single drag travel across
    // many photos, so long-distance scrubbing feels fluid. A small gap keeps
    // neighbours visually separated; the per-item pitch (slot + gap) is what
    // the pager<->strip sync uses to convert between scroll offset and pages.
    val slotWidth = 34.dp
    val itemSpacing = 2.dp
    val slotWidthPx = with(density) { slotWidth.toPx() }
    val pitchPx = slotWidthPx + with(density) { itemSpacing.toPx() }

    // Pager and strip share one continuous position. Either side can drive,
    // but never both: while the user is dragging the strip we forward its
    // scroll to the pager; otherwise the pager's swipe drives the strip.
    // Gating on interactionSource (rather than isScrollInProgress) avoids
    // counting our own programmatic scrollToItem calls as user input.
    val stripDragged by stripState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(pagerState, items.size, pitchPx) {
        if (items.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            pagerState.currentPage + pagerState.currentPageOffsetFraction
        }.collect { pos ->
            if (stripDragged) return@collect
            val safe = pos.coerceIn(0f, items.lastIndex.toFloat())
            val baseIndex = floor(safe).toInt().coerceIn(0, items.lastIndex)
            val offset = ((safe - baseIndex) * pitchPx).toInt().coerceAtLeast(0)
            stripState.scrollToItem(baseIndex, offset)
        }
    }

    LaunchedEffect(stripState, items.size, pitchPx) {
        if (items.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            stripState.firstVisibleItemIndex to stripState.firstVisibleItemScrollOffset
        }.collect { (idx, offset) ->
            if (!stripDragged) return@collect
            val pos = (idx + offset / pitchPx).coerceIn(0f, items.lastIndex.toFloat())
            // Scrubbing the strip should make the main photo SNAP to whichever
            // asset is nearest the centre — not slide with a fractional offset
            // the way a finger swipe does. So we forward only the integer page
            // (offset 0) and fire just when it changes, leaving the filmstrip
            // itself to scroll continuously under the finger.
            val targetPage = pos.roundToInt().coerceIn(0, items.lastIndex)
            if (targetPage != pagerState.currentPage) {
                pagerState.scrollToPage(targetPage, 0f)
            }
        }
    }

    // Read only inside graphicsLayer below: the position changes every frame
    // of a swipe, and reading it during composition recomposed every visible
    // thumbnail on every frame. In the layer block only drawing is redone.
    val continuousPos: () -> Float = remember(pagerState) {
        { pagerState.currentPage + pagerState.currentPageOffsetFraction }
    }

    BoxWithConstraints(modifier = modifier) {
        // contentPadding centers the first/last item: with slot S and
        // viewport V, side padding = (V - S) / 2 lets index 0 sit dead
        // center when stripState scroll is 0.
        val sidePadding = ((maxWidth - slotWidth) / 2).coerceAtLeast(0.dp)
        // Centre slot peaks at this scale; the surrounding vertical padding is
        // sized to fit it so the enlarged thumbnail isn't clipped top/bottom.
        val centerScale = 1.5f
        val verticalPadding = 10.dp
        // How far the centred thumbnail bulges past its slot on each side. We
        // translate the neighbours outward by this much so the bigger centre
        // parts them aside instead of overlapping them.
        val centerBulgePx = (centerScale - 1f) * slotWidthPx / 2f
        LazyRow(
            state = stripState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            contentPadding = PaddingValues(
                start = sidePadding,
                end = sidePadding,
                top = verticalPadding,
                bottom = verticalPadding
            )
        ) {
            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .height(slotWidth)
                        // Sin rampa de alpha: la escala ya marca cuál es la actual.
                        // Atenuar las vecinas al 55% dejaba ver la foto a través de
                        // ellas, y una miniatura translúcida sobre otra imagen se
                        // lee como suciedad, no como profundidad.
                        .graphicsLayer {
                            val signed = index - continuousPos()
                            val proximity = 1f - abs(signed).coerceIn(0f, 1f)
                            // High min scale keeps off-centre slots nearly
                            // touching, while the centred slot grows well past
                            // its box so the current asset reads as clearly
                            // larger than the rest.
                            val scale = lerp(0.94f, centerScale, proximity)
                            scaleX = scale
                            scaleY = scale
                            // Push each side rigidly away from the centre by the
                            // bulge so the grown centre opens a gap instead of
                            // covering its neighbours; clamped to ±1 slot it
                            // tapers smoothly mid-scrub.
                            translationX = signed.coerceIn(-1f, 1f) * centerBulgePx
                        }
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(PhotonneColors.scrimLight)
                        .clickable (role = Role.Button) { onThumbnailClick(index) }
                ) {
                    AssetThumbnailImage(
                        item = item,
                        baseUrl = baseUrl,
                        size = "Small",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Color base del cromo del visor: la misma base oscura del cristal que usan las
 * demás cápsulas ([ChromeBaseGrayDark]), pero fijada en ambos temas y no por
 * tema. El visor va blanco sobre la foto, así que en claro no puede coger el gris
 * claro del tema (borraría los iconos); y en oscuro tiene que ser este gris (no
 * un near-black) para destacar sobre una foto oscura, como la nav principal.
 */
private val ViewerChromeColor = ChromeBaseGrayDark

/** Aire entre el asset y el cromo flotante, y entre las piezas del cromo. */
private val ChromeGap = 12.dp

/**
 * Una cápsula del cromo superior del visor: cristal esmerilado sobre la foto,
 * ceñida a sus iconos. Transparente + fondo de blur, con el gris base fijado
 * OSCURO en ambos temas ([ViewerChromeColor]) porque el contenido va en blanco.
 */
@Composable
internal fun ViewerChromeCapsule(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ChromePill(
        modifier = modifier,
        hazeState = hazeState,
        elevation = ChromeElevation.nav,
        baseColor = ViewerChromeColor,
        contentColor = PhotonneColors.onScrim
    ) {
        content()
    }
}

/**
 * Fecha y lugar junto a Atrás en la cápsula superior del visor: dos líneas
 * cortas, con elipsis. Todo el bloque es un botón que abre el panel de info.
 */
@Composable
private fun ViewerDatePlaceLabel(
    date: String,
    place: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(Res.string.asset_detail_open_info),
                onClick = onClick
            )
            .padding(start = Spacing.xs, end = Spacing.lg, top = Spacing.xs, bottom = Spacing.xs),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = date,
            style = MaterialTheme.typography.titleSmall,
            color = PhotonneColors.onScrim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (place != null) {
            Text(
                text = place,
                style = MaterialTheme.typography.bodySmall,
                color = PhotonneColors.onScrimMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetActionsBottomBar(
    actions: List<ViewerAction>,
    hazeState: HazeState? = null,
    showOverflow: Boolean,
    onShowOverflowChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Cápsula flotante, misma geometría que la nav y que la barra de selección:
    // el inset y los márgenes van *fuera* de la Surface, que es lo que la despega
    // de los bordes en vez de pintar el fondo por detrás del inset.
    //
    // El color sí es propio del visor y no `surfaceContainer`: aquí el cromo es
    // blanco sobre la foto, y el token del tema es un gris claro en modo claro
    // (LightColors no lo fija, así que se queda en el gris de Material) — una
    // cápsula clara dejaría los iconos blancos invisibles y pelearía con la barra
    // superior, que sigue siendo blanca sobre velo.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = FloatingNavBarHorizontalMargin,
                end = FloatingNavBarHorizontalMargin,
                bottom = FloatingNavBarBottomMargin
            ),
        // Cápsula compacta y ceñida a sus iconos, centrada, en vez de ocupar todo
        // el ancho: como el asset ya no lleva nada apoyado encima, no hace falta
        // que la barra abarque la pantalla.
        contentAlignment = Alignment.Center
    ) {
        ChromePill(
            hazeState = hazeState,
            elevation = ChromeElevation.nav,
            baseColor = ViewerChromeColor,
            contentColor = PhotonneColors.onScrim
        ) {
        Row(
            // Misma altura vertical que la nav / barra de selección: todas las
            // cápsulas flotantes miden igual en vertical y solo cambian de ancho
            // según sus ítems. Ceñida a los iconos (sin fillMaxWidth).
            modifier = Modifier
                .height(CompactNavBarContentHeight)
                .padding(horizontal = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ViewerActionButtons(
                actions = actions,
                showOverflow = showOverflow,
                onShowOverflowChange = onShowOverflowChange
            )
        }
        }
    }
}

/** What a key does in the viewer; see the shortcuts in [AssetDetailScreen]. */
internal enum class ViewerShortcut { Previous, Next, PlayOrNext, Favorite, Archive, Trash }

/** The viewer shortcut of [key], or null when it isn't one. */
internal fun viewerShortcutFor(key: androidx.compose.ui.input.key.Key): ViewerShortcut? = when (key) {
    androidx.compose.ui.input.key.Key.DirectionLeft -> ViewerShortcut.Previous
    androidx.compose.ui.input.key.Key.DirectionRight -> ViewerShortcut.Next
    androidx.compose.ui.input.key.Key.Spacebar -> ViewerShortcut.PlayOrNext
    androidx.compose.ui.input.key.Key.F -> ViewerShortcut.Favorite
    androidx.compose.ui.input.key.Key.A -> ViewerShortcut.Archive
    androidx.compose.ui.input.key.Key.Delete,
    androidx.compose.ui.input.key.Key.Backspace -> ViewerShortcut.Trash
    else -> null
}
