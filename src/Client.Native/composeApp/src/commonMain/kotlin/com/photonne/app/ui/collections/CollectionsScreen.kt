package com.photonne.app.ui.collections

import com.photonne.app.resources.explore_theme_count
import com.photonne.app.resources.explore_title
import com.photonne.app.resources.collections_favorites_empty_subtitle
import com.photonne.app.resources.collections_favorites_empty_title
import com.photonne.app.ui.map.MapPreview
import com.photonne.app.ui.image.AssetThumbnailImage
import com.photonne.app.data.models.TimelineItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.photonne.app.data.models.AlbumSummary
import com.photonne.app.data.models.FolderSummary
import com.photonne.app.data.models.Memory
import com.photonne.app.data.models.Person
import com.photonne.app.resources.Res
import com.photonne.app.resources.album_action_new
import com.photonne.app.resources.albums_badge_pinned
import com.photonne.app.resources.albums_section_pinned
import com.photonne.app.resources.albums_title
import com.photonne.app.resources.collections_customize
import com.photonne.app.resources.archive_title
import com.photonne.app.resources.videos_title
import com.photonne.app.resources.favorites_title
import com.photonne.app.resources.map_title
import com.photonne.app.resources.trash_title
import com.photonne.app.resources.folders_title
import com.photonne.app.resources.memories_strip_title
import com.photonne.app.resources.organize_inbox_count_format
import com.photonne.app.resources.organize_inbox_title
import com.photonne.app.resources.people_title
import com.photonne.app.resources.people_unnamed
import com.photonne.app.resources.search_discover_see_all
import com.photonne.app.resources.tab_collections
import com.photonne.app.resources.tab_search
import com.photonne.app.ui.album.AlbumCover
import com.photonne.app.ui.util.sortedByPinOrder
import com.photonne.app.ui.main.SubscreenFloatingChrome
import com.photonne.app.ui.main.SubscreenScroll
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.main.subscreenChromeReservedTop
import com.photonne.app.ui.memories.MemoryCardFace
import com.photonne.app.ui.people.PersonAvatar
import com.photonne.app.ui.theme.CardRowsSkeleton
import com.photonne.app.ui.theme.CollectionCard
import com.photonne.app.ui.theme.CollectionCover
import com.photonne.app.ui.theme.EntryCard
import com.photonne.app.ui.theme.FolderGlyph
import com.photonne.app.ui.theme.IconCircle
import com.photonne.app.ui.theme.OverlayIconBadge
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PhotonneRefreshableScreen
import com.photonne.app.ui.theme.SettingsGroup
import com.photonne.app.ui.theme.SettingsItem
import com.photonne.app.ui.theme.Spacing
import com.photonne.app.ui.theme.contentWidth
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Cuántos elementos enseña cada slider antes de la tarjeta "Ver todo". */
private const val SliderLimit = 20

/** Tarjeta de recuerdo: en retrato y algo menor que la tira de Fotos, para ver más. */
private val MemoryCardWidth = 168.dp
private val MemoryCardHeight = 232.dp

/** Álbumes, carpetas y fijados: portada cuadrada con el nombre debajo. */
private val CollectionTileWidth = 128.dp

/** Tarjeta del Mapa: a todo el ancho, con el mundo entero a lo ancho. */
private val MapCardHeight = 180.dp

/** Tarjeta de tema de Explorar: cuadrada y menor que las de Recuerdos, para distinguirlas. */
private val ThemeCardSize = 140.dp

/** Miniaturas de Favoritos, al tamaño de una tesela de escena. */
private val FavoriteTileSize = 100.dp

private val PersonTileWidth = 76.dp
private const val PersonAvatarSize = 68

/**
 * Lo que va en la sección "Fijados": álbumes y carpetas mezclados en el orden
 * del usuario ([sortedByPinOrder]), como pide Colecciones.
 */
sealed interface PinnedEntry {
    val key: String
    data class Album(val album: AlbumSummary) : PinnedEntry {
        override val key: String get() = "album:${album.id}"
    }
    data class Folder(val folder: FolderSummary) : PinnedEntry {
        override val key: String get() = "folder:${folder.id}"
    }
}

