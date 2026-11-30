package com.photonne.app.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.asset.AssetDetailRepository
import com.photonne.app.data.error.ErrorMessages
import com.photonne.app.data.folder.FoldersRepository
import com.photonne.app.data.error.UiError
import com.photonne.app.data.error.UiErrorFactory
import com.photonne.app.data.models.TimelineItem
import com.photonne.app.data.models.TimelineYearSummary
import com.photonne.app.data.timeline.TimelineBucketState
import com.photonne.app.data.timeline.TimelineBucketStore
import com.photonne.app.ui.selection.SelectionPatch
import com.photonne.app.ui.selection.applying
import com.photonne.app.ui.selection.toggled
import com.photonne.app.ui.selection.toggledAll
import com.photonne.app.ui.selection.withSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.photonne.app.data.events.AssetMutation
import com.photonne.app.data.events.AssetMutationBus

data class TimelineUiState(
    /** Skeleton + loaded contents, newest first — see TimelineBucketStore. */
    val buckets: List<TimelineBucketState> = emptyList(),
    /** Compressed yearly view; null until the Year zoom level requests it. */
    val yearSummaries: List<TimelineYearSummary>? = null,
    val isInitialLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: UiError? = null,
    val selection: Set<String> = emptySet(),
    val isBulkMutating: Boolean = false,
) {
    /** Flat view of every loaded bucket's items, display order. */
    val loadedItems: List<TimelineItem> get() = buckets.flatMap { it.items.orEmpty() }
    val isEmpty: Boolean get() = !isInitialLoading && buckets.none { it.count > 0 } && error == null
    val isSelectionActive: Boolean get() = selection.isNotEmpty()
}

