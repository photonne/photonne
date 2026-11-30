package com.photonne.app.ui.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NotInterested
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.HeartBroken
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.photonne.app.resources.Res
import androidx.compose.material3.TextButton
import com.photonne.app.resources.action_back
import com.photonne.app.resources.action_move
import com.photonne.app.resources.selection_action_skip_organize
import com.photonne.app.resources.action_undo
import com.photonne.app.resources.selection_deleted_permanently_done
import com.photonne.app.resources.trash_disabled_delete_confirm
import com.photonne.app.resources.trash_disabled_delete_message
import com.photonne.app.resources.trash_disabled_delete_title
import com.photonne.app.resources.selection_archive_done
import com.photonne.app.resources.selection_unarchive_done
import com.photonne.app.resources.action_collaborators
import com.photonne.app.resources.action_rename
import com.photonne.app.resources.action_share
import com.photonne.app.resources.album_card_action_leave
import com.photonne.app.resources.albums_action_filters
import com.photonne.app.resources.albums_action_search
import com.photonne.app.resources.albums_title
import com.photonne.app.resources.notifications_action_mark_all_read
import com.photonne.app.resources.filters_action_active
import com.photonne.app.resources.folders_action_filters
import com.photonne.app.resources.folders_action_search
import com.photonne.app.resources.archive_action_unarchive
import com.photonne.app.resources.archive_action_unarchive_all
import com.photonne.app.resources.selection_action_deselect_all
import com.photonne.app.resources.selection_action_download
import com.photonne.app.resources.selection_action_select_all
import com.photonne.app.resources.selection_action_select_loaded
import com.photonne.app.resources.folder_action_actions
import com.photonne.app.resources.folder_action_move
import com.photonne.app.resources.folder_action_new
import com.photonne.app.resources.folder_photo_sort_newest
import com.photonne.app.resources.folder_photo_sort_oldest
import com.photonne.app.resources.folder_photo_sort_recently_added
import com.photonne.app.resources.folder_photo_sort_title
import com.photonne.app.resources.folder_selection_move
import com.photonne.app.resources.folder_discovery_add
import com.photonne.app.resources.folder_discovery_remove
import com.photonne.app.resources.people_action_hide
import com.photonne.app.resources.people_action_merge
import com.photonne.app.resources.people_action_rename
import com.photonne.app.resources.people_action_suggestions
import com.photonne.app.resources.people_action_suggestions_accept_all
import com.photonne.app.resources.people_action_suggestions_dismiss_all
import com.photonne.app.resources.people_action_unhide
import com.photonne.app.resources.people_action_unlink
import com.photonne.app.resources.people_suggestions_title
import com.photonne.app.resources.trash_action_delete_forever
import com.photonne.app.resources.trash_action_empty
import com.photonne.app.resources.trash_action_restore
import com.photonne.app.resources.trash_action_restore_all
import com.photonne.app.resources.folders_title
import com.photonne.app.resources.action_close
import com.photonne.app.resources.action_delete
import com.photonne.app.resources.selection_trash_done
import com.photonne.app.resources.action_edit
import com.photonne.app.resources.action_leave
import com.photonne.app.resources.action_jump_to_date
import com.photonne.app.resources.action_more
import com.photonne.app.resources.album_action_pin
import com.photonne.app.resources.album_action_unpin
import com.photonne.app.resources.album_action_members
import com.photonne.app.resources.album_action_new
import com.photonne.app.resources.app_name
import com.photonne.app.resources.asset_action_set_cover
import com.photonne.app.resources.selection_action_add_to_album
import com.photonne.app.resources.selection_action_archive
import com.photonne.app.resources.selection_action_close
import com.photonne.app.resources.selection_action_more
import com.photonne.app.resources.selection_action_remove_from_album
import com.photonne.app.resources.selection_action_trash
import com.photonne.app.resources.selection_action_favorite_add
import com.photonne.app.resources.selection_action_favorite_remove
import com.photonne.app.resources.asset_trash_title
import com.photonne.app.resources.selection_count
import com.photonne.app.resources.folder_action_bring_photos
import com.photonne.app.resources.selection_label_add_to_album
import com.photonne.app.resources.selection_label_deselect_all
import com.photonne.app.resources.selection_label_download
import com.photonne.app.resources.selection_label_more
import com.photonne.app.resources.selection_label_move
import com.photonne.app.resources.folder_move_assets_title
import com.photonne.app.resources.selection_label_remove
import com.photonne.app.resources.album_remove_confirm_message
import com.photonne.app.resources.album_remove_confirm_title
import com.photonne.app.resources.selection_label_select_all
import com.photonne.app.resources.selection_label_set_cover
import com.photonne.app.resources.selection_label_share
import com.photonne.app.resources.selection_label_trash
import com.photonne.app.resources.tab_collections
import com.photonne.app.resources.tab_search
import com.photonne.app.resources.timeline_scope_action
import com.photonne.app.resources.tab_more
import com.photonne.app.resources.tab_timeline
import com.photonne.app.resources.timeline_device_loading
import com.photonne.app.resources.upload_title
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.photonne.app.data.error.UiError
import com.photonne.app.ui.actions.BulkUndoKind
import com.photonne.app.ui.theme.photonneLogoPainter
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.ChromeElevation
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PillShape
import com.photonne.app.ui.theme.Spacing

enum class MainTab {
    Timeline,
    Search,
    /** Pestaña Colecciones: recuerdos, fijados, personas, álbumes, carpetas… */
    Collections,
    /** "Todos los álbumes": página de Colecciones, no pestaña (capa encima). */
    Albums,
    /** "Todas las carpetas": página de Colecciones, no pestaña (capa encima). */
    Folders,
    More
}

/**
 * La pestaña de la barra a la que pertenece [this]: Álbumes y Carpetas son
 * páginas de Colecciones y la iluminan; Buscar no tiene pestaña.
 */
fun MainTab.navTab(): MainTab = when (this) {
    MainTab.Albums, MainTab.Folders -> MainTab.Collections
    else -> this
}

@Composable
fun MainScaffold(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    topBar: @Composable () -> Unit,
    bottomBar: (@Composable () -> Unit)? = null,
    moreTabUnreadCount: Int = 0,
    /**
     * When true the content is NOT padded by the top system inset, so it draws
     * to the very top of the screen (under the status bar). Used by the
     * immersive timeline, whose floating top bar handles the status-bar inset
     * itself. The bottom inset is still applied so content clears the nav bar.
     */
    edgeToEdgeTop: Boolean = false,
    /**
     * Immersive timeline: while false the bottom navigation slides down off
     * screen (hidden on scroll), reappearing when it flips back to true. The
     * slot still reserves the bar's height, so the grid never reflows.
     */
    bottomBarVisible: Boolean = true,
    /**
     * Immersive timeline: while true the content is NOT padded by the bottom
     * inset either, so the grid draws full-bleed *behind* the bottom navigation
     * (the bar overlays the photos and reveals them when it slides away). The
     * grid itself reserves the bar's height at its scroll end so the last row
     * still clears it.
     */
    edgeToEdgeBottom: Boolean = false,
    content: @Composable () -> Unit
) {
    // Ventana ancha (tablet, plegable abierto, móvil en horizontal): la nav pasa
    // a una cápsula vertical en el lateral y deja la parte de abajo libre. Las
    // barras de selección siguen abajo, como en el móvil.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= NavRailMinWindowWidth
    val navigationBar: @Composable () -> Unit = {
        MainNavigationBar(selectedTab, onTabSelected, moreTabUnreadCount)
    }
    val resolvedBottomBar: (@Composable () -> Unit)? =
        bottomBar ?: navigationBar.takeIf { !useRail }
    // Fuente de blur compartida por el cromo flotante. La publica el composition
    // local para que la nav (y la barra de selección) difumine el contenido de la
    // pantalla activa aunque viva en un slot aparte del Scaffold: la nav es
    // HERMANA del contenido (no descendiente), así que no infringe la regla de
    // Haze. Las pantallas con scroll propio (timeline, álbum, visor, mapa) vuelven
    // a publicar su propio estado para sus cápsulas internas.
    val chromeHazeState = remember { HazeState() }
    CompositionLocalProvider(LocalChromeHazeState provides chromeHazeState) {
    Scaffold(
        topBar = topBar,
        bottomBar = {
            resolvedBottomBar?.let { bar -> SlidingBottomBar(visible = bottomBarVisible, content = bar) }
        }
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        // Con la barra lateral el contenido empieza donde acaba ella: no la tapa
        // como la cápsula de abajo, así que nada tiene que reservarle hueco.
        val railStart = WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
            .asPaddingValues().calculateStartPadding(layoutDirection)
        val contentPadding = PaddingValues(
            start = if (useRail) railStart + NavRailReservedWidth
            else padding.calculateStartPadding(layoutDirection),
            top = if (edgeToEdgeTop) 0.dp else padding.calculateTopPadding(),
            end = padding.calculateEndPadding(layoutDirection),
            bottom = if (edgeToEdgeBottom) 0.dp else padding.calculateBottomPadding()
        )
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .hazeSource(chromeHazeState)
            ) {
                content()
            }
            if (useRail) {
                MainNavigationRail(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    moreTabUnreadCount = moreTabUnreadCount,
                    // Con una barra de selección abajo la nav del móvil desaparece;
                    // aquí la barra lateral se queda (no mueve el contenido) pero
                    // atenuada y sin responder, igual que si no estuviera.
                    enabled = bottomBar == null,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = railStart + NavRailHorizontalMargin)
                )
            }
        }
    }
    }
    }
}