fun mergePinned(albums: List<AlbumSummary>, folders: List<FolderSummary>): List<PinnedEntry> {
    val entries =
        albums.filter { it.isPinned }.map { Triple(it.pinPosition, it.pinnedAt, PinnedEntry.Album(it)) } +
            folders.filter { it.isPinned }.map { Triple(it.pinPosition, it.pinnedAt, PinnedEntry.Folder(it)) }
    return entries.sortedByPinOrder({ it.first }, { it.second }).map { it.third }
}

/** Todo lo que pinta Colecciones, ya resuelto por el host desde sus ViewModels. */
data class CollectionsContent(
    val memories: List<Memory> = emptyList(),
    val memoryOpeningId: String? = null,
    val pinned: List<PinnedEntry> = emptyList(),
    val people: List<Person> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val albumsLoaded: Boolean = false,
    val folders: List<FolderSummary> = emptyList(),
    val organizePendingCount: Int = 0,
    /** Primera página de favoritos, en su orden (más recientes primero). */
    val favorites: List<TimelineItem> = emptyList(),
    /** Ya se sabe si hay favoritos: solo entonces se enseña la pista de vacío. */
    val favoritesLoaded: Boolean = false,
    /** Clave de teselas para el mapamundi de la tarjeta del Mapa. */
    val mapTileApiKey: String? = null,
    /** Explorar: una tarjeta por tema de los recuerdos (viajes, playa…). */
    val exploreThemes: List<ExploreTheme> = emptyList(),
    val isRefreshing: Boolean = false,
    /** Primera carga sin nada que enseñar todavía: esqueleto en vez de vacío. */
    val isInitialLoading: Boolean = false,
)

class CollectionsActions(
    val onOpenSearch: () -> Unit,
    val onRefresh: () -> Unit,
    val onOpenMemory: (Memory) -> Unit,
    val onSeeAllMemories: () -> Unit,
    val onOpenPinned: (PinnedEntry) -> Unit,
    val onSeeAllPinned: () -> Unit,
    val onOpenPerson: (Person) -> Unit,
    val onSeeAllPeople: () -> Unit,
    val onOpenAlbum: (AlbumSummary) -> Unit,
    val onSeeAllAlbums: () -> Unit,
    val onCreateAlbum: () -> Unit,
    val onOpenFolder: (FolderSummary) -> Unit,
    val onSeeAllFolders: () -> Unit,
    val onOpenOrganize: () -> Unit,
    val onOpenTheme: (String) -> Unit,
    val onSeeAllExplore: () -> Unit,
    val onOpenFavorites: () -> Unit,
    /** Índice en [CollectionsContent.favorites]: el visor recorre los favoritos. */
    val onOpenFavorite: (Int) -> Unit,
    val onOpenMap: () -> Unit,
    val onOpenVideos: () -> Unit,
    val onOpenArchived: () -> Unit,
    val onOpenTrash: () -> Unit,
)

/**
 * Pestaña Colecciones (al estilo de Apple Fotos): todo lo que agrupa fotos en
 * una sola página por secciones. Cada sección es un título que abre su página
 * completa (scroll vertical, filtros, crear…) y un slider horizontal con lo
 * primero. Una sección sin nada que enseñar no se pinta, salvo Álbumes, que
 * ofrece crear el primero.
 *
 * No desliza entre pestañas (ver canSwipeTabs): los sliders se quedan el gesto.
 */
