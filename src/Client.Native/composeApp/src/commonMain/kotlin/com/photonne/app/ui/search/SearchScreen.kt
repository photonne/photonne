package com.photonne.app.ui.search

import com.photonne.app.ui.theme.IconSize
import com.photonne.app.data.search.PinnedSearchFilter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.graphics.SolidColor
import com.photonne.app.data.api.rememberApiBaseUrl
import com.photonne.app.resources.action_close
import com.photonne.app.resources.action_more
import com.photonne.app.resources.search_filters_only_text
import com.photonne.app.resources.search_semantic_capped
import com.photonne.app.resources.search_semantic_unavailable
import com.photonne.app.ui.main.SearchFieldPill
import com.photonne.app.ui.main.SubscreenFloatingChrome
import com.photonne.app.ui.main.SubscreenScroll
import com.photonne.app.ui.main.subscreenChromeReservedTop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.photonne.app.resources.Res
import com.photonne.app.resources.search_clear_all
import com.photonne.app.resources.search_pinned_remove
import com.photonne.app.resources.search_empty_results
import com.photonne.app.resources.search_filters
import com.photonne.app.resources.search_input_hint
import com.photonne.app.resources.search_media_type_only_photos
import com.photonne.app.resources.search_media_type_only_videos
import com.photonne.app.resources.search_mode_semantic
import com.photonne.app.resources.search_mode_text
import androidx.compose.foundation.layout.PaddingValues
import com.photonne.app.ui.grid.AssetGrid
import com.photonne.app.ui.grid.PhotoGridScrubberOverlay
import com.photonne.app.ui.grid.rememberAssetGridSelectionGestures
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.theme.AssetGridSkeleton
import com.photonne.app.ui.theme.EmptyState
import com.photonne.app.ui.theme.MenuCheckSlot
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PhotonneRefreshableScreen
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.Spacing

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onItemClick: (Int) -> Unit,
    onItemLongClick: (Int) -> Unit,
    onOpenFilters: () -> Unit,
    onBack: () -> Unit = {},
    onOpenMemories: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    onOpenVideos: () -> Unit = {},
    onOpenPeople: () -> Unit = {},
    onOpenScenes: () -> Unit = {},
    onOpenObjects: () -> Unit = {},
    onChromeVisibleChange: (Boolean) -> Unit = {}
) {
    val apiBaseUrl = rememberApiBaseUrl()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.ensureFacetsLoaded() }
    com.photonne.app.ui.main.ResultSnackbar(
        message = if (state.semanticUnavailable) {
            stringResource(Res.string.search_semantic_unavailable)
        } else null,
        onShown = viewModel::consumeSemanticUnavailable
    )

    val gridState = rememberLazyGridState()
    val hazeState = remember { HazeState() }
    // Con una selección activa manda la cápsula de selección, en el mismo hueco
    // que el cromo flotante: el buscador no dibuja el suyo pero sigue reservando
    // su hueco, así que la selección no mueve la rejilla.
    val gestures = rememberAssetGridSelectionGestures(viewModel::applySelection)
    val selecting = state.isSelectionActive
    val reservedTop = subscreenChromeReservedTop()

    Box(modifier = Modifier.fillMaxSize()) {
        PhotonneRefreshableScreen(
            indicatorTopPadding = reservedTop,
            isRefreshing = state.isLoading && state.results.isNotEmpty(),
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading && state.results.isEmpty() ->
                        AssetGridSkeleton(
                            contentPadding = PaddingValues(
                                top = reservedTop,
                                bottom = floatingNavBarReservedHeight()
                            )
                        )
                    state.error?.userMessage != null && state.results.isEmpty() ->
                        com.photonne.app.ui.error.FullScreenError(
                            error = state.error,
                            onRetry = viewModel::refresh,
                            modifier = Modifier.padding(top = reservedTop)
                        )
                    !state.hasCriteriaForMode ->
                        SearchDiscover(
                            state = state,
                            baseUrl = apiBaseUrl,
                            contentPadding = PaddingValues(
                                top = reservedTop,
                                bottom = floatingNavBarReservedHeight()
                            ),
                            onOpenMemories = onOpenMemories,
                            onOpenMap = onOpenMap,
                            onOpenVideos = onOpenVideos,
                            onOpenPeople = onOpenPeople,
                            onOpenScenes = onOpenScenes,
                            onOpenObjects = onOpenObjects,
                            onPersonClick = viewModel::showResultsForPerson,
                            onSceneClick = viewModel::showResultsForSceneLabel,
                            onObjectClick = viewModel::showResultsForObjectLabel,
                            modifier = Modifier.hazeSource(hazeState),
                            recent = recent,
                            onRecentClick = viewModel::applyRecent,
                            onClearRecent = viewModel::clearRecent,
                            onPlaceClick = { place ->
                                viewModel.showResultsFor(PinnedSearchFilter.Place(place.id, place.name))
                            }
                        )
                    state.results.isEmpty() ->
                        // Los chips de filtro siguen visibles con cero
                        // resultados: son la explicación de por qué no hay
                        // nada, y tocarlos abre la hoja para relajarlos.
                        Column(modifier = Modifier.fillMaxSize().padding(top = reservedTop)) {
                            ActiveFiltersRow(state = state, onClick = onOpenFilters, onClearPinned = viewModel::clearPinned)
                            Box(modifier = Modifier.weight(1f)) {
                                EmptyState(
                                    icon = PhotonneIcons.NoResults,
                                    title = stringResource(Res.string.search_empty_results)
                                )
                            }
                        }
                    else -> AssetGrid(
                        items = state.results,
                        baseUrl = apiBaseUrl,
                        gridState = gridState,
                        onItemClick = onItemClick,
                        onItemLongClick = onItemLongClick,
                        selectedIds = state.selection,
                        hasMore = state.hasMore,
                        isAppending = state.isAppending,
                        isInitialLoading = state.isLoading,
                        onLoadMore = viewModel::loadMore,
                        appendFailed = state.appendError != null,
                        dragSelect = gestures.dragSelect,
                        contentPadding = PaddingValues(
                            top = reservedTop,
                            bottom = floatingNavBarReservedHeight()
                        ),
                        // Los filtros activos viajan como cabecera de la rejilla:
                        // se desplazan con los resultados en vez de flotar.
                        header = {
                            Column {
                                ActiveFiltersRow(state = state, onClick = onOpenFilters, onClearPinned = viewModel::clearPinned)
                                // La semántica no pagina: con el tope lleno se
                                // dice, en vez de dar a entender que no hay más.
                                if (state.semanticCapped) {
                                    Text(
                                        text = stringResource(
                                            Res.string.search_semantic_capped,
                                            SearchViewModel.SEMANTIC_LIMIT
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            horizontal = Spacing.md,
                                            vertical = Spacing.xs
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize().hazeSource(hazeState)
                    )
                }
            }
        }

        // La fecha central + mango salen siempre (el mes de cada foto es un dato
        // real aunque el orden sea por relevancia); el carril de años solo si el
        // resultado resulta ir en orden de fecha (lo decide buildAssetYearMarkers).
        // El filtro activo es la cabecera de la rejilla → headerCount=1.
        PhotoGridScrubberOverlay(
            gridState = gridState,
            items = state.results,
            headerCount = 1,
            reservedTop = reservedTop,
            reservedBottom = floatingNavBarReservedHeight(),
            selectionActive = selecting,
            hazeState = hazeState,
        )

        if (!selecting) {
            SubscreenFloatingChrome(
                title = "",
                onBack = onBack,
                titleContent = {
                    SearchFieldPill(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        onClear = { viewModel.setQuery("") },
                        placeholder = stringResource(Res.string.search_input_hint),
                        modifier = Modifier.weight(1f)
                    )
                },
                scroll = SubscreenScroll(
                    firstVisibleItemIndex = { gridState.firstVisibleItemIndex },
                    firstVisibleItemScrollOffset = { gridState.firstVisibleItemScrollOffset },
                    isScrollInProgress = { gridState.isScrollInProgress },
                    scrollToTopMinIndex = 8,
                    onScrollToTop = { gridState.animateScrollToItem(0) }
                ),
                hazeState = hazeState,
                onChromeVisibleChange = onChromeVisibleChange,
                actions = {
                    val filtersOnlyTextMessage =
                        stringResource(Res.string.search_filters_only_text)
                    val snackbar = com.photonne.app.ui.main.LocalSnackbarController.current
                    IconButton(
                        onClick = {
                            // Deshabilitarlo sin más no explicaba nada: en
                            // semántica el toque cuenta por qué no aplica.
                            if (state.mode == SearchMode.Text) onOpenFilters()
                            else snackbar?.show(filtersOnlyTextMessage)
                        }
                    ) {
                        Icon(
                            PhotonneIcons.Filter,
                            contentDescription = stringResource(Res.string.search_filters),
                            tint = if (state.activeFilterCount > 0)
                                MaterialTheme.colorScheme.primary
                            else LocalContentColor.current
                        )
                    }
                    SearchModeMenu(
                        mode = state.mode,
                        onModeChange = viewModel::setMode,
                        canClear = state.hasAnyCriteria,
                        onClearAll = viewModel::clearAll
                    )
                }
            )
        }
    }
}

// Modo de búsqueda (Texto/Semántica) y limpiar, como botón de menú dentro de la
// cápsula de acciones en vez de una fila de chips que ocupa una línea entera.
@Composable
private fun SearchModeMenu(
    mode: SearchMode,
    onModeChange: (SearchMode) -> Unit,
    canClear: Boolean,
    onClearAll: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(PhotonneIcons.More, contentDescription = stringResource(Res.string.action_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.search_mode_text)) },
                onClick = { onModeChange(SearchMode.Text); expanded = false },
                leadingIcon = { MenuCheckSlot(checked = mode == SearchMode.Text) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.search_mode_semantic)) },
                onClick = { onModeChange(SearchMode.Semantic); expanded = false },
                leadingIcon = { MenuCheckSlot(checked = mode == SearchMode.Semantic) }
            )
            if (canClear) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.search_clear_all)) },
                    leadingIcon = { Icon(PhotonneIcons.ClearAll, contentDescription = null) },
                    onClick = { onClearAll(); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun ActiveFiltersRow(
    state: SearchUiState,
    onClick: () -> Unit = {},
    onClearPinned: () -> Unit = {}
) {
    val mediaTypeLabel = when (state.mediaType) {
        SearchMediaType.Image -> stringResource(Res.string.search_media_type_only_photos)
        SearchMediaType.Video -> stringResource(Res.string.search_media_type_only_videos)
        null -> null
    }
    val chips = remember(state, mediaTypeLabel) {
        buildList {
            if (mediaTypeLabel != null) add(mediaTypeLabel)
            if (state.from != null || state.to != null) {
                add(
                    state.from?.let(::formatFilterDate).orEmpty() + " — " +
                        state.to?.let(::formatFilterDate).orEmpty()
                )
            }
            if (state.ocrText.isNotBlank()) add("OCR: ${state.ocrText}")
            if (state.selectedPersonIds.isNotEmpty()) {
                val names = state.selectedPersonIds
                    .mapNotNull { id -> state.people.firstOrNull { it.id == id }?.name }
                    .take(2)
                val rest = state.selectedPersonIds.size - names.size
                add((names.takeIf { it.isNotEmpty() }
                    ?.joinToString(", ") ?: "")
                    .let { if (rest > 0) "$it +$rest" else it }
                    .ifBlank { "${state.selectedPersonIds.size}" })
            }
            for (label in state.selectedObjectLabels) add(label)
            for (label in state.selectedSceneLabels) add(label)
        }
    }
    val pinned = state.pinned
    if (chips.isEmpty() && pinned == null) return
    val removeLabel = pinned?.let { stringResource(Res.string.search_pinned_remove, it.label) }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
    ) {
        // Lo que se tocó en el visor (etiqueta, cámara, lugar) no tiene control
        // en la hoja de filtros: su chip se quita con la ✕.
        if (pinned != null) {
            item(key = "pinned") {
                InputChip(
                    selected = true,
                    onClick = onClearPinned,
                    label = { Text(pinned.label) },
                    trailingIcon = {
                        Icon(PhotonneIcons.Close, contentDescription = removeLabel, modifier = Modifier.size(IconSize.chip))
                    }
                )
            }
        }
        items(chips) { chip ->
            AssistChip(onClick = onClick, label = { Text(chip) })
        }
    }
}