/**
 * La barra de abajo (nav o barra de selección) que se desliza fuera de la
 * pantalla cuando [visible] pasa a false. El hueco no cambia: solo se mueve.
 */
@Composable
private fun SlidingBottomBar(visible: Boolean, content: @Composable () -> Unit) {
    var barHeightPx by remember { mutableStateOf(0) }
    // The bar only slides — no fade. Fading it out mid-slide read as a
    // cut rather than as movement, so the capsule now travels the whole
    // way out on a spring, which decelerates naturally instead of
    // running a fixed curve to a hard stop.
    //
    // It travels a bit past its own height because the capsule's shadow
    // draws *outside* its bounds: stopping at exactly barHeightPx would
    // park that shadow on the screen edge as a faint halo (the alpha
    // used to hide it).
    val shadowSlackPx = with(LocalDensity.current) { 12.dp.toPx() }
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else barHeightPx + shadowSlackPx,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bottomBarOffset"
    )
    Box(
        modifier = Modifier
            .onSizeChanged { barHeightPx = it.height }
            .graphicsLayer { translationY = offsetY }
    ) {
        content()
    }
}

// Altura del contenido de la barra inferior (sin contar el inset del sistema ni
// los márgenes de la cápsula). Material3 usa 80.dp por defecto; la compactamos
// para que se coma menos pantalla.
//
// Esta geometría (alto, márgenes y forma) es `internal` porque la comparte todo
// lo que flota abajo, incluida la barra de acciones del visor, que vive fuera de
// este Scaffold. Lo que el visor NO comparte es el color: allí el cromo va sobre
// la foto a sangre y tiene su propia paleta.
internal val CompactNavBarContentHeight = 64.dp

// Márgenes que despegan la cápsula de los bordes de la pantalla.
internal val FloatingNavBarHorizontalMargin = 12.dp
internal val FloatingNavBarBottomMargin = 8.dp
// Aire entre el final del contenido y el borde de la cápsula. Reservar solo su
// altura exacta deja el último elemento pegado debajo: como la cápsula es
// translúcida y su sombra se derrama hacia arriba, eso se lee como "tapado"
// aunque técnicamente quede libre.
private val FloatingNavBarContentGap = 12.dp
// Aire entre el borde de la cápsula y el velo del elemento activo. Simétrico con
// [FloatingNavBarItemsPadding] (el margen horizontal exterior) para que el pill
// concéntrico deje el mismo hueco por los cuatro lados.
private val FloatingNavItemMargin = 6.dp
// Aire entre el pill del primer/último ítem y el borde de la cápsula, a juego
// con el margen vertical para que el velo quede centrado en ella.
private val FloatingNavBarItemsPadding = 6.dp
// Hueco entre pills. Como la cápsula ya no reparte el ancho de la pantalla,
// este gap es lo único que separa un ítem del siguiente.
private val FloatingNavItemGap = 4.dp
// Ancho de cada ítem de las barras flotantes, COMPARTIDO por la nav y por las
// barras de selección (asset/álbum/carpeta): no baja de este mínimo y lleva este
// padding horizontal, y luego el EqualWidthRow iguala todos entre sí. Que ambos
// ítems apliquen la misma pareja es lo que hace que un ítem de selección mida lo
// mismo que uno de la nav en vez de quedar ceñido y estrecho.
private val FloatingNavItemMinWidth = 64.dp
private val FloatingNavItemContentPadding = 14.dp

/**
 * Hueco que debe reservar al final de su scroll una pantalla que dibuja a
 * sangre por debajo de la nav flotante: todo lo que ocupa la cápsula (inset del
 * sistema + su margen + su contenido) más un respiro, para que el último
 * elemento no quede lamiendo el borde de la barra.
 */
@Composable
internal fun floatingNavBarReservedHeight(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        FloatingNavBarBottomMargin + CompactNavBarContentHeight +
        FloatingNavBarContentGap

/**
 * Una pestaña de la nav principal, la misma en la barra de abajo y en la lateral.
 */
private class NavEntry(
    val tab: MainTab,
    val selected: Boolean,
    val label: String,
    val icon: @Composable () -> Unit
)

@Composable
private fun mainNavEntries(selectedTab: MainTab, moreTabUnreadCount: Int): List<NavEntry> {
    val timelineActive = selectedTab == MainTab.Timeline
    val collectionsActive = selectedTab.navTab() == MainTab.Collections
    val moreActive = selectedTab == MainTab.More
    return listOf(
        NavEntry(
            tab = MainTab.Timeline,
            selected = timelineActive,
            label = stringResource(Res.string.tab_timeline),
            icon = {
                Icon(
                    if (timelineActive) PhotonneIcons.PhotosActive else PhotonneIcons.Photos,
                    contentDescription = null
                )
            }
        ),
        NavEntry(
            tab = MainTab.Collections,
            selected = collectionsActive,
            label = stringResource(Res.string.tab_collections),
            icon = {
                Icon(
                    if (collectionsActive) PhotonneIcons.CollectionsActive
                    else PhotonneIcons.Collections,
                    contentDescription = null
                )
            }
        ),
        NavEntry(
            tab = MainTab.More,
            selected = moreActive,
            label = stringResource(Res.string.tab_more),
            icon = {
                val moreIcon = if (moreActive) PhotonneIcons.MoreTabActive else PhotonneIcons.MoreTab
                if (moreTabUnreadCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge {
                                Text(
                                    if (moreTabUnreadCount > 99) "99+"
                                    else moreTabUnreadCount.toString()
                                )
                            }
                        }
                    ) {
                        Icon(moreIcon, contentDescription = null)
                    }
                } else {
                    Icon(moreIcon, contentDescription = null)
                }
            }
        )
    )
}