@Composable
fun CollectionsScreen(
    content: CollectionsContent,
    baseUrl: String,
    actions: CollectionsActions,
    /** Secciones visibles, en orden (ver [CollectionsLayout]). */
    sections: List<CollectionSection>,
    onCustomize: () -> Unit,
    onLoad: () -> Unit,
    /**
     * False mientras Colecciones solo se compone como vecina de Fotos en el
     * pager: no se piden recuerdos, personas ni etiquetas hasta que se ve.
     */
    active: Boolean = true,
    scrollToTopTick: Int = 0,
    onChromeVisibleChange: (Boolean) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val hazeState = remember { HazeState() }
    val reservedTop = subscreenChromeReservedTop()
    LaunchedEffect(active) { if (active) onLoad() }
    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0) listState.animateScrollToItem(0)
    }
    // El host espera a todas las fuentes antes de quitar el esqueleto, pero
    // una que llegue tarde (pasado su tope) o el orden adaptativo puede meter
    // una sección encima de lo visible: el LazyColumn se ancla al elemento que
    // vio y la página quedaría a media altura. Hasta que el usuario arrastre,
    // se mantiene arriba.
    var userScrolled by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) userScrolled = true
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (!userScrolled && (index != 0 || offset != 0)) listState.requestScrollToItem(0)
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PhotonneRefreshableScreen(
            indicatorTopPadding = reservedTop,
            isRefreshing = content.isRefreshing,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (content.isInitialLoading) {
                // Misma forma que las secciones: título y fila de tarjetas.
                CardRowsSkeleton(
                    contentPadding = PaddingValues(top = reservedTop),
                    cardWidth = CollectionTileWidth,
                    cardHeight = CollectionTileWidth,
                    cardSpacing = Spacing.md,
                    modifier = Modifier.hazeSource(hazeState)
                )
            } else LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                contentPadding = PaddingValues(
                    top = Spacing.sm + reservedTop,
                    bottom = Spacing.lg + floatingNavBarReservedHeight()
                )
            ) {
                collectionSections(content, baseUrl, actions, sections)
                item(key = "library") { LibraryRows(actions) }
                item(key = "customize") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(
                            onClick = onCustomize,
                            modifier = Modifier.padding(top = Spacing.md)
                        ) {
                            Text(stringResource(Res.string.collections_customize))
                        }
                    }
                }
            }
        }

        SubscreenFloatingChrome(
            title = stringResource(Res.string.tab_collections),
            onBack = null,
            scroll = SubscreenScroll(
                firstVisibleItemIndex = { listState.firstVisibleItemIndex },
                firstVisibleItemScrollOffset = { listState.firstVisibleItemScrollOffset },
                isScrollInProgress = { listState.isScrollInProgress },
                scrollToTopMinIndex = 3,
                onScrollToTop = { listState.animateScrollToItem(0) }
            ),
            hazeState = hazeState,
            onChromeVisibleChange = onChromeVisibleChange,
            actions = {
                IconButton(onClick = actions.onOpenSearch) {
                    Icon(PhotonneIcons.Search, contentDescription = stringResource(Res.string.tab_search))
                }
            }
        )
    }
}

