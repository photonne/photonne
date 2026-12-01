package com.photonne.app.ui.folder

import com.photonne.app.ui.util.withRestored
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.asset.AssetDetailRepository
import com.photonne.app.data.error.ErrorMessages
import com.photonne.app.data.error.UiError
import com.photonne.app.data.error.UiErrorFactory
import com.photonne.app.data.folder.FoldersRepository
import com.photonne.app.data.models.FolderCoverResult
import com.photonne.app.data.models.FolderSummary
import com.photonne.app.data.models.TimelineItem
import com.photonne.app.ui.selection.SelectionPatch
import com.photonne.app.ui.selection.applying
import com.photonne.app.ui.selection.toggled
import com.photonne.app.ui.selection.toggledAll
import com.photonne.app.ui.selection.withSelection
import com.russhwolf.settings.Settings
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.photonne.app.util.suspendRunCatching
import kotlinx.coroutines.supervisorScope
import com.photonne.app.data.events.AssetMutation
import com.photonne.app.data.events.AssetMutationBus

data class FolderDetailUiState(
    val folderId: String? = null,
    val folderName: String? = null,
    val parentFolderId: String? = null,
    val items: List<TimelineItem> = emptyList(),
    val subFolders: List<FolderSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isMutating: Boolean = false,
    val error: UiError? = null,
    val selection: Set<String> = emptySet(),
    val isBulkMutating: Boolean = false,
    val selectedSubfolderId: String? = null,
    val viewMode: FolderViewMode = FolderViewMode.List,
    /** Order of the photos (a global preference, like [viewMode]). */
    val photoSort: FolderPhotoSort = FolderPhotoSort.Newest
) {
    val isSelectionActive: Boolean get() = selection.isNotEmpty()

    val isSubfolderSelectionActive: Boolean get() = selectedSubfolderId != null

    val selectedSubfolder: FolderSummary?
        get() = selectedSubfolderId?.let { id -> subFolders.firstOrNull { it.id == id } }
}