@Composable
private fun MainNavigationBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    moreTabUnreadCount: Int = 0
) {
    // El inset del sistema y los márgenes van *fuera* de la Surface: es lo que la
    // despega de los bordes y la hace flotar, en vez de que pinte el fondo por
    // detrás del inset como haría una barra acoplada. La cápsula se ajusta a sus
    // ítems y va centrada; el margen horizontal solo es el tope por si la fila
    // llegara a rozar los bordes (etiquetas largas, pantalla estrecha).
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
            .padding(
                start = FloatingNavBarHorizontalMargin,
                end = FloatingNavBarHorizontalMargin,
                bottom = FloatingNavBarBottomMargin
            ),
        contentAlignment = Alignment.Center
    ) {
        // Cápsula de cristal ([ChromePill]); el contenido va en `onSurface`
        // (blanco en oscuro). La nav es lo más elevado del cromo.
        ChromePill(elevation = ChromeElevation.nav) {
            EqualWidthRow(
                modifier = Modifier
                    .height(CompactNavBarContentHeight)
                    .padding(horizontal = FloatingNavBarItemsPadding)
                    .selectableGroup(),
                horizontalGap = FloatingNavItemGap
            ) {
                mainNavEntries(selectedTab, moreTabUnreadCount).forEach { entry ->
                    FloatingNavBarItem(
                        selected = entry.selected,
                        onClick = { onTabSelected(entry.tab) },
                        label = entry.label,
                        icon = entry.icon
                    )
                }
            }
        }
    }
}

// Barra lateral (ventana ancha). A partir de este ancho la nav sale de abajo: es
// el corte de la clase de ancho "medium" de Material (tablet en vertical,
// plegable abierto, móvil en horizontal).
internal val NavRailMinWindowWidth = 600.dp
// Cada pestaña de la barra lateral: ancho fijo (las etiquetas largas se cortan
// con puntos suspensivos) y el mismo alto que la barra de abajo.
private val NavRailItemWidth = 80.dp
// Despega la cápsula del borde de la pantalla, como el margen de la de abajo.
internal val NavRailHorizontalMargin = 12.dp
// Lo que ocupa la barra lateral desde el borde seguro hasta el contenido: margen,
// cápsula (ítem + aire a cada lado) y el mismo margen de separación.
internal val NavRailReservedWidth =
    NavRailHorizontalMargin + NavRailItemWidth + FloatingNavBarItemsPadding * 2 + NavRailHorizontalMargin

/**
 * La nav principal en vertical, para ventanas anchas: la misma cápsula de cristal
 * y las mismas pestañas que [MainNavigationBar], apiladas y centradas en el lateral.
 *
 * @param enabled false mientras hay una barra de selección abajo: la barra se
 *   queda (para no mover el contenido), atenuada y sin responder.
 */
@Composable
private fun MainNavigationRail(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    moreTabUnreadCount: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    ChromePill(
        modifier = modifier.graphicsLayer { alpha = if (enabled) 1f else DisabledNavAlpha },
        elevation = ChromeElevation.nav
    ) {
        Column(
            modifier = Modifier
                .padding(FloatingNavBarItemsPadding)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(FloatingNavItemGap)
        ) {
            mainNavEntries(selectedTab, moreTabUnreadCount).forEach { entry ->
                Box(
                    modifier = Modifier
                        .width(NavRailItemWidth)
                        .height(CompactNavBarContentHeight - FloatingNavItemMargin * 2)
                        .clip(PillShape)
                        .background(if (entry.selected) chromeActivePillColor() else Color.Transparent)
                        .selectable(
                            selected = entry.selected,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onTabSelected(entry.tab) }
                        )
                        .padding(horizontal = Spacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    NavItemContent(label = entry.label, icon = entry.icon)
                }
            }
        }
    }
}

private const val DisabledNavAlpha = 0.38f

/**
 * Fila que iguala a TODOS sus hijos al ancho del más ancho (mide el
 * `maxIntrinsicWidth` de cada uno y aplica el mayor a todos), y los ENCOGE en
 * proporción si no caben en el ancho disponible para no desbordar. Así los ítems
 * de la nav y de la barra de selección se ven regulares entre sí en vez de cada
 * uno ceñido a su etiqueta.
 */
@Composable
private fun EqualWidthRow(
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Layout(modifier = modifier, content = content) { measurables, constraints ->
        if (measurables.isEmpty()) return@Layout layout(0, 0) {}
        val gapPx = horizontalGap.roundToPx()
        val count = measurables.size
        val totalGap = gapPx * (count - 1)
        val widest = measurables.maxOf { it.maxIntrinsicWidth(constraints.maxHeight) }
        val hasBoundedWidth = constraints.maxWidth != Constraints.Infinity
        val itemWidth = if (hasBoundedWidth) {
            val available = ((constraints.maxWidth - totalGap) / count).coerceAtLeast(0)
            minOf(widest, available)
        } else {
            widest
        }
        val itemConstraints = Constraints(
            minWidth = itemWidth,
            maxWidth = itemWidth,
            minHeight = 0,
            maxHeight = constraints.maxHeight
        )
        val placeables = measurables.map { it.measure(itemConstraints) }
        val rowWidth = itemWidth * count + totalGap
        val width = if (hasBoundedWidth) rowWidth.coerceAtMost(constraints.maxWidth) else rowWidth
        val height = (placeables.maxOfOrNull { it.height } ?: 0)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            var x = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(x, (height - placeable.height) / 2)
                x += itemWidth + gapPx
            }
        }
    }
}

/**
 * Un botón de la nav flotante. No usamos [NavigationBarItem] porque su
 * indicador solo envuelve el icono y no es configurable: aquí el sombreado del
 * elemento activo cubre el botón entero (icono + etiqueta).
 *
 * El área táctil es el propio pill (48.dp de alto, el mínimo recomendado), así
 * el ripple queda recortado a la forma que se ve en vez de derramarse por toda
 * la celda.
 *
 * El pill se mide por su contenido (con un mínimo) en vez de repartirse el ancho
 * de la pantalla: es lo que mantiene la cápsula pegada a sus ítems.
 */
@Composable
private fun FloatingNavBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    icon: @Composable () -> Unit
) {
    // El contenido va SIEMPRE en blanco (onSurface), activo o no. El activo se
    // marca con dos cosas: el icono relleno (lo pone el llamador) Y un velo
    // concéntrico recortado con la forma de la cápsula. El ancho lo iguala el
    // [EqualWidthRow] padre, así que aquí solo se ciñe a su contenido.
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = FloatingNavItemMargin)
            .clip(PillShape)
            .background(if (selected) chromeActivePillColor() else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            // Misma pareja min-width + padding que el ítem de selección, así los
            // dos tipos de barra flotante miden igual (ver constantes).
            .widthIn(min = FloatingNavItemMinWidth)
            .padding(horizontal = FloatingNavItemContentPadding),
        contentAlignment = Alignment.Center
    ) {
        NavItemContent(label = label, icon = icon)
    }
}

/** Icono y etiqueta de una pestaña, en blanco (`onSurface`) esté activa o no. */
@Composable
private fun NavItemContent(label: String, icon: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
        ) {
            icon()
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * La cápsula que envuelve cualquier barra de acciones de selección. Comparte
 * forma, color, altura y márgenes con [MainNavigationBar] a propósito: la barra
 * de selección *sustituye* a la nav (ver `resolvedBottomBar`), así que entrar en
 * selección se lee como que la cápsula cambia de contenido, no como que aparece
 * otra barra encima.
 *
 * Comparte también la estrategia de ancho: se ciñe a sus ítems, va centrada y
 * los iguala entre sí con el mismo [EqualWidthRow] que la nav. Si en una pantalla
 * estrecha no caben, el row los encoge en proporción en vez de desbordar.
 */
@Composable
private fun FloatingSelectionBar(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
            .padding(
                start = FloatingNavBarHorizontalMargin,
                end = FloatingNavBarHorizontalMargin,
                bottom = FloatingNavBarBottomMargin
            ),
        contentAlignment = Alignment.Center
    ) {
        // Mismo patrón de cápsula que la nav.
        ChromePill(elevation = ChromeElevation.nav) {
            EqualWidthRow(
                modifier = Modifier
                    .height(CompactNavBarContentHeight)
                    .padding(horizontal = FloatingNavBarItemsPadding),
                horizontalGap = FloatingNavItemGap,
                content = content
            )
        }
    }
}

