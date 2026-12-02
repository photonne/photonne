package com.photonne.app.ui.people

import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.pluralStringResource
import com.photonne.app.ui.theme.EntryCard
import com.photonne.app.resources.people_queue_subtitle
import com.photonne.app.resources.people_queue_title
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import com.photonne.app.ui.main.SearchFieldPill
import com.photonne.app.resources.people_picker_search_placeholder
import com.photonne.app.resources.people_action_search
import com.photonne.app.resources.people_search_no_results
import com.photonne.app.resources.people_sort_face_count
import com.photonne.app.resources.people_sort_name
import com.photonne.app.resources.people_sort_unnamed_first
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.photonne.app.data.models.Person
import com.photonne.app.data.api.rememberApiBaseUrl
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_more
import com.photonne.app.resources.people_action_hide_hidden
import com.photonne.app.resources.people_action_recluster
import com.photonne.app.resources.people_action_show_hidden
import com.photonne.app.resources.people_empty_subtitle
import com.photonne.app.resources.people_empty_title
import com.photonne.app.resources.people_title
import com.photonne.app.resources.people_unnamed
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.main.SubscreenFloatingChrome
import com.photonne.app.ui.main.SubscreenScroll
import com.photonne.app.ui.main.subscreenChromeReservedTop
import com.photonne.app.ui.theme.GridCirclesSkeleton
import com.photonne.app.ui.theme.EmptyState
import com.photonne.app.ui.theme.MenuCheckSlot
import com.photonne.app.ui.theme.PhotonneIcons
import com.photonne.app.ui.theme.PhotonneRefreshableScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.photonne.app.ui.grid.LoadMoreEffect
import com.photonne.app.ui.grid.LoadMoreErrorFooter
import androidx.compose.foundation.lazy.grid.GridItemSpan
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.Spacing

@Composable
fun PeopleScreen(
    state: PeopleUiState,
    onPersonClick: (Person) -> Unit,
    onLoadMore: () -> Unit,
    onLoad: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onRecluster: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleSearch: () -> Unit = {},
    onSearchChange: (String) -> Unit = {},
    onSortChange: (PeopleSort) -> Unit = {},
    onChromeVisibleChange: (Boolean) -> Unit = {},
    /** Faces waiting in "¿Quién es?"; with none, there is no entry. */
    queueCount: Int = 0,
    onOpenQueue: () -> Unit = {}
) {
    val apiBaseUrl = rememberApiBaseUrl()
    // Fuente de blur del cromo: la rejilla que scrollea por detrás, de la que
    // las cápsulas son HERMANAS — la regla de Haze.
    val hazeState = remember { HazeState() }
    // Hoisted out of the `else` branch: the chrome follows this scroll, and the
    // empty / loading / error branches need the same bar (and its back button).
    val gridState = rememberLazyGridState()
    val reservedTop = subscreenChromeReservedTop()

    LaunchedEffect(Unit) { onLoad() }

    PhotonneRefreshableScreen(
        indicatorTopPadding = reservedTop,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isInitialLoading ->
                    // Misma rejilla de caras que el contenido (columnas,
                    // separación y reserva del cromo).
                    GridCirclesSkeleton(
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            top = 12.dp + reservedTop,
                            end = 12.dp,
                            bottom = 12.dp + floatingNavBarReservedHeight()
                        )
                    )
                state.error != null && state.people.isEmpty() ->
                    com.photonne.app.ui.error.FullScreenError(
                        error = state.error,
                        onRetry = onRefresh,
                        modifier = Modifier.padding(top = reservedTop)
                    )
                state.isNoResults ->
                    EmptyState(
                        icon = PhotonneIcons.NoResults,
                        title = stringResource(Res.string.people_search_no_results, state.search.trim())
                    )
                state.isEmpty ->
                    EmptyState(
                        icon = PhotonneIcons.People,
                        title = stringResource(Res.string.people_empty_title),
                        subtitle = stringResource(Res.string.people_empty_subtitle)
                    )
                else -> {
                    LoadMoreEffect(
                        gridState = gridState,
                        threshold = 6,
                        canLoadMore = state.hasMore && !state.isAppending &&
                            !state.isInitialLoading && state.appendError == null,
                        items = state.people,
                        onLoadMore = onLoadMore
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 88.dp),
                        state = gridState,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            // Reserva el cromo flotante: la rejilla pasa por
                            // debajo al scrollear, pero en reposo la primera
                            // fila no queda escondida detrás de la barra.
                            top = 12.dp + reservedTop,
                            end = 12.dp,
                            bottom = 12.dp + floatingNavBarReservedHeight()
                        ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize().hazeSource(hazeState)
                    ) {
                        if (queueCount > 0) {
                            item(key = "queue", span = { GridItemSpan(maxLineSpan) }) {
                                EntryCard(
                                    icon = PhotonneIcons.FaceSuggestions,
                                    title = stringResource(Res.string.people_queue_title),
                                    subtitle = pluralStringResource(
                                        Res.plurals.people_queue_subtitle, queueCount, queueCount
                                    ),
                                    onClick = onOpenQueue,
                                    emphasized = true,
                                    modifier = Modifier.padding(bottom = Spacing.xs)
                                )
                            }
                        }
                        items(state.people, key = { it.id }) { person ->
                            PersonCard(
                                modifier = Modifier.animateItem(),
                                person = person,
                                baseUrl = apiBaseUrl,
                                onClick = { onPersonClick(person) }
                            )
                        }
                        if (state.appendError != null) {
                            item(key = "append-error", span = { GridItemSpan(maxLineSpan) }) {
                                LoadMoreErrorFooter(onRetry = onLoadMore)
                            }
                        }
                    }
                }
            }

            val searching = state.isSearchActive
            SubscreenFloatingChrome(
                title = if (searching) "" else stringResource(Res.string.people_title),
                // Al buscar, atrás cierra la búsqueda (como en Álbumes).
                onBack = if (searching) onToggleSearch else onBack,
                titleContent = if (searching) {
                    {
                        SearchFieldPill(
                            value = state.search,
                            onValueChange = onSearchChange,
                            onClear = { onSearchChange("") },
                            placeholder = stringResource(Res.string.people_picker_search_placeholder),
                            autofocus = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else null,
                scroll = SubscreenScroll(
                    firstVisibleItemIndex = { gridState.firstVisibleItemIndex },
                    firstVisibleItemScrollOffset = { gridState.firstVisibleItemScrollOffset },
                    isScrollInProgress = { gridState.isScrollInProgress },
                    scrollToTopMinIndex = SCROLL_TO_TOP_MIN_CELL,
                    onScrollToTop = {
                        if (gridState.firstVisibleItemIndex > SCROLL_TO_TOP_SNAP_CELL) {
                            gridState.scrollToItem(SCROLL_TO_TOP_SNAP_CELL)
                        }
                        gridState.animateScrollToItem(0)
                    }
                ),
                hazeState = hazeState,
                onChromeVisibleChange = onChromeVisibleChange,
                actions = {
                    if (!searching) {
                        IconButton(onClick = onToggleSearch) {
                            Icon(
                                PhotonneIcons.Search,
                                contentDescription = stringResource(Res.string.people_action_search)
                            )
                        }
                    }
                    PeopleOverflowMenu(
                        showHidden = state.showHidden,
                        sort = state.sort,
                        onRecluster = onRecluster,
                        onToggleHidden = onToggleHidden,
                        onSortChange = onSortChange
                    )
                }
            )
        }
    }
}