class TimelineViewModel(
    private val store: TimelineBucketStore,
    private val assetRepository: AssetDetailRepository,
    private val albumsRepository: AlbumsRepository,
    private val foldersRepository: FoldersRepository,
    private val errorFactory: UiErrorFactory,
    mutationBus: AssetMutationBus,
) : ViewModel() {

    private val _state = MutableStateFlow(TimelineUiState())
    val state: StateFlow<TimelineUiState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            store.buckets.collect { buckets ->
                _state.update { it.copy(buckets = buckets) }
            }
        }
        viewModelScope.launch {
            store.yearSummaries.collect { summaries ->
                _state.update { it.copy(yearSummaries = summaries) }
            }
        }
        // Punto 52: las mutaciones confirmadas por el servidor (archivar,
        // papelera, restaurar, purgar, favorito) llegan por el bus; App.kt ya
        // no parchea esta lista a mano.
        viewModelScope.launch {
            mutationBus.events.collect { event ->
                when (event) {
                    is AssetMutation.Removed -> removeItemsLocal(event.assetIds)
                    is AssetMutation.Purged -> removeItemsLocal(event.assetIds)
                    is AssetMutation.Restored -> onRestored(event.assetIds)
                    AssetMutation.AllChanged -> refresh()
                    is AssetMutation.FavoriteChanged ->
                        store.updateItem(event.assetId) { it.copy(isFavorite = event.isFavorite) }
                    is AssetMutation.DateChanged -> onDateChanged(event)
                    // Mover de carpeta no cambia esta lista.
                    is AssetMutation.Moved -> Unit
                }
            }
        }
        refresh()
    }

    /** Re-fetches the skeleton; visible buckets reload via [ensureVisible]. */
    fun refresh() {
        refreshJob?.cancel()
        _state.update {
            it.copy(
                isRefreshing = it.buckets.isNotEmpty(),
                isInitialLoading = it.buckets.isEmpty(),
                error = null
            )
        }
        refreshJob = viewModelScope.launch {
            runCatching { store.refresh() }
                .onSuccess {
                    _state.update { it.copy(isInitialLoading = false, isRefreshing = false) }
                }
                .onFailure { error ->
                    // A refresh() that supersedes an in-flight one (e.g. the
                    // effective URL flipping LAN↔público) cancels this job. That
                    // cancellation is not a load error — swallowing it here would
                    // strand a spurious banner over the successful reload — so
                    // honour cooperative cancellation and rethrow.
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            error = errorFactory.from(error, "Error al cargar el timeline")
                        )
                    }
                }
        }
    }

    /**
     * Loads the given buckets' contents (the grid reports which keys are on
     * or near the viewport). Already-loaded and in-flight keys are no-ops
     * inside the store, so this is safe to call on every scroll frame.
     */
    fun ensureVisible(bucketKeys: List<String>) {
        if (bucketKeys.isEmpty()) return
        viewModelScope.launch {
            runCatching { store.ensureLoaded(bucketKeys) }
                .onFailure { error ->
                    _state.update {
                        it.copy(error = errorFactory.from(error, "Error al cargar el timeline"))
                    }
                }
        }
    }

    /**
     * Fetches the compressed yearly view with at least [sample] items per
     * year — called by the Year zoom level with rows×columns. The store
     * caches and dedups, so repeated calls are cheap.
     */
    fun ensureYearSummaries(sample: Int) {
        viewModelScope.launch {
            runCatching { store.ensureYearSummaries(sample) }
                .onFailure { error ->
                    _state.update {
                        it.copy(error = errorFactory.from(error, "Error al cargar el timeline"))
                    }
                }
        }
    }

    /**
     * Fecha de captura cambiada (lote L8): recarga el mes donde estaba la
     * foto y el mes al que va (recuentos del esqueleto incluidos, que el
     * destino puede ser un mes nuevo). El resto de meses cargados se quedan.
     */
    private fun onDateChanged(event: AssetMutation.DateChanged) {
        val oldKey = _state.value.buckets
            .firstOrNull { bucket -> bucket.items?.any { it.id == event.assetId } == true }
            ?.key
        val newKey = com.photonne.app.ui.grid.bucketKeyOf(event.capturedAt)
        viewModelScope.launch {
            runCatching { store.reloadBuckets(setOfNotNull(oldKey, newKey)) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(error = errorFactory.from(error, "Error al cargar el timeline"))
                    }
                }
        }
    }

    /**
     * Fotos restauradas (Deshacer de archivar o de la papelera, desarchivar…):
     * si sabemos de qué meses salieron, se recargan solo esos, como con
     * [onDateChanged]; recargar el timeline entero hacía parpadear la
     * rejilla. Si alguna no salió de aquí (se archivó desde otra pantalla
     * sin su mes cargado), no hay más remedio que el refresco completo.
     */
    private fun onRestored(assetIds: List<String>) {
        viewModelScope.launch {
            val keys = store.monthsOfRemoved(assetIds)
            if (keys == null) {
                refresh()
                return@launch
            }
            runCatching { store.reloadBuckets(keys) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(error = errorFactory.from(error, "Error al cargar el timeline"))
                    }
                }
        }
    }

    /** Removes the given asset id from the local timeline state without
     *  hitting the API. Used by the AssetDetail viewer after a single-asset
     *  trash/archive so the grid updates immediately. */
    fun removeItemLocal(assetId: String) {
        _state.update { it.copy(selection = it.selection - assetId) }
        viewModelScope.launch { store.removeItem(assetId) }
    }

    private suspend fun removeItemsLocal(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        _state.update { it.copy(selection = it.selection - assetIds.toSet()) }
        store.removeItems(assetIds)
    }

    fun setFavorite(assetId: String, isFavorite: Boolean) {
        viewModelScope.launch {
            store.updateItem(assetId) { it.copy(isFavorite = isFavorite) }
        }
    }

    // ---------- Selection ----------

    fun toggleSelection(assetId: String) {
        _state.update { it.copy(selection = it.selection.toggled(assetId)) }
    }

    /** Un frame de arrastre en banda, en una sola mutación — ver [SelectionPatch]. */
    fun applySelection(patch: SelectionPatch) {
        if (patch.isEmpty) return
        _state.update { it.copy(selection = it.selection.applying(patch)) }
    }

    /**
     * Marca o desmarca [ids] en bloque, sin alternar: lo que necesitan el
     * carril de filas y el checkbox de la cabecera de mes, donde el modo lo
     * decide el ancla y no cada celda por separado.
     */
    fun setSelected(ids: Collection<String>, selected: Boolean) {
        _state.update { it.copy(selection = it.selection.withSelection(ids, selected)) }
    }

    /**
     * Shift+clic: marca todo lo que hay entre [anchorId] y [targetId], en el
     * orden del timeline, incluidos los meses intermedios que aún no se han
     * cargado (antes el rango se los saltaba sin decir nada: solo veía las
     * celdas cargadas). Esos meses se piden sin guardarlos en el store
     * (TimelineBucketStore.contentsOf). Si alguno falla, se marca lo que se
     * pudo y el banner avisa de que el rango quedó incompleto.
     */
    fun selectRange(anchorId: String, targetId: String) {
        val buckets = _state.value.buckets
        val anchorBucket = buckets.indexOfFirst { b -> b.items?.any { it.id == anchorId } == true }
        val targetBucket = buckets.indexOfFirst { b -> b.items?.any { it.id == targetId } == true }
        if (anchorBucket < 0 || targetBucket < 0) return
        val span = buckets.subList(minOf(anchorBucket, targetBucket), maxOf(anchorBucket, targetBucket) + 1)
        viewModelScope.launch {
            val contents = try {
                store.contentsOf(span.filter { it.count > 0 }.map { it.key })
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update {
                    it.copy(error = errorFactory.from(error, "No se pudieron cargar todos los meses del rango"))
                }
                span.mapNotNull { b -> b.items?.let { b.key to it } }.toMap()
            }
            val ids = rangeIdsAcrossBuckets(span.map { it.key }, contents, anchorId, targetId)
            if (ids.isNotEmpty()) setSelected(ids, selected = true)
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selection = emptySet()) }
    }

    /**
     * Selects every LOADED item (or clears, when they're all selected
     * already). Unloaded buckets can't be selected — there's nothing local
     * to select yet — which keeps "select all" honest about what it acts on.
     */
    fun toggleSelectAll() {
        _state.update { previous ->
            previous.copy(
                selection = previous.selection.toggledAll(previous.loadedItems.map { it.id })
            )
        }
    }

    fun selectedItems(): List<TimelineItem> {
        val state = _state.value
        return state.loadedItems.filter { it.id in state.selection }
    }

    private fun selectedIds(): List<String> = _state.value.selection.toList()

    fun bulkArchive(onResult: (UiError?) -> Unit = {}) {
        bulkRemove(ErrorMessages.ARCHIVE_FAILED, onResult) { assetRepository.archive(it) }
    }

    fun bulkTrash(onResult: (UiError?) -> Unit = {}) {
        bulkRemove(ErrorMessages.TRASH_FAILED, onResult) { assetRepository.trash(it) }
    }

    /**
     * Shared shape of archive/trash: optimistically drop the items from
     * their buckets, call the API, and on failure re-sync from the server —
     * the store has no snapshot to roll back to, and a refresh both reverts
     * the optimistic removal and reflects any partial server success.
     * [onResult] (null = éxito) le dice a la barra de selección cuándo puede
     * ofrecer Deshacer.
     */
    private fun bulkRemove(
        fallbackMessage: String,
        onResult: (UiError?) -> Unit = {},
        action: suspend (List<String>) -> Unit
    ) {
        val ids = selectedIds()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null, selection = emptySet()) }
        viewModelScope.launch {
            store.removeItems(ids)
            runCatching { action(ids) }
                .onSuccess {
                    _state.update { it.copy(isBulkMutating = false) }
                    onResult(null)
                }
                .onFailure { error ->
                    runCatching { store.refresh() }
                    val uiError = errorFactory.from(error, fallbackMessage)
                    _state.update { it.copy(isBulkMutating = false, error = uiError) }
                    onResult(uiError)
                }
        }
    }

    fun bulkAddToAlbum(albumId: String, onComplete: (List<TimelineItem>) -> Unit = {}) {
        val items = selectedItems()
        val ids = items.map { it.id }
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { albumsRepository.addAssetsBatch(albumId, ids) }
                .onSuccess {
                    _state.update { it.copy(isBulkMutating = false, selection = emptySet()) }
                    onComplete(items)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBulkMutating = false,
                            error = errorFactory.from(error, "No se pudo añadir al álbum")
                        )
                    }
                }
        }
    }

    /**
     * Moves the selected assets into [targetFolderId] (physical relocation via
     * the folder move endpoint). Source folders differ per asset — MobileBackup
     * has one subfolder per device — so we pass a null source and let the server
     * check write permission per asset. On success we re-sync from the server:
     * moved items stay on the timeline if the destination is timeline-visible
     * and leave it if it's an excluded/shared folder, and only a refresh knows
     * which. [onComplete] receives how many the server actually moved (it may
     * be fewer than selected) so callers can report it and refresh the
     * "Para organizar" count.
     */
    fun moveSelectedAssets(targetFolderId: String, onComplete: (moved: Int) -> Unit = {}) {
        val ids = selectedIds()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching {
                com.photonne.app.ui.actions.RunningMoves.track(ids.size) {
                    foldersRepository.moveAssets(
                        sourceFolderId = null,
                        targetFolderId = targetFolderId,
                        assetIds = ids
                    )
                }
            }
                .onSuccess { outcome ->
                    runCatching { store.refresh() }
                    _state.update { it.copy(isBulkMutating = false, selection = emptySet()) }
                    onComplete(outcome.moved)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBulkMutating = false,
                            error = errorFactory.from(error, "No se pudo mover")
                        )
                    }
                }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}

/**
 * Ids between [anchorId] and [targetId] (both included), walking the months
 * in [keys] in display order and each month's items in [contents]. Months
 * missing from [contents] (not loaded and not fetched) are skipped. Empty if
 * either end can't be found.
 */
internal fun rangeIdsAcrossBuckets(
    keys: List<String>,
    contents: Map<String, List<TimelineItem>>,
    anchorId: String,
    targetId: String,
): List<String> {
    val flat = keys.flatMap { key -> contents[key].orEmpty() }.map { it.id }
    val a = flat.indexOf(anchorId)
    val t = flat.indexOf(targetId)
    if (a < 0 || t < 0) return emptyList()
    return flat.subList(minOf(a, t), maxOf(a, t) + 1)
}