/**
 * Un botón de la cápsula de selección. Hermano de [FloatingNavBarItem], pero sin
 * estado seleccionado: estos ítems disparan una acción, no marcan dónde estás.
 *
 * Se mide por su contenido (con un mínimo) y lo iguala el [EqualWidthRow] padre,
 * en vez de repartirse el ancho con `weight`; el ripple queda recortado a la
 * misma forma que la cápsula.
 *
 * [tint] es para las acciones destructivas; si no se pasa, hereda el color de la
 * cápsula. Deshabilitado baja el alpha del conjunto (icono + etiqueta) al 0.38
 * que usa Material para el estado disabled.
 */
@Composable
private fun FloatingSelectionBarItem(
    onClick: () -> Unit,
    enabled: Boolean,
    label: String,
    tint: Color = Color.Unspecified,
    icon: @Composable () -> Unit
) {
    val base = if (tint != Color.Unspecified) tint else LocalContentColor.current
    val contentColor = if (enabled) base else base.copy(alpha = 0.38f)
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = FloatingNavItemMargin)
            .clip(PillShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            // Misma pareja min-width + padding que el ítem de la nav: antes solo
            // tenía el mínimo y se ceñía al contenido, por eso se veía estrecho.
            .widthIn(min = FloatingNavItemMinWidth)
            .padding(horizontal = FloatingNavItemContentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                icon()
                SelectionLabel(label)
            }
        }
    }
}

/**
 * The one and only "add something here" affordance, shared by every top bar that
 * has one (upload on Fotos/Más, new album, new folder/subfolder, new admin user/
 * library). It used to be three patterns — a Scaffold FAB, a plain [IconButton]
 * and a hand-placed `ExtendedFloatingActionButton` — for the same idea.
 *
 * Tonal rather than a `primary`-filled button: it has to sit on the timeline's
 * translucent pill without turning into a blob, while still reading as something
 * other than the flat icons beside it.
 *
 * Callers put it **first** in their `actions` row. It occupies the same 48.dp as
 * an [IconButton], so it drops into an existing row without shifting anything.
 */
@Composable
fun CreateAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    FilledTonalIconButton(onClick = onClick) {
        Icon(icon, contentDescription = contentDescription)
    }
}

/**
 * Top chrome for the timeline. At the very top it reads as a docked, opaque bar
 * carrying the wordmark; once the grid is scrolled the bar dissolves into a
 * compact translucent pill hugging the top-end corner, so the photos read
 * through it. The caller supplies the [atTop] state and fades the whole thing
 * via a `graphicsLayer { alpha }`.
 *
 * The action icons are rendered **once**, at a position that does not depend on
 * which backdrop is showing — only the backdrop behind them crossfades. Two
 * separate rows (one inside a docked `TopAppBar`, one inside the pill) is what
 * used to make the icons slide sideways on every swap: M3 insets a `TopAppBar`'s
 * actions by its own private 4.dp, while the pill's outer + inner margins added
 * up to 10.dp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineTopBar(
    atTop: Boolean,
    onJumpToDate: () -> Unit,
    currentZoom: com.photonne.app.data.settings.TimelineZoomLevel,
    onZoomSelected: (com.photonne.app.data.settings.TimelineZoomLevel) -> Unit,
    onOpenSearch: (() -> Unit)? = null,
    /** Opens the device-library scope sheet (which local folders show in
     *  the timeline). Null where the platform has no buckets (iOS). */
    onOpenLibraryScope: (() -> Unit)? = null,
    deviceLoading: Boolean = false,
    /**
     * Fuente de blur de la píldora, pasada explícitamente por el timeline (es la
     * rejilla que scrollea por detrás). Sin ella la píldora cae al gris de
     * reserva. No se hereda por el composition local porque la píldora es
     * descendiente del contenido de `MainScaffold`, no de la rejilla.
     */
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val dockedFraction by animateFloatAsState(
        targetValue = if (atTop) 1f else 0f,
        animationSpec = tween(durationMillis = com.photonne.app.ui.theme.MotionDurations.CHROME_MS),
        label = "timelineTopBarDocked"
    )
    Box(modifier = modifier.fillMaxWidth()) {
        // Docked backdrop: a real TopAppBar, so the wordmark keeps its stock M3
        // placement and the bar its stock 64.dp height. It carries no actions —
        // those are the shared row below. Dropped once fully faded, or its
        // Surface would keep swallowing taps meant for the photos underneath.
        if (dockedFraction > 0.01f) {
            TopAppBar(
                title = {
                    Image(
                        painter = photonneLogoPainter(),
                        contentDescription = stringResource(Res.string.app_name),
                        modifier = Modifier.height(32.dp)
                    )
                },
                modifier = Modifier.graphicsLayer { alpha = dockedFraction }
            )
        }
        // The one and only actions row. `top = 8.dp` lands its centre exactly on
        // the docked bar's own action centre ((64.dp bar - 48.dp icons) / 2), so
        // nothing shifts vertically either when the backdrop swaps.
        // El cristal se desvanece a medida que la barra se acopla (arriba del
        // todo el fondo lo pone el TopAppBar acoplado que hay detrás); los
        // iconos de la fila comparten posición pero siguen opacos.
        HeaderChromePill(
            dockedFraction = dockedFraction,
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = Spacing.sm, end = Spacing.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Discreet spinner while the first device-gallery scan runs. Sits
                // among the actions so it never overlaps the wordmark, and reads
                // the same whether or not the Recuerdos strip is present.
                if (deviceLoading) {
                    val scanLabel = stringResource(Res.string.timeline_device_loading)
                    val tooltipState = rememberTooltipState()
                    val scope = rememberCoroutineScope()
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(scanLabel) } },
                        state = tooltipState,
                        // Long-press is meaningless for a progress spinner on mobile;
                        // reveal the label on a plain tap instead (see clickable below).
                        enableUserInput = false
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { scope.launch { tooltipState.show() } },
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(18.dp)
                                    .semantics { contentDescription = scanLabel }
                            )
                        }
                    }
                }
                if (onOpenSearch != null) {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            PhotonneIcons.Search,
                            contentDescription = stringResource(Res.string.tab_search)
                        )
                    }
                }
                com.photonne.app.ui.timeline.TimelineZoomMenuAction(
                    current = currentZoom,
                    onSelect = onZoomSelected
                )
                IconButton(onClick = onJumpToDate) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(Res.string.action_jump_to_date)
                    )
                }
                if (onOpenLibraryScope != null) {
                    IconButton(onClick = onOpenLibraryScope) {
                        Icon(
                            PhotonneIcons.Filter,
                            contentDescription =
                                stringResource(Res.string.timeline_scope_action)
                        )
                    }
                }
            }
        }
    }
}

/** Whether the unified selection top bar shows "Archive" or "Unarchive" on the archive icon. */
enum class ArchiveMode { Archive, Unarchive }

/**
 * Selection top chrome: only the close (X) button and the selection counter
 * (plus select-all and any per-screen action). All bulk actions live in
 * [AssetSelectionBottomBar] so they stay within easy thumb reach on mobile.
 *
 * Es una cápsula de cristal ([SelectionTopChrome]) en el mismo hueco que el
 * cromo flotante al que sustituye, no un `TopAppBar` acoplado: el contenido
 * sigue reservando ese hueco y pasa por debajo, así que entrar en selección no
 * mueve la rejilla.
 */