private fun LazyListScope.collectionSections(
    content: CollectionsContent,
    baseUrl: String,
    actions: CollectionsActions,
    sections: List<CollectionSection>,
) {
    for (section in sections) when (section) {
        CollectionSection.Memories -> if (content.memories.isNotEmpty()) {
                item(key = "memories") {
                    SliderSection(
                        title = stringResource(Res.string.memories_strip_title),
                        onTitleClick = actions.onSeeAllMemories,
                        items = content.memories.take(SliderLimit),
                        key = { "memory:${it.id}" },
                        truncated = content.memories.size > SliderLimit,
                        seeAllSize = MemoryCardWidth to MemoryCardHeight,
                    ) { memory ->
                        MemoryTile(
                            memory = memory,
                            baseUrl = baseUrl,
                            isOpening = content.memoryOpeningId == memory.id,
                            onClick = { actions.onOpenMemory(memory) }
                        )
                    }
                }
            }
        CollectionSection.Pinned -> if (content.pinned.isNotEmpty()) {
                item(key = "pinned") {
                    SliderSection(
                        title = stringResource(Res.string.albums_section_pinned),
                        onTitleClick = actions.onSeeAllPinned,
                        items = content.pinned.take(SliderLimit),
                        key = { it.key },
                        truncated = content.pinned.size > SliderLimit,
                        seeAllSize = CollectionTileWidth to CollectionTileWidth,
                    ) { entry ->
                        Box(Modifier.width(CollectionTileWidth)) {
                            PinnedTile(entry = entry, baseUrl = baseUrl, onClick = { actions.onOpenPinned(entry) })
                        }
                    }
                }
            }
        CollectionSection.People -> if (content.people.isNotEmpty()) {
                item(key = "people") {
                    SliderSection(
                        title = stringResource(Res.string.people_title),
                        onTitleClick = actions.onSeeAllPeople,
                        items = content.people.take(SliderLimit),
                        key = { "person:${it.id}" },
                        truncated = content.people.size > SliderLimit,
                        seeAllSize = PersonTileWidth to PersonAvatarSize.dp,
                        spacing = Spacing.sm,
                    ) { person ->
                        PersonTile(person = person, baseUrl = baseUrl, onClick = { actions.onOpenPerson(person) })
                    }
                }
            }
        CollectionSection.Favorites -> if (content.favorites.isNotEmpty() || content.favoritesLoaded) {
                item(key = "favorites") {
                    if (content.favorites.isEmpty()) {
                        // Sin favoritos la sección no desaparece: explica cómo
                        // se llena, que es lo que no se descubre solo.
                        SectionTitle(stringResource(Res.string.favorites_title), onClick = actions.onOpenFavorites)
                        FavoritesHint()
                    } else {
                        SliderSection(
                            title = stringResource(Res.string.favorites_title),
                            onTitleClick = actions.onOpenFavorites,
                            items = content.favorites.take(SliderLimit).withIndex().toList(),
                            key = { "favorite:${it.value.id}" },
                            truncated = content.favorites.size > SliderLimit,
                            seeAllSize = FavoriteTileSize to FavoriteTileSize,
                            spacing = Spacing.sm,
                        ) { (index, item) ->
                            AssetThumbnailImage(
                                item = item,
                                baseUrl = baseUrl,
                                size = "Small",
                                modifier = Modifier
                                    .size(FavoriteTileSize)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable (role = Role.Button) { actions.onOpenFavorite(index) }
                            )
                        }
                    }
                }
            }
        CollectionSection.Map -> item(key = "map") {
                SectionTitle(stringResource(Res.string.map_title), onClick = actions.onOpenMap)
                MapPreview(
                    tileApiKey = content.mapTileApiKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .height(MapCardHeight)
                        .clip(MaterialTheme.shapes.large)
                        .clickable(role = Role.Button, onClick = actions.onOpenMap)
                )
            }
        CollectionSection.Albums -> if (content.albums.isNotEmpty() || content.albumsLoaded) {
                item(key = "albums") {
                    if (content.albums.isEmpty()) {
                        SectionTitle(stringResource(Res.string.albums_title), onClick = actions.onSeeAllAlbums)
                        EntryCard(
                            icon = PhotonneIcons.Add,
                            title = stringResource(Res.string.album_action_new),
                            subtitle = null,
                            onClick = actions.onCreateAlbum,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        )
                    } else {
                        SliderSection(
                            title = stringResource(Res.string.albums_title),
                            onTitleClick = actions.onSeeAllAlbums,
                            items = content.albums.take(SliderLimit),
                            key = { "album:${it.id}" },
                            truncated = content.albums.size > SliderLimit,
                            seeAllSize = CollectionTileWidth to CollectionTileWidth,
                        ) { album ->
                            Box(Modifier.width(CollectionTileWidth)) {
                                AlbumTile(album = album, baseUrl = baseUrl, onClick = { actions.onOpenAlbum(album) })
                            }
                        }
                    }
                }
            }
        // "Para organizar" va dentro de Carpetas: es su bandeja (fotos de la copia
        // del móvil por mover a una carpeta). La sección sale aunque aún no haya
        // carpetas si hay algo pendiente.
        CollectionSection.Folders -> if (content.folders.isNotEmpty() || content.organizePendingCount > 0) {
                item(key = "folders") {
                    SliderSection(
                        title = stringResource(Res.string.folders_title),
                        onTitleClick = actions.onSeeAllFolders,
                        subheader = if (content.organizePendingCount > 0) {
                            {
                                OrganizeRow(
                                    count = content.organizePendingCount,
                                    onClick = actions.onOpenOrganize
                                )
                            }
                        } else null,
                        items = content.folders.take(SliderLimit),
                        key = { "folder:${it.id}" },
                        truncated = content.folders.size > SliderLimit,
                        seeAllSize = CollectionTileWidth to CollectionTileWidth,
                    ) { folder ->
                        Box(Modifier.width(CollectionTileWidth)) {
                            FolderTile(folder = folder, baseUrl = baseUrl, onClick = { actions.onOpenFolder(folder) })
                        }
                    }
                }
            }
        CollectionSection.Explore -> if (content.exploreThemes.isNotEmpty()) {
                item(key = "explore") {
                    SliderSection(
                        title = stringResource(Res.string.explore_title),
                        onTitleClick = actions.onSeeAllExplore,
                        items = content.exploreThemes.take(SliderLimit),
                        key = { "theme:${it.key}" },
                        truncated = content.exploreThemes.size > SliderLimit,
                        seeAllSize = ThemeCardSize to ThemeCardSize,
                    ) { theme ->
                        ThemeCard(theme = theme, baseUrl = baseUrl, onClick = { actions.onOpenTheme(theme.key) })
                    }
                }
            }
    }
}

