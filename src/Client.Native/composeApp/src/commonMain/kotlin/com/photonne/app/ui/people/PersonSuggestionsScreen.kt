package com.photonne.app.ui.people

import com.photonne.app.ui.theme.IconSize
import com.photonne.app.resources.people_queue_accept
import com.photonne.app.resources.people_queue_dismiss
import com.photonne.app.resources.people_queue_question
import com.photonne.app.resources.people_queue_empty_hint
import com.photonne.app.resources.people_queue_empty
import com.photonne.app.resources.people_queue_title
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.photonne.app.data.models.PersonSuggestion
import com.photonne.app.data.api.rememberApiBaseUrl
import com.photonne.app.ui.main.SubscreenFloatingChrome
import com.photonne.app.ui.main.SubscreenScroll
import com.photonne.app.ui.main.floatingNavBarReservedHeight
import com.photonne.app.ui.main.subscreenChromeReservedTop
import com.photonne.app.resources.Res
import com.photonne.app.resources.action_more
import com.photonne.app.resources.people_action_suggestions_accept_all
import com.photonne.app.resources.people_action_suggestions_dismiss_all
import com.photonne.app.resources.people_suggestions_accept
import com.photonne.app.resources.people_suggestions_dismiss
import com.photonne.app.resources.people_suggestions_empty
import com.photonne.app.resources.people_suggestions_title
import com.photonne.app.resources.people_unnamed
import com.photonne.app.ui.theme.PhotonneColors
import com.photonne.app.ui.theme.EmptyState
import com.photonne.app.ui.theme.PhotonneIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.photonne.app.ui.grid.LoadMoreEffect
import com.photonne.app.ui.grid.LoadMoreErrorFooter
import androidx.compose.foundation.lazy.grid.GridItemSpan
import org.jetbrains.compose.resources.stringResource
import com.photonne.app.ui.theme.GridCirclesSkeleton
import com.photonne.app.ui.theme.Spacing