@Composable
fun AssetSelectionTopBar(
    selectedCount: Int,
    isMutating: Boolean,
    onClose: () -> Unit,
    totalCount: Int = 0,
    onSelectAll: (() -> Unit)? = null,
    /** La lista pagina y quedan elementos sin cargar: "Seleccionar todo"
     *  mentiría, así que se rotula "Seleccionar lo cargado (N)". */
    selectAllLoadedOnly: Boolean = false,
    /** Fuente del blur; null → la del Scaffold ([LocalChromeHazeState]). */
    hazeState: HazeState? = null,
    /** Velo de la status bar, como el cromo flotante de la pantalla. */
    statusBarScrim: Boolean = true,
    /** Bajo el recuento: fechas y tamaño de lo seleccionado ([selectionSummary]). */
    summary: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    // "Select all" lives here, next to the count, because it controls the
    // *scope* of the selection rather than acting on it — keeping the bottom
    // bar for actual actions (share / album / download / trash).
    val allSelected = totalCount > 0 && selectedCount >= totalCount
    SelectionTopChrome(
        title = pluralStringResource(
            Res.plurals.selection_count,
            selectedCount,
            selectedCount
        ),
        isMutating = isMutating,
        onClose = onClose,
        hazeState = hazeState,
        statusBarScrim = statusBarScrim,
        subtitle = summary
    ) {
        if (onSelectAll != null && selectAllLoadedOnly && !allSelected) {
            TextButton(onClick = onSelectAll, enabled = !isMutating) {
                Text(
                    stringResource(Res.string.selection_action_select_loaded, totalCount),
                    maxLines = 1
                )
            }
        } else if (onSelectAll != null) {
            IconButton(onClick = onSelectAll, enabled = !isMutating) {
                Icon(
                    PhotonneIcons.SelectAll,
                    contentDescription = stringResource(
                        if (allSelected) Res.string.selection_action_deselect_all
                        else Res.string.selection_action_select_all
                    ),
                    tint = if (allSelected) MaterialTheme.colorScheme.primary
                    else LocalContentColor.current
                )
            }
        }
        actions()
    }
}

/**
 * La cápsula superior de TODA selección (fotos, tarjeta de álbum o carpeta,
 * papelera): cerrar · título · acciones, en una [ChromePill] a lo ancho con el
 * mismo sitio y alto que las cápsulas de [SubscreenFloatingChrome] (debajo de
 * la status bar, [Spacing.sm] de margen, 48dp de alto). Así ocupa el hueco que
 * el contenido ya reserva ([subscreenChromeReservedTop]) y el blur recoge lo que
 * pasa por debajo.
 *
 * El host tiene que dibujar el contenido hasta arriba (sin reservar la status
 * bar ni la altura de una barra acoplada): esta cápsula solo se superpone.
 */
@Composable
internal fun SelectionTopChrome(
    title: String,
    isMutating: Boolean,
    onClose: () -> Unit,
    hazeState: HazeState? = null,
    statusBarScrim: Boolean = true,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = Modifier.fillMaxWidth()) {
        if (statusBarScrim) {
            // Mantiene legible el reloj cuando las fotos pasan por debajo.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarTop + 16.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(PhotonneColors.scrimStatusBar, Color.Transparent)
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = Spacing.sm, start = Spacing.sm, end = Spacing.sm)
        ) {
            ChromePill(
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                elevation = ChromeElevation.bar
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = Spacing.xxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, enabled = !isMutating) {
                        Icon(
                            PhotonneIcons.Close,
                            contentDescription = stringResource(Res.string.selection_action_close)
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(end = Spacing.xs)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    actions()
                }
            }
        }
    }
}

