package com.photonne.app.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.error.UiError
import com.photonne.app.data.error.UiErrorFactory
import com.photonne.app.data.models.AlbumShareLink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Instant

data class AlbumSharesUiState(
    val albumId: String? = null,
    val links: List<AlbumShareLink> = emptyList(),
    val isLoading: Boolean = false,
    val isMutating: Boolean = false,
    val error: UiError? = null,
    val createdLink: AlbumShareLink? = null
)

class AlbumSharesViewModel(
    private val repository: AlbumsRepository,
    private val errorFactory: UiErrorFactory,
) : ViewModel() {

    private val _state = MutableStateFlow(AlbumSharesUiState())
    val state: StateFlow<AlbumSharesUiState> = _state.asStateFlow()

    /**
     * Reloads on every open. Reopening the same album keeps its links on screen
     * meanwhile, but no longer trusts them: "Mis enlaces" edits and revokes these
     * same links without going through this view model.
     */
    fun open(albumId: String) {
        if (_state.value.albumId == albumId && _state.value.links.isNotEmpty()) {
            _state.update { it.copy(isLoading = true, error = null, createdLink = null) }
        } else {
            _state.value = AlbumSharesUiState(albumId = albumId, isLoading = true)
        }
        viewModelScope.launch { reloadInternal(albumId) }
    }

    fun refresh() {
        val albumId = _state.value.albumId ?: return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch { reloadInternal(albumId) }
    }

    fun createLink(
        expiresAt: Instant?,
        password: String?,
        allowDownload: Boolean,
        maxViews: Int?,
        allowUpload: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        val albumId = _state.value.albumId ?: return
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching {
                repository.createShare(
                    albumId = albumId,
                    expiresAt = expiresAt,
                    password = password,
                    allowDownload = allowDownload,
                    maxViews = maxViews,
                    allowUpload = allowUpload
                )
            }
                .onSuccess { link ->
                    _state.update {
                        it.copy(
                            links = listOf(link) + it.links,
                            isMutating = false,
                            createdLink = link
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo crear el enlace")
                        )
                    }
                }
        }
    }

    fun editLink(
        token: String,
        expiresAt: Instant?,
        password: String?,
        allowDownload: Boolean,
        maxViews: Int?,
        allowUpload: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching {
                repository.updateShare(
                    token = token,
                    expiresAt = expiresAt,
                    password = password,
                    allowDownload = allowDownload,
                    maxViews = maxViews,
                    allowUpload = allowUpload
                )
            }
                .onSuccess { result ->
                    _state.update { current ->
                        current.copy(
                            links = current.links.map { link ->
                                if (link.token == result.token) link.copy(
                                    expiresAt = result.expiresAt,
                                    hasPassword = result.hasPassword,
                                    allowDownload = result.allowDownload,
                                    maxViews = result.maxViews,
                                    allowUpload = result.allowUpload
                                ) else link
                            },
                            isMutating = false
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo actualizar el enlace")
                        )
                    }
                }
        }
    }

    /**
     * Loads the photos guests sent through the request link [token]; [onLoaded]
     * gets null when the server doesn't record them (older than this feature).
     */
    fun guestUploads(
        token: String,
        onLoaded: (com.photonne.app.data.models.ShareUploadsResult?) -> Unit
    ) {
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.shareUploads(token) }
                .onSuccess { result ->
                    _state.update { it.copy(isMutating = false) }
                    onLoaded(result)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudieron cargar las fotos")
                        )
                    }
                }
        }
    }

    fun revoke(token: String, onSuccess: () -> Unit = {}) {
        if (_state.value.isMutating) return
        _state.update { it.copy(isMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.revokeShare(token) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            links = it.links.filterNot { link -> link.token == token },
                            isMutating = false
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMutating = false,
                            error = errorFactory.from(error, "No se pudo revocar el enlace")
                        )
                    }
                }
        }
    }

    fun consumeCreatedLink() {
        _state.update { it.copy(createdLink = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun close() {
        _state.value = AlbumSharesUiState()
    }

    private suspend fun reloadInternal(albumId: String) {
        runCatching { repository.listShares(albumId) }
            .onSuccess { links ->
                _state.update {
                    // Another album opened meanwhile: its own load answers.
                    if (it.albumId != albumId) return@update it
                    it.copy(
                        links = links,
                        isLoading = false
                    )
                }
            }
            .onFailure { error ->
                _state.update {
                    if (it.albumId != albumId) return@update it
                    it.copy(
                        isLoading = false,
                        error = errorFactory.from(error, "No se pudieron cargar los enlaces")
                    )
                }
            }
    }
}