/** Recluster / show-hidden, moved off the Scaffold's docked bar into the
 * floating chrome's trailing capsule. */
@Composable
private fun PeopleOverflowMenu(
    showHidden: Boolean,
    sort: PeopleSort,
    onRecluster: () -> Unit,
    onToggleHidden: () -> Unit,
    onSortChange: (PeopleSort) -> Unit
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(
                PhotonneIcons.More,
                contentDescription = stringResource(Res.string.action_more)
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            // Orden: tres opciones excluyentes, marcadas con un check como un
            // grupo de radio (el menú no tiene otro afford para "elige una").
            PeopleSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                when (option) {
                                    PeopleSort.FaceCount -> Res.string.people_sort_face_count
                                    PeopleSort.Name -> Res.string.people_sort_name
                                    PeopleSort.UnnamedFirst -> Res.string.people_sort_unnamed_first
                                }
                            )
                        )
                    },
                    leadingIcon = { MenuCheckSlot(checked = option == sort) },
                    onClick = { menuOpen = false; onSortChange(option) }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.people_action_recluster)) },
                leadingIcon = { Icon(PhotonneIcons.Refresh, contentDescription = null) },
                onClick = { menuOpen = false; onRecluster() }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (showHidden) stringResource(Res.string.people_action_hide_hidden)
                        else stringResource(Res.string.people_action_show_hidden)
                    )
                },
                leadingIcon = {
                    Icon(
                        if (showHidden) PhotonneIcons.Hide else PhotonneIcons.Show,
                        contentDescription = null
                    )
                },
                onClick = { menuOpen = false; onToggleHidden() }
            )
        }
    }
}

/** Cells scrolled past before the back-to-top pill appears (~3 rows of faces). */
private const val SCROLL_TO_TOP_MIN_CELL = 12

/** Where the tap teleports to before animating the rest of the way up. */
private const val SCROLL_TO_TOP_SNAP_CELL = 48

@Composable
private fun PersonCard(
    person: Person,
    baseUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = person.name?.takeIf { it.isNotBlank() }
        ?: stringResource(Res.string.people_unnamed)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            person.coverFaceId?.let { faceId ->
                AsyncImage(
                    model = "$baseUrl/api/faces/$faceId/thumbnail",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (person.faceCount > 0) {
            Text(
                text = "${person.faceCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