/**
 * Unified selection bottom bar used across every screen that supports
 * multi-asset selection. Primary slots: Select all, Add to album, Download, Trash.
 * Optional context actions live in the overflow menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetSelectionBottomBar(
    selectedCount: Int,
    isMutating: Boolean,
    archiveMode: ArchiveMode = ArchiveMode.Archive,
    onShare: () -> Unit,
    onAddToAlbum: () -> Unit,
    onDownload: () -> Unit,
    /**
     * Archivar/papelera reciben un callback de resultado (`null` = éxito) que
     * DEBEN invocar al terminar la petición: el snackbar de deshacer solo
     * puede salir cuando el servidor ha confirmado, y el de error cuando no.
     */
    onArchive: (onResult: (UiError?) -> Unit) -> Unit,
    onTrash: (onResult: (UiError?) -> Unit) -> Unit,
    /**
     * Ids sobre los que van a actuar archivar y papelera, leídos justo antes
     * de lanzarlas: la acción vacía la selección, así que después ya no están.
     */
    selectedIds: () -> List<String> = { emptyList() },
    /** Revierte la acción. Null → sin deshacer, solo mensaje. */
    onUndo: ((BulkUndoKind, List<String>) -> Unit)? = null,
    /**
     * Aparta lo seleccionado de "Para organizar" sin moverlo ni archivarlo.
     * Solo lo pasa esa bandeja; en el resto de pantallas no significa nada.
     */
    onExcludeFromOrganize: (() -> Unit)? = null,
    onMove: (() -> Unit)? = null,
    onUnlink: (() -> Unit)? = null,
    onRemoveFromAlbum: (() -> Unit)? = null,
    onSetAsCover: (() -> Unit)? = null,
    /**
     * Por qué la papelera no se puede aplicar a esta selección (fotos de otros
     * miembros, carpeta sin permiso de borrado…). No null → la entrada sale
     * desactivada con este texto debajo, en vez de lanzar un lote que el
     * servidor rechaza entero con un 403.
     */
    trashDisabledReason: String? = null,
    /**
     * Aviso previo a mover a la papelera cuando hay algo que Deshacer no
     * recupera (p. ej. la pertenencia a álbumes). Null → sin diálogo, como
     * siempre: se ejecuta y se ofrece Deshacer.
     */
    trashConfirmMessage: String? = null,
    /**
     * Favorito en bloque (menú ⋮: la barra ya va llena). Con [allFavorite] la
     * entrada es "Quitar de favoritos"; si no, "Añadir a favoritos". Null → sin
     * entrada (p. ej. selección solo de archivos del dispositivo).
     */
    onToggleFavorite: (() -> Unit)? = null,
    allFavorite: Boolean = false
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    // Papelera y archivar en bloque son REVERSIBLES, así que no preguntan: se
    // ejecutan al instante y el snackbar ofrece deshacer. Un diálogo previo
    // cobra fricción en cada acción para cubrir el error ocasional; deshacer
    // invierte ese reparto. Lo irreversible (vaciar la papelera, borrar para
    // siempre) conserva su diálogo, y vive en otro sitio.
    //
    // Al vivir aquí, toda pantalla que usa esta barra (timeline, álbum,
    // carpeta, búsqueda, personas, favoritos, archivados, organizar) hereda el
    // deshacer sin repetirlo en cada host.
    val snackbar = LocalSnackbarController.current
    val undoLabel = stringResource(Res.string.action_undo)
    val trashDoneMessage = pluralStringResource(
        Res.plurals.selection_trash_done,
        selectedCount,
        selectedCount
    )
    val archiveDoneMessage = pluralStringResource(
        if (archiveMode == ArchiveMode.Archive) Res.plurals.selection_archive_done
        else Res.plurals.selection_unarchive_done,
        selectedCount,
        selectedCount
    )

    /**
     * Lanza una acción reversible y ofrece deshacerla. Los ids se leen ANTES,
     * porque la acción vacía la selección de inmediato. El snackbar espera al
     * resultado: antes salía "Movidas a la papelera · Deshacer" con la
     * petición aún en vuelo, y un Deshacer a tiempo podía restaurar antes de
     * que el borrado terminara.
     */
    fun runUndoable(kind: BulkUndoKind, message: String, action: ((UiError?) -> Unit) -> Unit) {
        val ids = selectedIds()
        val undo = onUndo
        action { error ->
            when {
                error != null -> snackbar?.show(error.userMessage)
                undo == null || ids.isEmpty() -> snackbar?.show(message)
                else -> snackbar?.show(message, undoLabel) { undo(kind, ids) }
            }
        }
    }
    // When any context-specific action is wired (Move/Remove/SetCover/Unlink),
    // Download moves to the overflow so the bar keeps a stable 4-item primary
    // count + More. The context action takes Download's slot.
    val hasContextAction = onMove != null || onRemoveFromAlbum != null ||
        onSetAsCover != null || onUnlink != null
    // Mover solo ocupa hueco en la barra si es la única acción de contexto; en
    // un álbum (Quitar, Portada) baja al menú ⋮ para no desbordarla.
    val moveInBar = onMove != null && onRemoveFromAlbum == null &&
        onSetAsCover == null && onUnlink == null

    // Con la papelera desactivada en el servidor, "mover a la papelera" borra
    // para siempre: nada de Deshacer (mentiría) y confirmación explícita.
    val trashEnabled = com.photonne.app.ui.actions.rememberServerTrashEnabled()
    var confirmPermanentDelete by remember { mutableStateOf(false) }
    val deletedDoneMessage = pluralStringResource(
        Res.plurals.selection_deleted_permanently_done,
        selectedCount,
        selectedCount
    )
    var confirmRemove by remember { mutableStateOf(false) }
    // Quitar del álbum se deshace, así que solo pregunta en lotes grandes.
    fun requestRemoveFromAlbum() {
        val remove = onRemoveFromAlbum ?: return
        if (com.photonne.app.ui.album.albumRemovalNeedsConfirm(selectedCount)) confirmRemove = true
        else remove()
    }
    var confirmTrash by remember { mutableStateOf(false) }
    fun requestTrash() {
        when {
            !trashEnabled -> confirmPermanentDelete = true
            trashConfirmMessage != null -> confirmTrash = true
            else -> runUndoable(BulkUndoKind.Trash, trashDoneMessage, onTrash)
        }
    }
    // Supr pulsado mientras otra acción en bloque sigue en vuelo: se guarda
    // con los ids seleccionados en ese momento y se lanza en cuanto termina.
    // Antes se descartaba en silencio (los ViewModels ignoran un segundo lote
    // mientras hay uno en curso). Si al llegar su turno la selección ya no es
    // la misma, el usuario ha cambiado de idea: no se borra otra cosa.
    var queuedTrashIds by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(isMutating, queuedTrashIds) {
        val queued = queuedTrashIds ?: return@LaunchedEffect
        if (isMutating) return@LaunchedEffect
        queuedTrashIds = null
        // Pantallas sin selectedIds: conjunto vacío, se usa la selección actual.
        if (queued.isEmpty() || selectedIds().toSet() == queued) requestTrash()
    }
    // Escritorio: Supr/Retroceso con selección = esta misma papelera, con su
    // confirmación, su Deshacer y la política del servidor. Si está bloqueada
    // se explica por qué en vez de no hacer nada.
    com.photonne.app.ui.selection.SelectionShortcutsHandler(
        onDelete = {
            when {
                trashDisabledReason != null -> snackbar?.show(trashDisabledReason)
                isMutating -> queuedTrashIds = selectedIds().toSet()
                else -> requestTrash()
            }
        }
    )
    if (confirmTrash && trashConfirmMessage != null) {
        com.photonne.app.ui.library.ConfirmActionDialog(
            title = stringResource(Res.string.asset_trash_title),
            message = trashConfirmMessage,
            confirmLabel = stringResource(Res.string.selection_action_trash),
            isDestructive = true,
            isSubmitting = isMutating,
            onDismiss = { confirmTrash = false },
            onConfirm = {
                confirmTrash = false
                runUndoable(BulkUndoKind.Trash, trashDoneMessage, onTrash)
            }
        )
    }
    if (confirmRemove && onRemoveFromAlbum != null) {
        com.photonne.app.ui.library.ConfirmActionDialog(
            title = pluralStringResource(
                Res.plurals.album_remove_confirm_title,
                selectedCount,
                selectedCount
            ),
            message = stringResource(Res.string.album_remove_confirm_message),
            confirmLabel = stringResource(Res.string.selection_label_remove),
            isDestructive = true,
            isSubmitting = isMutating,
            onDismiss = { confirmRemove = false },
            onConfirm = {
                confirmRemove = false
                onRemoveFromAlbum()
            }
        )
    }
    if (confirmPermanentDelete) {
        com.photonne.app.ui.library.ConfirmActionDialog(
            title = stringResource(Res.string.trash_disabled_delete_title),
            message = pluralStringResource(
                Res.plurals.trash_disabled_delete_message,
                selectedCount,
                selectedCount
            ),
            confirmLabel = stringResource(Res.string.trash_disabled_delete_confirm),
            isDestructive = true,
            isSubmitting = isMutating,
            onDismiss = { confirmPermanentDelete = false },
            onConfirm = {
                confirmPermanentDelete = false
                onTrash { error -> snackbar?.show(error?.userMessage ?: deletedDoneMessage) }
            }
        )
    }
    FloatingSelectionBar {
        FloatingSelectionBarItem(
            onClick = onShare,
            enabled = !isMutating,
            label = stringResource(Res.string.selection_label_share),
            icon = {
                Icon(
                    PhotonneIcons.Share,
                    contentDescription = null
                )
            }
        )
        FloatingSelectionBarItem(
            onClick = onAddToAlbum,
            enabled = !isMutating,
            label = stringResource(Res.string.selection_label_add_to_album),
            icon = {
                Icon(
                    PhotonneIcons.AddToAlbum,
                    contentDescription = null
                )
            }
        )
        if (!hasContextAction) {
            FloatingSelectionBarItem(
                onClick = onDownload,
                enabled = !isMutating,
                label = stringResource(Res.string.selection_label_download),
                icon = {
                    Icon(
                        PhotonneIcons.Download,
                        contentDescription = null
                    )
                }
            )
        }
        if (onMove != null && moveInBar) {
            FloatingSelectionBarItem(
                onClick = onMove,
                enabled = !isMutating,
                label = stringResource(Res.string.selection_label_move),
                icon = {
                    Icon(
                        PhotonneIcons.Move,
                        contentDescription = null
                    )
                }
            )
        }
        if (onRemoveFromAlbum != null) {
            FloatingSelectionBarItem(
                onClick = { requestRemoveFromAlbum() },
                enabled = !isMutating,
                label = stringResource(Res.string.selection_label_remove),
                icon = {
                    Icon(
                        Icons.Outlined.RemoveCircleOutline,
                        contentDescription = null
                    )
                }
            )
        }
        if (onSetAsCover != null) {
            FloatingSelectionBarItem(
                onClick = onSetAsCover,
                enabled = !isMutating,
                label = stringResource(Res.string.selection_label_set_cover),
                icon = {
                    Icon(
                        PhotonneIcons.SetCover,
                        contentDescription = null
                    )
                }
            )
        }
        if (onUnlink != null) {
            FloatingSelectionBarItem(
                onClick = onUnlink,
                enabled = !isMutating,
                label = stringResource(Res.string.people_action_unlink),
                icon = {
                    Icon(
                        Icons.Outlined.LinkOff,
                        contentDescription = null
                    )
                }
            )
        }
        FloatingSelectionBarItem(
            onClick = { menuOpen = true },
            enabled = !isMutating,
            label = stringResource(Res.string.selection_label_more),
            icon = {
                Box {
                    Icon(
                        PhotonneIcons.More,
                        contentDescription = null
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (hasContextAction) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.selection_action_download)) },
                                leadingIcon = {
                                    Icon(PhotonneIcons.Download, contentDescription = null)
                                },
                                onClick = { menuOpen = false; onDownload() }
                            )
                        }
                        if (onMove != null && !moveInBar) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.folder_move_assets_title)) },
                                leadingIcon = {
                                    Icon(PhotonneIcons.Move, contentDescription = null)
                                },
                                onClick = { menuOpen = false; onMove() }
                            )
                        }
                        onToggleFavorite?.let { toggleFavorite ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (allFavorite) Res.string.selection_action_favorite_remove
                                            else Res.string.selection_action_favorite_add
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (allFavorite) Icons.Outlined.HeartBroken
                                        else PhotonneIcons.Favorite,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    toggleFavorite()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (archiveMode == ArchiveMode.Unarchive)
                                            Res.string.archive_action_unarchive
                                        else Res.string.selection_action_archive
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (archiveMode == ArchiveMode.Unarchive) PhotonneIcons.Unarchive
                                    else PhotonneIcons.Archive,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuOpen = false
                                runUndoable(
                                    kind = if (archiveMode == ArchiveMode.Archive) {
                                        BulkUndoKind.Archive
                                    } else BulkUndoKind.Unarchive,
                                    message = archiveDoneMessage,
                                    action = onArchive
                                )
                            }
                        )
                        onExcludeFromOrganize?.let { exclude ->
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(Res.string.selection_action_skip_organize))
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.NotInterested,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    exclude()
                                }
                            )
                        }
                        val trashAllowed = trashDisabledReason == null
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        stringResource(Res.string.selection_action_trash),
                                        color = if (trashAllowed) MaterialTheme.colorScheme.error
                                        else Color.Unspecified
                                    )
                                    if (trashDisabledReason != null) {
                                        Text(
                                            trashDisabledReason,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    PhotonneIcons.Delete,
                                    contentDescription = null,
                                    tint = if (trashAllowed) MaterialTheme.colorScheme.error
                                    else LocalContentColor.current
                                )
                            },
                            enabled = trashAllowed,
                            onClick = {
                                menuOpen = false
                                requestTrash()
                            }
                        )
                    }
                }
            }
        )
    }
}