class FolderDetailViewModel(
    private val repository: FoldersRepository,
    private val assetRepository: AssetDetailRepository,
    private val albumsRepository: AlbumsRepository,
    private val errorFactory: UiErrorFactory,
    private val settings: Settings,
    mutationBus: AssetMutationBus,
) : ViewModel() {

    private val _state = MutableStateFlow(FolderDetailUiState())
    val state: StateFlow<FolderDetailUiState> = _state.asStateFlow()

    /**
     * The folder load in flight. Opening another folder (or refreshing) cancels
     * it, and results are dropped unless they still belong to the open folder,
     * so drilling quickly never shows the previous folder's contents.
     */
    private var loadJob: Job? = null

    init {
        // Punto 52: las mutaciones confirmadas por el servidor (archivar,
        // papelera, restaurar, purgar, favorito) llegan por el bus; App.kt ya
        // no parchea esta lista a mano.
        viewModelScope.launch {
            mutationBus.events.collect { event ->
                when (event) {
                    is AssetMutation.Removed -> event.assetIds.forEach(::applyAssetRemovedLocal)
                    is AssetMutation.Purged -> event.assetIds.forEach(::applyAssetRemovedLocal)
                    is AssetMutation.Restored, AssetMutation.AllChanged -> refresh()
                    is AssetMutation.FavoriteChanged -> setFavorite(event.assetId, event.isFavorite)
                    // Lote L8: la foto cambia de sitio en el orden por fecha.
                    is AssetMutation.DateChanged -> refresh()
                    is AssetMutation.Moved -> onAssetsMoved(event)
                }
            }
        }
    }

    /**
     * Order subfolders by the same persisted sort the folder list screen uses,
     * so drilling into a folder keeps the chosen order instead of falling back
     * to raw server order.
     */
    private fun sortSubfolders(folders: List<FolderSummary>): List<FolderSummary> {
        val sort = readFolderSort(settings)
        return sortFolders(folders, sort, readFolderDirection(settings, sort))
    }

    fun open(folderId: String, name: String, parentFolderId: String?) {
        // The list/grid choice is a global folder preference, edited only from the
        // root screen's Tune sheet — so reading it on open (and refresh) is enough
        // to keep every drilled-in folder in sync with the root.
        val viewMode = readFolderViewMode(settings)
        if (_state.value.folderId == folderId &&
            (_state.value.items.isNotEmpty() || _state.value.subFolders.isNotEmpty())
        ) {
            _state.update {
                it.copy(folderName = name, parentFolderId = parentFolderId, viewMode = viewMode)
            }
            return
        }
        _state.value = FolderDetailUiState(
            folderId = folderId,
            folderName = name,
            parentFolderId = parentFolderId,
            isLoading = true,
            viewMode = viewMode,
            photoSort = readFolderPhotoSort(settings)
        )
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            suspendRunCatching {
                supervisorScope {
                    val assets = async { repository.assets(folderId) }
                    val details = async {
                        runCatching { repository.get(folderId) }.getOrNull()
                    }
                    assets.await() to details.await()
                }
            }
                .onSuccess { (items, details) ->
                    _state.update {
                        if (it.folderId != folderId) it
                        else it.copy(
                            items = sortFolderPhotos(items, it.photoSort),
                            subFolders = sortSubfolders(details?.subFolders.orEmpty()),
                            isLoading = false
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        if (it.folderId != folderId) it
                        else it.copy(
                            isLoading = false,
                            error = errorFactory.from(error, "No se pudo cargar la carpeta")
                        )
                    }
                }
        }
    }

    /**
     * Re-fetch the open folder's assets and subfolders, bypassing [open]'s
     * already-loaded short-circuit. Used after creating a subfolder so the new
     * child shows up immediately.
     */
    fun refresh() {
        val folderId = _state.value.folderId ?: return
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            suspendRunCatching {
                supervisorScope {
                    val assets = async { repository.assets(folderId) }
                    val details = async {
                        runCatching { repository.get(folderId) }.getOrNull()
                    }
                    assets.await() to details.await()
                }
            }
                .onSuccess { (items, details) ->
                    _state.update {
                        if (it.folderId != folderId) it
                        else it.copy(
                            items = sortFolderPhotos(items, it.photoSort),
                            subFolders = sortSubfolders(details?.subFolders.orEmpty()),
                            isLoading = false
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        if (it.folderId != folderId) it
                        else it.copy(
                            isLoading = false,
                            error = errorFactory.from(error, "No se pudo cargar la carpeta")
                        )
                    }
                }
        }
    }

    /**
     * Makes [assetId] the folder's cover, or with null goes back to the
     * automatic one. [onDone] gets the cover now in place, to update the
     * folder in the lists without reloading them.
     */
    fun setCover(assetId: String?, onDone: (FolderCoverResult) -> Unit = {}) {
        val folderId = _state.value.folderId ?: return
        if (_state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching {
                if (assetId != null) repository.setCover(folderId, assetId) else repository.clearCover(folderId)
            }
                .onSuccess { cover ->
                    _state.update { it.copy(isBulkMutating = false, selection = emptySet()) }
                    onDone(cover)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBulkMutating = false,
                            error = errorFactory.from(error, "No se pudo cambiar la portada")
                        )
                    }
                }
        }
    }

    /** Reorders the photos and remembers the choice for every folder. */
    fun setPhotoSort(sort: FolderPhotoSort) {
        settings.putString(FOLDER_PHOTO_SORT_KEY, sort.name)
        _state.update { it.copy(photoSort = sort, items = sortFolderPhotos(it.items, sort)) }
    }

    fun setFavorite(assetId: String, isFavorite: Boolean) {
        _state.update { previous ->
            previous.copy(
                items = previous.items.map { item ->
                    if (item.id == assetId) item.copy(isFavorite = isFavorite) else item
                }
            )
        }
    }

    /**
     * Assets moved anywhere in the app. The open folder reloads when it is the
     * destination (they arrive) or when it still shows any of the requested
     * ids: the server may have moved only some, and only a reload knows which.
     */
    private fun onAssetsMoved(event: AssetMutation.Moved) {
        val current = _state.value
        val folderId = current.folderId ?: return
        val requested = event.assetIds.toHashSet()
        if (folderId == event.targetFolderId ||
            requested.isEmpty() ||
            current.subFolders.any { it.id == event.targetFolderId } ||
            current.items.any { it.id in requested }
        ) {
            refresh()
        }
    }

    fun applyAssetRemovedLocal(assetId: String) {
        _state.update { previous ->
            previous.copy(
                items = previous.items.filterNot { it.id == assetId },
                selection = previous.selection - assetId
            )
        }
    }

    fun toggleSelection(assetId: String) {
        // Asset and subfolder selection are mutually exclusive — they share
        // the detail screen's selection top/bottom bars.
        _state.update {
            it.copy(selection = it.selection.toggled(assetId), selectedSubfolderId = null)
        }
    }

    /** Un frame de arrastre en banda, en una sola mutación — ver [SelectionPatch]. */
    fun applySelection(patch: SelectionPatch) {
        if (patch.isEmpty) return
        _state.update {
            it.copy(selection = it.selection.applying(patch), selectedSubfolderId = null)
        }
    }

    /** Marca o desmarca [ids] en bloque, sin alternar (carril de filas). */
    fun setSelected(ids: Collection<String>, selected: Boolean) {
        _state.update {
            it.copy(
                selection = it.selection.withSelection(ids, selected),
                selectedSubfolderId = null
            )
        }
    }

    /** Long-press a subfolder to enter single-subfolder selection mode. */
    fun selectSubfolder(id: String) {
        _state.update { it.copy(selectedSubfolderId = id, selection = emptySet()) }
    }

    /** Tap an already-shown subfolder while selecting: switch target or clear. */
    fun toggleSubfolderSelection(id: String) {
        _state.update {
            it.copy(
                selectedSubfolderId = if (it.selectedSubfolderId == id) null else id,
                selection = emptySet()
            )
        }
    }

    fun clearSubfolderSelection() {
        _state.update { it.copy(selectedSubfolderId = null) }
    }

    fun clearSelection() {
        _state.update { it.copy(selection = emptySet()) }
    }

    fun toggleSelectAll() {
        _state.update { previous ->
            previous.copy(selection = previous.selection.toggledAll(previous.items.map { it.id }))
        }
    }

    fun rename(name: String, onSuccess: (FolderSummary) -> Unit = {}) {
        val folderId = _state.value.folderId ?: return
        if (_state.value.isMutating) return
        val currentParent = _state.value.parentFolderId
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.update(folderId, name.trim(), parentFolderId = currentParent) }
                .onSuccess { folder ->
                    _state.update {
                        // Another folder may have opened meanwhile.
                        if (it.folderId != folderId) return@update it.copy(isMutating = false)
                        it.copy(
                            isMutating = false,
                            folderName = folder.name,
                            parentFolderId = folder.parentFolderId
                        )
                    }
                    onSuccess(folder)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo renombrar la carpeta")
                        )
                    }
                }
        }
    }

    fun move(targetParentFolderId: String?, onSuccess: (FolderSummary) -> Unit = {}) {
        val folderId = _state.value.folderId ?: return
        val name = _state.value.folderName ?: return
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.update(folderId, name, parentFolderId = targetParentFolderId) }
                .onSuccess { folder ->
                    _state.update {
                        // Another folder may have opened meanwhile.
                        if (it.folderId != folderId) return@update it.copy(isMutating = false)
                        it.copy(
                            isMutating = false,
                            folderName = folder.name,
                            parentFolderId = folder.parentFolderId
                        )
                    }
                    onSuccess(folder)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo mover la carpeta")
                        )
                    }
                }
        }
    }

    /**
     * Rename a direct subfolder of the open folder. Its parent stays the open
     * folder; on success the in-memory subfolder list is patched so the new name
     * shows without a full reload.
     */
    fun renameSubfolder(
        subfolderId: String,
        name: String,
        onSuccess: (FolderSummary) -> Unit = {}
    ) {
        val parentId = _state.value.folderId
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.update(subfolderId, name.trim(), parentFolderId = parentId) }
                .onSuccess { folder ->
                    _state.update { st ->
                        st.copy(
                            isMutating = false,
                            selectedSubfolderId = null,
                            subFolders = sortSubfolders(
                                st.subFolders.map { sf ->
                                    if (sf.id == folder.id) {
                                        sf.copy(name = folder.name, path = folder.path)
                                    } else sf
                                }
                            )
                        )
                    }
                    onSuccess(folder)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo renombrar la carpeta")
                        )
                    }
                }
        }
    }

    /**
     * Delete a direct subfolder of the open folder. The server rejects folders
     * that still hold assets; that error surfaces in the confirmation dialog.
     */
    fun deleteSubfolder(subfolderId: String, onSuccess: (String) -> Unit = {}) {
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.delete(subfolderId) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            selectedSubfolderId = null,
                            subFolders = it.subFolders.filterNot { sf -> sf.id == subfolderId }
                        )
                    }
                    onSuccess(subfolderId)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo eliminar la carpeta")
                        )
                    }
                }
        }
    }

    /**
     * Moves the selection into [targetFolderId]. [onSuccess] receives how many
     * the server actually moved: when it falls short we can't tell which ones
     * stayed, so the folder reloads instead of dropping every requested id.
     */
    fun moveSelectedAssets(targetFolderId: String, onSuccess: (moved: Int) -> Unit = {}) {
        val sourceFolderId = _state.value.folderId ?: return
        val ids = _state.value.selection.toList()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching {
                com.photonne.app.ui.actions.RunningMoves.track(ids.size) {
                    repository.moveAssets(
                        sourceFolderId = sourceFolderId,
                        targetFolderId = targetFolderId,
                        assetIds = ids
                    )
                }
            }
                .onSuccess { outcome ->
                    if (outcome.moved >= ids.size) {
                        _state.update { previous ->
                            previous.copy(
                                items = previous.items.filterNot { it.id in ids },
                                selection = emptySet(),
                                isBulkMutating = false
                            )
                        }
                    } else {
                        _state.update { it.copy(selection = emptySet(), isBulkMutating = false) }
                        refresh()
                    }
                    onSuccess(outcome.moved)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBulkMutating = false,
                            error = errorFactory.from(error, "No se pudieron mover los archivos")
                        )
                    }
                }
        }
    }

    /**
     * Moves photos chosen in the library picker into this folder. The move
     * event reloads the folder ([onAssetsMoved]). Whether anything moved.
     */
    suspend fun bringFromLibrary(assetIds: List<String>): Boolean {
        val folderId = _state.value.folderId ?: return false
        return runCatching {
            repository.moveAssets(sourceFolderId = null, targetFolderId = folderId, assetIds = assetIds)
        }
            .onFailure { error ->
                _state.update { it.copy(error = errorFactory.from(error, "No se pudieron mover los archivos")) }
            }
            .getOrNull()
            ?.let { it.moved > 0 } ?: false
    }

    fun bulkArchive(onResult: (UiError?) -> Unit = {}) = runAssetBulk(
        action = { assetRepository.archive(it) },
        errorFallback = ErrorMessages.ARCHIVE_FAILED,
        onResult = onResult
    )

    fun bulkTrash(onResult: (UiError?) -> Unit = {}) = runAssetBulk(
        action = { assetRepository.trash(it) },
        errorFallback = ErrorMessages.TRASH_FAILED,
        onResult = onResult
    )

    fun bulkAddToAlbum(albumId: String, onSuccess: (List<TimelineItem>) -> Unit = {}) {
        val ids = _state.value.selection.toList()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        val added = _state.value.items.filter { it.id in ids }
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { albumsRepository.addAssetsBatch(albumId, ids) }
                .onSuccess {
                    _state.update { it.copy(isBulkMutating = false, selection = emptySet()) }
                    onSuccess(added)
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

    private fun runAssetBulk(
        action: suspend (List<String>) -> Unit,
        errorFallback: String,
        onResult: (UiError?) -> Unit = {}
    ) {
        val ids = _state.value.selection.toList()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        val previousItems = _state.value.items
        val ownerId = _state.value.folderId
        _state.update {
            it.copy(
                isBulkMutating = true,
                error = null,
                items = it.items.filterNot { item -> item.id in it.selection },
                selection = emptySet()
            )
        }
        viewModelScope.launch {
            runCatching { action(ids) }
                .onSuccess {
                    _state.update { it.copy(isBulkMutating = false) }
                    onResult(null)
                }
                .onFailure { error ->
                    val uiError = errorFactory.from(error, errorFallback)
                    _state.update {
                        it.copy(
                            // Only while the same folder is still open.
                            items = if (it.folderId != ownerId) it.items
                                else it.items.withRestored(previousItems, ids.toSet()),
                            isBulkMutating = false,
                            error = uiError
                        )
                    }
                    onResult(uiError)
                }
        }
    }

    fun delete(onDeleted: (String) -> Unit) {
        val folderId = _state.value.folderId ?: return
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.delete(folderId) }
                .onSuccess {
                    _state.value = FolderDetailUiState()
                    onDeleted(folderId)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo eliminar la carpeta")
                        )
                    }
                }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