/**
 * Título de sección que abre su página completa. Título + chevron son un solo
 * objetivo táctil, como la cabecera de la tira de Recuerdos de Fotos.
 */
@Composable
internal fun SectionTitle(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = Spacing.md, top = Spacing.md)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                heading()
            }
            .padding(horizontal = Spacing.xs, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            imageVector = PhotonneIcons.Chevron,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xxs)
        )
    }
}

@Composable
private fun <T> SliderSection(
    title: String,
    onTitleClick: () -> Unit,
    items: List<T>,
    key: (T) -> String,
    truncated: Boolean,
    seeAllSize: Pair<Dp, Dp>,
    spacing: Dp = Spacing.md,
    /** Entre el título y el slider (p. ej. "Para organizar" en Carpetas). */
    subheader: (@Composable () -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(title, onClick = onTitleClick)
        subheader?.invoke()
        if (items.isNotEmpty()) LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            items(items, key = key) { itemContent(it) }
            if (truncated) {
                item(key = "see-all") {
                    SeeAllTile(width = seeAllSize.first, height = seeAllSize.second, onClick = onTitleClick)
                }
            }
        }
    }
}

/** Última tarjeta de un slider recortado: lleva a la página completa. */
@Composable
private fun SeeAllTile(width: Dp, height: Dp, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconCircle(icon = PhotonneIcons.Chevron, compact = true)
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(Res.string.search_discover_see_all),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MemoryTile(memory: Memory, baseUrl: String, isOpening: Boolean, onClick: () -> Unit) {
    MemoryCardFace(
        coverUrl = memory.coverAssetId?.let { "$baseUrl/api/assets/$it/thumbnail?size=Large" },
        contentDescription = memory.title,
        title = memory.title,
        subtitle = memory.subtitle,
        modifier = Modifier
            .size(width = MemoryCardWidth, height = MemoryCardHeight)
            .clickable(role = Role.Button, enabled = !isOpening, onClick = onClick),
    ) {
        // El feed solo trae la portada: abrir es una petición, así que se dice.
        if (isOpening) {
            Box(
                modifier = Modifier.fillMaxSize().background(PhotonneColors.scrimLight),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }
}

@Composable
private fun PersonTile(person: Person, baseUrl: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(PersonTileWidth)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        PersonAvatar(person = person, baseUrl = baseUrl, sizeDp = PersonAvatarSize)
        Text(
            text = person.name ?: stringResource(Res.string.people_unnamed),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun AlbumTile(album: AlbumSummary, baseUrl: String, onClick: () -> Unit) {
    CollectionCard(
        title = album.name,
        thumbnail = { AlbumCover(album, baseUrl, large = true) },
        onClick = onClick,
        count = album.assetCount,
        badges = if (album.isPinned) {
            {
                OverlayIconBadge(
                    icon = PhotonneIcons.PinActive,
                    contentDescription = stringResource(Res.string.albums_badge_pinned)
                )
            }
        } else null
    )
}

/**
 * Carpeta con la foto más reciente de portada (el servidor ya la manda como
 * firstAssetId); el icono de carpeta si está vacía.
 */
@Composable
internal fun FolderTile(folder: FolderSummary, baseUrl: String, onClick: () -> Unit) {
    CollectionCard(
        title = folder.name.ifBlank { folder.path },
        thumbnail = {
            CollectionCover(
                model = folder.firstAssetId?.let { "$baseUrl/api/assets/$it/thumbnail?size=Medium" },
                contentDescription = folder.name
            ) { FolderGlyph(large = true) }
        },
        onClick = onClick,
        count = folder.assetCount,
        badges = if (folder.isPinned) {
            {
                OverlayIconBadge(
                    icon = PhotonneIcons.PinActive,
                    contentDescription = stringResource(Res.string.albums_badge_pinned)
                )
            }
        } else null
    )
}

@Composable
internal fun PinnedTile(entry: PinnedEntry, baseUrl: String, onClick: () -> Unit) {
    when (entry) {
        is PinnedEntry.Album -> AlbumTile(entry.album, baseUrl, onClick)
        is PinnedEntry.Folder -> FolderTile(entry.folder, baseUrl, onClick)
    }
}

/**
 * "Para organizar" dentro de la sección Carpetas: fila compacta en el
 * contenedor primario (pide acción), con el recuento a la vista.
 */
@Composable
private fun OrganizeRow(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.sm)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Inbox,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Column(modifier = Modifier.weight(1f).padding(start = Spacing.md)) {
            Text(
                text = stringResource(Res.string.organize_inbox_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = stringResource(Res.string.organize_inbox_count_format, count),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Icon(
            imageVector = PhotonneIcons.Chevron,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/**
 * Pie de Colecciones: Vídeos, Archivados y Papelera, destinos sin portada
 * (Archivados y Papelera vivían antes en la rejilla de Más). Filas, no
 * slider: Vídeos se abre como lista completa; Favoritos y Mapa sí tienen
 * sección que hojear.
 */
@Composable
private fun LibraryRows(actions: CollectionsActions) {
    SettingsGroup(
        modifier = Modifier
            .contentWidth()
            .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.xl)
    ) {
        SettingsItem(
            headline = stringResource(Res.string.videos_title),
            leadingIcon = PhotonneIcons.Videos,
            onClick = actions.onOpenVideos,
            headlineMaxLines = 1
        )
        SettingsItem(
            headline = stringResource(Res.string.archive_title),
            leadingIcon = PhotonneIcons.Archive,
            onClick = actions.onOpenArchived,
            headlineMaxLines = 1,
            showDivider = true
        )
        SettingsItem(
            headline = stringResource(Res.string.trash_title),
            leadingIcon = PhotonneIcons.Delete,
            onClick = actions.onOpenTrash,
            headlineMaxLines = 1,
            showDivider = true
        )
    }
}

/** Favoritos vacío: cómo se llena, en una fila discreta. */
@Composable
private fun FavoritesHint() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = PhotonneIcons.Favorite,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f).padding(start = Spacing.md)) {
            Text(
                text = stringResource(Res.string.collections_favorites_empty_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(Res.string.collections_favorites_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Un tema de Explorar en Colecciones: su portada más reciente y cuántos recuerdos tiene. */
data class ExploreTheme(
    val key: String,
    val title: String,
    val cover: Memory,
    val count: Int,
)

@Composable
private fun ThemeCard(theme: ExploreTheme, baseUrl: String, onClick: () -> Unit) {
    MemoryCardFace(
        coverUrl = theme.cover.coverAssetId?.let { "$baseUrl/api/assets/$it/thumbnail?size=Medium" },
        contentDescription = theme.title,
        title = theme.title,
        subtitle = pluralStringResource(Res.plurals.explore_theme_count, theme.count, theme.count),
        compact = true,
        modifier = Modifier
            .size(ThemeCardSize)
            .clickable(role = Role.Button, onClick = onClick),
    )
}