/**
 * Label used by every selection bottom-bar item. Uses [MaterialTheme.typography.labelSmall]
 * so longer Spanish labels (e.g. "Deseleccionar") fit on a single line, and clamps to one
 * line with ellipsis as a safety net.
 *
 * El color lo pone [FloatingSelectionBarItem] vía `LocalContentColor`, que es lo
 * que mantiene icono y etiqueta a juego tanto en las acciones destructivas como
 * en el estado deshabilitado.
 */
@Composable
private fun SelectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Selection capsule for album cards in the list: Close (X), the album name
 * while a single card is selected or the count once there are more, and
 * select-all over the visible cards. Actions live in
 * [AlbumCardSelectionBottomBar].
 */
@Composable
fun AlbumCardSelectionTopBar(
    albumName: String,
    isMutating: Boolean,
    onClose: () -> Unit,
    selectedCount: Int = 1,
    totalCount: Int = 0,
    onSelectAll: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    statusBarScrim: Boolean = false
) {
    CardSelectionTopChrome(
        singleName = albumName,
        selectedCount = selectedCount,
        totalCount = totalCount,
        onSelectAll = onSelectAll,
        isMutating = isMutating,
        onClose = onClose,
        hazeState = hazeState,
        statusBarScrim = statusBarScrim
    )
}

/**
 * Cápsula común de la selección de tarjetas (álbumes, carpetas): con una sola
 * tarjeta, su nombre; con más, el recuento. "Seleccionar todo" junto al
 * título, como en la selección de fotos.
 */
@Composable
private fun CardSelectionTopChrome(
    singleName: String,
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: (() -> Unit)?,
    isMutating: Boolean,
    onClose: () -> Unit,
    hazeState: HazeState?,
    statusBarScrim: Boolean
) {
    val allSelected = totalCount > 0 && selectedCount >= totalCount
    SelectionTopChrome(
        title = if (selectedCount <= 1) singleName
        else pluralStringResource(Res.plurals.selection_count, selectedCount, selectedCount),
        isMutating = isMutating,
        onClose = onClose,
        hazeState = hazeState,
        statusBarScrim = statusBarScrim
    ) {
        if (onSelectAll != null && totalCount > 1) {
            IconButton(onClick = onSelectAll, enabled = !isMutating) {
                Icon(
                    PhotonneIcons.SelectAll,
                    contentDescription = stringResource(
                        if (allSelected) Res.string.selection_action_deselect_all
                        else Res.string.selection_action_select_all
                    ),
                    tint = if (allSelected) MaterialTheme.colorScheme.primary
                    else LocalContentColor.current
                )
            }
        }
    }
}

/**
 * Bottom bar for the single-album-card selection, gated by permissions. Same
 * order, labels and icons as the album detail's overflow menu
 * (Pin · Edit · Members · Leave · Delete). Pin only with a single card.
 * Delete carries the error tint since it's destructive.
 */
@Composable
fun AlbumCardSelectionBottomBar(
    canPin: Boolean = false,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    canManageMembers: Boolean,
    canEdit: Boolean,
    canLeave: Boolean,
    canDelete: Boolean,
    isMutating: Boolean,
    onManageMembers: () -> Unit,
    onEdit: () -> Unit,
    onLeave: () -> Unit,
    onDelete: () -> Unit
) {
    FloatingSelectionBar {
        if (canPin) {
            FloatingSelectionBarItem(
                onClick = onTogglePin,
                enabled = !isMutating,
                label = stringResource(
                    if (isPinned) Res.string.album_action_unpin else Res.string.album_action_pin
                ),
                icon = {
                    Icon(
                        if (isPinned) PhotonneIcons.PinActive else PhotonneIcons.Pin,
                        contentDescription = null
                    )
                }
            )
        }
        if (canEdit) {
            FloatingSelectionBarItem(
                onClick = onEdit,
                enabled = !isMutating,
                label = stringResource(Res.string.action_edit),
                icon = {
                    Icon(
                        PhotonneIcons.Edit,
                        contentDescription = null
                    )
                }
            )
        }
        if (canManageMembers) {
            FloatingSelectionBarItem(
                onClick = onManageMembers,
                enabled = !isMutating,
                label = stringResource(Res.string.album_action_members),
                icon = {
                    Icon(
                        PhotonneIcons.Members,
                        contentDescription = null
                    )
                }
            )
        }
        if (canLeave) {
            FloatingSelectionBarItem(
                onClick = onLeave,
                enabled = !isMutating,
                label = stringResource(Res.string.action_leave),
                icon = {
                    Icon(
                        PhotonneIcons.Logout,
                        contentDescription = null
                    )
                }
            )
        }
        if (canDelete) {
            FloatingSelectionBarItem(
                onClick = onDelete,
                enabled = !isMutating,
                label = stringResource(Res.string.action_delete),
                tint = MaterialTheme.colorScheme.error,
                icon = {
                    Icon(
                        PhotonneIcons.Delete,
                        contentDescription = null
                    )
                }
            )
        }
    }
}

/**
 * Selection capsule for folder cards: Close (X), the folder name while a
 * single card is selected or the count once there are more, and select-all
 * over the visible cards when [onSelectAll] is given. Actions live in
 * [FolderCardSelectionBottomBar].
 */
@Composable
fun FolderCardSelectionTopBar(
    folderName: String,
    isMutating: Boolean,
    onClose: () -> Unit,
    selectedCount: Int = 1,
    totalCount: Int = 0,
    onSelectAll: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    statusBarScrim: Boolean = false
) {
    CardSelectionTopChrome(
        singleName = folderName,
        selectedCount = selectedCount,
        totalCount = totalCount,
        onSelectAll = onSelectAll,
        isMutating = isMutating,
        onClose = onClose,
        hazeState = hazeState,
        statusBarScrim = statusBarScrim
    )
}

/**
 * Bottom bar for the folder-card selection, gated by permissions. Same
 * order, labels and icons as the folder detail's overflow menu
 * (Pin · Timeline · Rename · Move · Members · Delete). With several cards
 * selected the host only enables the actions valid for all of them (see
 * folderSelectionActions).
 *
 * Con una sola carpeta podían salir seis botones y las etiquetas se encogían
 * hasta no leerse. Ahora, con más de cuatro, se quedan en la cápsula Renombrar,
 * Mover y Eliminar (lo frecuente y lo destructivo, que no debe esconderse) y el
 * resto pasa a "Más".
 */