@Composable
fun PersonSuggestionsScreen(
    state: PersonSuggestionsUiState,
    title: String,
    isBulkMutating: Boolean,
    onAccept: (faceId: String) -> Unit,
    onDismissFace: (faceId: String) -> Unit,
    onLoadMore: () -> Unit,
    onOpen: () -> Unit,
    onBack: () -> Unit,
    onAcceptAll: () -> Unit,
    onDismissAll: () -> Unit,
    onRefresh: () -> Unit = onOpen,
    onChromeVisibleChange: (Boolean) -> Unit = {}
) {
    val apiBaseUrl = rememberApiBaseUrl()
    val hazeState = remember { HazeState() }
    val gridState = rememberLazyGridState()
    val reservedTop = subscreenChromeReservedTop()

    LaunchedEffect(Unit) { onOpen() }

    com.photonne.app.ui.theme.PhotonneRefreshableScreen(
        indicatorTopPadding = reservedTop,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isInitialLoading ->
                // Caras redondas como las sugerencias, no una rejilla de fotos.
                GridCirclesSkeleton(
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = 12.dp + reservedTop,
                        end = 12.dp,
                        bottom = 12.dp + floatingNavBarReservedHeight()
                    ),
                    cellMinSize = 130.dp,
                    horizontalSpacing = Spacing.sm,
                    verticalSpacing = Spacing.md
                )
            state.error != null && state.items.isEmpty() ->
                com.photonne.app.ui.error.FullScreenError(
                    error = state.error,
                    onRetry = onOpen,
                    modifier = Modifier.padding(top = reservedTop)
                )
            state.isEmpty ->
                EmptyState(
                    icon = PhotonneIcons.FaceSuggestions,
                    title = stringResource(
                        if (state.isQueue) Res.string.people_queue_empty else Res.string.people_suggestions_empty
                    ),
                    subtitle = if (state.isQueue) stringResource(Res.string.people_queue_empty_hint) else null,
                    modifier = Modifier.padding(top = reservedTop)
                )
            else -> {
                LoadMoreEffect(
                    gridState = gridState,
                    threshold = 6,
                    canLoadMore = state.hasMore && !state.isAppending &&
                        state.appendError == null,
                    items = state.items,
                    onLoadMore = onLoadMore
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 130.dp),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = 12.dp + reservedTop,
                        end = 12.dp,
                        bottom = 12.dp + floatingNavBarReservedHeight()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxSize().hazeSource(hazeState)
                ) {
                    items(state.items, key = { it.id }) { suggestion ->
                        SuggestionCard(
                            suggestion = suggestion,
                            baseUrl = apiBaseUrl,
                            isPending = suggestion.id in state.pendingFaceIds,
                            onAccept = { onAccept(suggestion.id) },
                            onDismiss = { onDismissFace(suggestion.id) }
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

        SubscreenFloatingChrome(
            title = if (state.isQueue) stringResource(Res.string.people_queue_title)
            else stringResource(
                Res.string.people_suggestions_title,
                title.takeIf { it.isNotBlank() } ?: stringResource(Res.string.people_unnamed)
            ),
            onBack = onBack,
            scroll = SubscreenScroll(
                firstVisibleItemIndex = { gridState.firstVisibleItemIndex },
                firstVisibleItemScrollOffset = { gridState.firstVisibleItemScrollOffset },
                isScrollInProgress = { gridState.isScrollInProgress },
                scrollToTopMinIndex = 6,
                onScrollToTop = {
                    if (gridState.firstVisibleItemIndex > 24) gridState.scrollToItem(24)
                    gridState.animateScrollToItem(0)
                }
            ),
            hazeState = hazeState,
            onChromeVisibleChange = onChromeVisibleChange,
            actions = {
                // "Todas" acts on one person: the queue mixes several, so it has none.
                if (!state.isQueue) {
                    SuggestionsOverflowMenu(
                        enabled = !isBulkMutating,
                        onAcceptAll = onAcceptAll,
                        onDismissAll = onDismissAll
                    )
                }
            }
        )
    }
    }
}

@Composable
private fun SuggestionsOverflowMenu(
    enabled: Boolean,
    onAcceptAll: () -> Unit,
    onDismissAll: () -> Unit
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }, enabled = enabled) {
            Icon(PhotonneIcons.More, contentDescription = stringResource(Res.string.action_more))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.people_action_suggestions_accept_all)) },
                leadingIcon = { Icon(PhotonneIcons.AcceptAll, contentDescription = null) },
                onClick = { menuOpen = false; onAcceptAll() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.people_action_suggestions_dismiss_all)) },
                leadingIcon = { Icon(PhotonneIcons.ClearAll, contentDescription = null) },
                onClick = { menuOpen = false; onDismissAll() }
            )
        }
    }
}

@Composable
private fun SuggestionCard(
    suggestion: PersonSuggestion,
    baseUrl: String,
    isPending: Boolean,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = "$baseUrl/api/faces/${suggestion.id}/thumbnail",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isPending) {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .background(PhotonneColors.scrimLight),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(IconSize.md)
                    )
                }
            }
        }
        // In the queue each face may be someone else: say who.
        val who = suggestion.personId?.let {
            suggestion.personName?.takeIf { name -> name.isNotBlank() } ?: stringResource(Res.string.people_unnamed)
        }
        if (who != null) {
            Text(
                text = stringResource(Res.string.people_queue_question, who),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = onDismiss, enabled = !isPending) {
                Icon(
                    PhotonneIcons.Close,
                    contentDescription = if (who != null) stringResource(Res.string.people_queue_dismiss, who)
                    else stringResource(Res.string.people_suggestions_dismiss),
                    tint = MaterialTheme.colorScheme.error
                )
            }
            IconButton(onClick = onAccept, enabled = !isPending) {
                Icon(
                    PhotonneIcons.Check,
                    contentDescription = if (who != null) stringResource(Res.string.people_queue_accept, who)
                    else stringResource(Res.string.people_suggestions_accept),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