@Composable
fun FolderCardSelectionBottomBar(
    canManageMembers: Boolean,
    canRename: Boolean,
    canDelete: Boolean,
    isMutating: Boolean,
    onManageMembers: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    // Per-user timeline opt-out. Only meaningful for shared folders.
    canToggleTimeline: Boolean = false,
    excludedFromDiscovery: Boolean = false,
    onToggleTimeline: () -> Unit = {},
    canMove: Boolean = false,
    onMove: () -> Unit = {},
    canPin: Boolean = false,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {}
) {
    val pinLabel = stringResource(if (isPinned) Res.string.album_action_unpin else Res.string.album_action_pin)
    val timelineLabel = stringResource(
        if (excludedFromDiscovery) Res.string.folder_discovery_add else Res.string.folder_discovery_remove
    )
    val error = MaterialTheme.colorScheme.error
    val actions = buildList {
        if (canPin) add(BarAction(pinLabel, if (isPinned) PhotonneIcons.PinActive else PhotonneIcons.Pin, onTogglePin, primary = false))
        if (canToggleTimeline) add(
            BarAction(
                timelineLabel,
                if (excludedFromDiscovery) PhotonneIcons.Show else PhotonneIcons.Hide,
                onToggleTimeline,
                primary = false
            )
        )
        if (canRename) add(BarAction(stringResource(Res.string.action_rename), PhotonneIcons.Rename, onRename, primary = true))
        if (canMove) add(BarAction(stringResource(Res.string.action_move), PhotonneIcons.Move, onMove, primary = true))
        if (canManageMembers) add(BarAction(stringResource(Res.string.album_action_members), PhotonneIcons.Members, onManageMembers, primary = false))
        if (canDelete) add(BarAction(stringResource(Res.string.action_delete), PhotonneIcons.Delete, onDelete, primary = true, tint = error))
    }
    val collapse = actions.size > MaxInlineSelectionActions
    val inline = if (collapse) actions.filter { it.primary } else actions
    val overflow = if (collapse) actions.filterNot { it.primary } else emptyList()
    var menuOpen by remember { mutableStateOf(false) }

    FloatingSelectionBar {
        inline.forEach { action ->
            FloatingSelectionBarItem(
                onClick = action.onClick,
                enabled = !isMutating,
                label = action.label,
                tint = action.tint,
                icon = { Icon(action.icon, contentDescription = null) }
            )
        }
        if (overflow.isNotEmpty()) {
            FloatingSelectionBarItem(
                onClick = { menuOpen = true },
                enabled = !isMutating,
                label = stringResource(Res.string.selection_label_more),
                icon = {
                    Box {
                        Icon(PhotonneIcons.More, contentDescription = null)
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            overflow.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(action.label) },
                                    leadingIcon = { Icon(action.icon, contentDescription = null) },
                                    onClick = { menuOpen = false; action.onClick() }
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

/** Botones que caben legibles en la cápsula de selección antes de recurrir a "Más". */
private const val MaxInlineSelectionActions = 4

/** Una acción de la cápsula de selección; [primary] la mantiene a la vista al plegar. */
private class BarAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val primary: Boolean,
    val tint: Color = Color.Unspecified,
)

/**
 * Las acciones del detalle de carpeta (crear subcarpeta + menú de
 * editar/mover/miembros/timeline/borrar) para la cápsula de acciones del cromo
 * flotante. Mismo contenido que tenía la barra acoplada de Carpeta, extraído
 * para poder inyectarlo también en [SubscreenFloatingChrome].
 */
@Composable
fun RowScope.FolderDetailChromeActions(
    canEdit: Boolean,
    canDelete: Boolean,
    canManageMembers: Boolean,
    canMove: Boolean,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onManageMembers: () -> Unit,
    canToggleTimeline: Boolean = false,
    excludedFromDiscovery: Boolean = false,
    onToggleTimeline: () -> Unit = {},
    onCreateSubfolder: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    /** Opens the library picker to move photos into this folder; null hides it. */
    onBringPhotos: (() -> Unit)? = null,
    photoSort: com.photonne.app.ui.folder.FolderPhotoSort = com.photonne.app.ui.folder.FolderPhotoSort.Newest,
    /** Changes the order of the photos; null hides the choice. */
    onPhotoSortChange: ((com.photonne.app.ui.folder.FolderPhotoSort) -> Unit)? = null
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val hasMenu = onTogglePin != null || canEdit || canDelete || canManageMembers || canMove ||
        canToggleTimeline || onBringPhotos != null || onPhotoSortChange != null
    if (onCreateSubfolder != null) {
        CreateAction(
            icon = PhotonneIcons.NewFolder,
            contentDescription = stringResource(Res.string.folder_action_new),
            onClick = onCreateSubfolder
        )
    }
    if (hasMenu) {
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    PhotonneIcons.More,
                    contentDescription = stringResource(Res.string.folder_action_actions)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (onPhotoSortChange != null) {
                    Text(
                        stringResource(Res.string.folder_photo_sort_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                    )
                    listOf(
                        com.photonne.app.ui.folder.FolderPhotoSort.Newest to Res.string.folder_photo_sort_newest,
                        com.photonne.app.ui.folder.FolderPhotoSort.Oldest to Res.string.folder_photo_sort_oldest,
                        com.photonne.app.ui.folder.FolderPhotoSort.RecentlyAdded to Res.string.folder_photo_sort_recently_added,
                    ).forEach { (sort, label) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            trailingIcon = if (sort == photoSort) {
                                { Icon(PhotonneIcons.Check, contentDescription = null) }
                            } else null,
                            onClick = { menuOpen = false; onPhotoSortChange(sort) }
                        )
                    }
                    androidx.compose.material3.HorizontalDivider()
                }
                if (onBringPhotos != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.folder_action_bring_photos)) },
                        leadingIcon = { Icon(PhotonneIcons.Add, contentDescription = null) },
                        onClick = { menuOpen = false; onBringPhotos() }
                    )
                }
                if (onTogglePin != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isPinned) Res.string.album_action_unpin
                                    else Res.string.album_action_pin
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
                }
                if (canToggleTimeline) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (excludedFromDiscovery) Res.string.folder_discovery_add
                                    else Res.string.folder_discovery_remove
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (excludedFromDiscovery) PhotonneIcons.Show
                                else PhotonneIcons.Hide,
                                contentDescription = null
                            )
                        },
                        onClick = { menuOpen = false; onToggleTimeline() }
                    )
                }
                if (canEdit) {
                    DropdownMenuItem(
                        // "Renombrar" como en la cápsula de selección: el
                        // diálogo solo cambia el nombre.
                        text = { Text(stringResource(Res.string.action_rename)) },
                        leadingIcon = { Icon(PhotonneIcons.Rename, contentDescription = null) },
                        onClick = { menuOpen = false; onEdit() }
                    )
                }
                if (canMove) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.folder_action_move)) },
                        leadingIcon = {
                            Icon(PhotonneIcons.Move, contentDescription = null)
                        },
                        onClick = { menuOpen = false; onMove() }
                    )
                }
                if (canManageMembers) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.album_action_members)) },
                        leadingIcon = { Icon(PhotonneIcons.Members, contentDescription = null) },
                        onClick = { menuOpen = false; onManageMembers() }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadTopBar(
    title: String,
    subtitle: String?,
    onBack: () -> Unit
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    PhotonneIcons.Back,
                    contentDescription = stringResource(Res.string.action_back)
                )
            }
        },
        title = {
            androidx.compose.foundation.layout.Column {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

/** Selection capsule tailored to the Trash screen — Restore + Delete forever. */
@Composable
fun TrashSelectionTopBar(
    selectedCount: Int,
    isMutating: Boolean,
    onClose: () -> Unit,
    onRestore: () -> Unit,
    onPurge: () -> Unit,
    summary: String? = null
) {
    // La papelera va en una columna ya apartada del cromo: sin fotos bajo la
    // status bar, sin velo (como su cromo flotante).
    AssetSelectionTopBar(
        selectedCount = selectedCount,
        isMutating = isMutating,
        onClose = onClose,
        summary = summary,
        statusBarScrim = false
    ) {
        TextButton(onClick = onRestore, enabled = !isMutating) {
            Text(stringResource(Res.string.trash_action_restore), maxLines = 1)
        }
        IconButton(onClick = onPurge, enabled = !isMutating) {
            Icon(
                PhotonneIcons.Delete,
                contentDescription = stringResource(Res.string.trash_action_delete_forever),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}
