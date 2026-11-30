package com.photonne.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photonne.app.data.album.AlbumsRepository
import com.photonne.app.data.asset.AssetDetailRepository
import com.photonne.app.data.error.ErrorMessages
import com.photonne.app.data.error.UiError
import com.photonne.app.data.error.UiErrorFactory
import com.photonne.app.data.events.AssetMutation
import com.photonne.app.data.events.AssetMutationBus
import com.photonne.app.data.map.MapRepository
import com.photonne.app.data.models.MapPoint
import com.photonne.app.data.models.TimelineItem
import com.photonne.app.ui.selection.SelectionPatch
import com.photonne.app.ui.selection.applying
import com.photonne.app.ui.selection.toggled
import com.photonne.app.ui.selection.toggledAll
import com.photonne.app.ui.selection.withSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Zoom the map opens at on one photo's place (the viewer's minimap). */
const val PLACE_ZOOM = 15

data class MapUiState(
    val centerLat: Double = 20.0,
    val centerLng: Double = 0.0,
    val zoom: Int = 2,
    val points: List<MapPoint> = emptyList(),
    val isLoading: Boolean = false,
    val error: UiError? = null,
    val firstLoadComplete: Boolean = false,
    /** The centre was asked for ([MapViewModel.focusOn]): the first load keeps it. */
    val centerPinned: Boolean = false,
    /**
     * Clave de API de las teselas, leída del ajuste del servidor
     * (ServerSettings.MapTileApiKey). Null mientras no se ha cargado o si el
     * administrador no ha puesto ninguna.
     */
    val tileApiKey: String? = null,
    /** Tamaño medido del mapa: el viewport que filtra la hoja persistente. */
    val viewportWidthPx: Int = 0,
    val viewportHeightPx: Int = 0,
    /**
     * Fotos del viewport, de la más reciente a la más antigua. Se recalcula
     * [VIEWPORT_DEBOUNCE_MS] después de que la cámara se pare (no en cada frame
     * del arrastre) y se congela mientras hay selección, para que la rejilla no
     * cambie bajo el dedo.
     */
    val viewportPoints: List<MapPoint> = emptyList(),
    /** False hasta el primer cálculo del viewport: evita enseñar "no hay fotos"
     *  antes de haber mirado. */
    val viewportReady: Boolean = false,
    /**
     * La hoja (y su píldora) solo existe a partir del primer clúster tocado en
     * esta visita: al entrar, el mapa va solo. Hasta entonces tampoco se
     * calcula qué fotos caen en el viewport, que con decenas de miles de
     * puntos era trabajo tirado en cada parada del mapa.
     */
    val sheetEnabled: Boolean = false,
    /** Clúster tocado: la hoja enseña solo sus fotos hasta que se quita el filtro. */
    val focusedPoints: List<MapPoint>? = null,
    val selection: Set<String> = emptySet(),
    val isBulkMutating: Boolean = false
) {
    val isSelectionActive: Boolean get() = selection.isNotEmpty()

    /** Lo que enseña la hoja: el clúster tocado o, sin él, el viewport. */
    val sheetPoints: List<MapPoint> get() = focusedPoints ?: viewportPoints
}

/** Lo que decide el contenido del viewport; la hoja se recalcula cuando cambia. */
private data class ViewportKey(
    val centerLat: Double,
    val centerLng: Double,
    val zoom: Int,
    val widthPx: Int,
    val heightPx: Int,
    val points: List<MapPoint>,
    val frozen: Boolean,
    val enabled: Boolean
)

class MapViewModel(
    private val repository: MapRepository,
    private val assetRepository: AssetDetailRepository,
    private val albumsRepository: AlbumsRepository,
    private val settingsRepository: com.photonne.app.data.admin.AdminRepository,
    private val errorFactory: UiErrorFactory,
    mutationBus: AssetMutationBus,
) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        observeViewport()
        // Lo que se archiva, se borra o se restaura desde otra pantalla (o
        // desde el visor abierto en el mapa) llega por el bus: sin esto, el
        // mapa seguía enseñando puntos de fotos que ya no están.
        viewModelScope.launch {
            mutationBus.events.collect { event ->
                when (event) {
                    is AssetMutation.Removed -> dropPoints(event.assetIds)
                    is AssetMutation.Purged -> dropPoints(event.assetIds)
                    is AssetMutation.Restored, AssetMutation.AllChanged ->
                        // Sin carga previa no hay nada rancio: la primera
                        // visita ya pedirá los puntos.
                        if (_state.value.firstLoadComplete) refresh()
                    is AssetMutation.DateChanged -> redatePoint(event.assetId, event.capturedAt)
                    // El favorito no mueve la foto, pero su insignia sí cambia
                    // (el servidor guarda los puntos unos minutos).
                    is AssetMutation.FavoriteChanged -> refavoritePoint(event.assetId, event.isFavorite)
                    // La carpeta no cambia dónde está la foto.
                    is AssetMutation.Moved -> Unit
                }
            }
        }
    }

    /**
     * La hoja persistente sigue al mapa: cada vez que el centro, el zoom, el
     * tamaño o los puntos cambian se recalcula qué fotos caen dentro, con
     * debounce para no filtrar en cada frame del arrastre. Todo en cliente: los
     * puntos ya están cargados enteros, no hace falta pedir nada por bbox. El
     * primer cálculo va sin espera para que la hoja no pase por "vacío".
     */
    @OptIn(FlowPreview::class)
    private fun observeViewport() {
        viewModelScope.launch {
            _state
                .map {
                    ViewportKey(
                        centerLat = it.centerLat,
                        centerLng = it.centerLng,
                        zoom = it.zoom,
                        widthPx = it.viewportWidthPx,
                        heightPx = it.viewportHeightPx,
                        points = it.points,
                        frozen = it.isSelectionActive || it.isBulkMutating,
                        enabled = it.sheetEnabled
                    )
                }
                .distinctUntilChanged()
                .debounce { if (_state.value.viewportReady) VIEWPORT_DEBOUNCE_MS else 0L }
                .collect { key ->
                    if (!key.enabled || key.frozen || !_state.value.firstLoadComplete) return@collect
                    if (key.widthPx <= 0 || key.heightPx <= 0) return@collect
                    val visible = pointsInViewport(
                        points = key.points,
                        centerLat = key.centerLat,
                        centerLng = key.centerLng,
                        zoom = key.zoom,
                        widthPx = key.widthPx,
                        heightPx = key.heightPx
                    )
                    _state.update { it.copy(viewportPoints = visible, viewportReady = true) }
                }
        }
    }

    fun onViewportSizeChanged(widthPx: Int, heightPx: Int) {
        _state.update { it.copy(viewportWidthPx = widthPx, viewportHeightPx = heightPx) }
    }

    fun ensureLoaded() {
        loadTileApiKey()
        if (_state.value.firstLoadComplete || _state.value.isLoading) return
        refresh()
    }

    /**
     * La clave de teselas vive en el servidor para que cada instalación use la
     * suya. Se lee una sola vez por sesión del ViewModel y su fallo es mudo: sin
     * clave el mapa sigue pintándose (con la marca de agua de CARTO), así que no
     * merece un banner de error encima del mapa.
     */
    fun ensureTileApiKey() = loadTileApiKey()

    private fun loadTileApiKey() {
        if (_state.value.tileApiKey != null) return
        viewModelScope.launch {
            runCatching { settingsRepository.getSettingString(MAP_TILE_API_KEY_SETTING) }
                .onSuccess { key ->
                    _state.update { it.copy(tileApiKey = key.orEmpty()) }
                }
        }
    }

    /** Una recarga nueva cancela la anterior: la respuesta vieja no pisa la nueva. */
    fun refresh() {
        refreshJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        refreshJob = viewModelScope.launch {
            runCatching { repository.points() }
                .onSuccess { points ->
                    val (lat, lng, zoom) = pickInitialView(points)
                    _state.update {
                        it.copy(
                            points = points,
                            // A place asked for (the viewer's minimap) wins over the overview.
                            centerLat = if (it.firstLoadComplete || it.centerPinned) it.centerLat else lat,
                            centerLng = if (it.firstLoadComplete || it.centerPinned) it.centerLng else lng,
                            zoom = if (it.firstLoadComplete || it.centerPinned) it.zoom else zoom,
                            isLoading = false,
                            firstLoadComplete = true
                        )
                    }
                }
                .onFailure { error ->
                    // Cancelada por otra recarga: no es un error de carga.
                    if (error is CancellationException) throw error
                    // firstLoadComplete se queda como esté: marcarlo en el
                    // fallo hacía que "no hay fotos con ubicación" saliera
                    // junto al aviso de error.
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = errorFactory.from(error, "No se pudo cargar el mapa")
                        )
                    }
                }
        }
    }

    fun onCenterChanged(lat: Double, lng: Double) {
        _state.update { it.copy(centerLat = lat, centerLng = lng) }
    }

    /** Opens the map on a point (the viewer's minimap), even before its first load. */
    fun focusOn(lat: Double, lng: Double, zoom: Int = PLACE_ZOOM) {
        _state.update {
            it.copy(centerLat = lat, centerLng = lng, zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM), centerPinned = true)
        }
    }

    fun onZoomChanged(zoom: Int) {
        _state.update { it.copy(zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)) }
    }

    fun zoomIn() = onZoomChanged(_state.value.zoom + 1)
    fun zoomOut() = onZoomChanged(_state.value.zoom - 1)

    /**
     * "Encajar" de verdad: centra y elige el mayor zoom en el que el bbox de
     * TODOS los puntos cabe en el viewport (antes saltaba a la foto más
     * reciente a zoom 12, igual que la primera apertura). [viewportWidthPx] y
     * [viewportHeightPx] los pasa la pantalla; sin ellos cae al plano mundial.
     */
    fun fitToData(viewportWidthPx: Int = 0, viewportHeightPx: Int = 0) {
        val points = _state.value.points
        if (points.isEmpty()) return
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLng = points.minOf { it.longitude }
        val maxLng = points.maxOf { it.longitude }
        val centerLat = (minLat + maxLat) / 2.0
        val centerLng = (minLng + maxLng) / 2.0
        val zoom = if (viewportWidthPx > 0 && viewportHeightPx > 0) {
            // El mayor zoom cuyo bbox (con 10 % de aire por lado) cabe.
            (MAX_ZOOM downTo MIN_ZOOM).firstOrNull { z ->
                val spanX = kotlin.math.abs(lonToWorldX(maxLng, z) - lonToWorldX(minLng, z))
                val spanY = kotlin.math.abs(latToWorldY(minLat, z) - latToWorldY(maxLat, z))
                spanX <= viewportWidthPx * 0.8 && spanY <= viewportHeightPx * 0.8
            } ?: MIN_ZOOM
        } else 2
        _state.update {
            it.copy(
                centerLat = centerLat,
                centerLng = centerLng,
                // Un único punto (o un cluster muy prieto) cabría a MAX_ZOOM;
                // 16 deja contexto de calles alrededor.
                zoom = zoom.coerceAtMost(16)
            )
        }
    }

    /** Clúster tocado: la hoja pasa a enseñar solo sus fotos. */
    fun focusCluster(points: List<MapPoint>) {
        _state.update {
            it.copy(
                focusedPoints = points.newestFirst(),
                selection = emptySet(),
                sheetEnabled = true
            )
        }
    }

    /**
     * Salir del mapa: la próxima visita arranca sin hoja ni píldora, sin
     * filtro de clúster y sin selección.
     */
    fun onLeave() {
        _state.update {
            it.copy(
                focusedPoints = null,
                selection = emptySet(),
                sheetEnabled = false,
                viewportPoints = emptyList(),
                viewportReady = false
            )
        }
    }

    /** Quita el filtro de clúster: la hoja vuelve a todo el viewport. */
    fun clearFocus() {
        _state.update { it.copy(focusedPoints = null, selection = emptySet()) }
    }

    fun toggleSelection(assetId: String) {
        _state.update { it.copy(selection = it.selection.toggled(assetId)) }
    }

    /** Un frame de arrastre en banda, en una sola mutación — ver [SelectionPatch]. */
    fun applySelection(patch: SelectionPatch) {
        if (patch.isEmpty) return
        _state.update { it.copy(selection = it.selection.applying(patch)) }
    }

    /** Marca o desmarca [ids] en bloque, sin alternar (carril de filas). */
    fun setSelected(ids: Collection<String>, selected: Boolean) {
        _state.update { it.copy(selection = it.selection.withSelection(ids, selected)) }
    }

    fun selectAllInSheet() {
        _state.update {
            val ids = it.sheetPoints.map { p -> p.id }
            if (ids.isEmpty()) return@update it
            it.copy(selection = it.selection.toggledAll(ids))
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selection = emptySet()) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun bulkArchive() = runBulk(
        action = { assetRepository.archive(it) },
        errorFallback = ErrorMessages.ARCHIVE_FAILED
    )

    fun bulkTrash() = runBulk(
        action = { assetRepository.trash(it) },
        errorFallback = ErrorMessages.TRASH_FAILED
    )

    /**
     * Add the selected cluster photos to [albumId]. The caller is
     * expected to refresh the album list afterwards. We do not drop the
     * affected assets from the map — they're still on disk and still
     * GPS-tagged.
     */
    fun bulkAddToAlbum(albumId: String, onSuccess: (List<TimelineItem>) -> Unit = {}) {
        val ids = _state.value.selection.toList()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { albumsRepository.addAssetsBatch(albumId, ids) }
                .onSuccess {
                    val asTimeline = _state.value.points
                        .filter { it.id in ids }
                        .map { it.toSyntheticItem() }
                    _state.update { it.copy(isBulkMutating = false, selection = emptySet()) }
                    onSuccess(asTimeline)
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

    private fun runBulk(
        action: suspend (List<String>) -> Unit,
        errorFallback: String
    ) {
        val ids = _state.value.selection.toList()
        if (ids.isEmpty() || _state.value.isBulkMutating) return
        _state.update { it.copy(isBulkMutating = true, error = null) }
        viewModelScope.launch {
            runCatching { action(ids) }
                .onSuccess { _ ->
                    // El bus también lo quita (dropPoints es idempotente);
                    // aquí va de inmediato, junto con el fin de la acción.
                    dropPoints(ids)
                    _state.update { it.copy(isBulkMutating = false, selection = emptySet()) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBulkMutating = false,
                            error = errorFactory.from(error, errorFallback)
                        )
                    }
                }
        }
    }

    /** Quita [ids] de los puntos, la hoja y el clúster tocado. */
    private fun dropPoints(ids: List<String>) {
        if (ids.isEmpty()) return
        val idSet = ids.toHashSet()
        _state.update { previous ->
            val newFocus = previous.focusedPoints?.filterNot { p -> p.id in idSet }
            previous.copy(
                points = previous.points.filterNot { p -> p.id in idSet },
                viewportPoints = previous.viewportPoints.filterNot { p -> p.id in idSet },
                selection = previous.selection - idSet,
                // Clúster vaciado: vuelve a todo el viewport.
                focusedPoints = newFocus?.takeIf { it.isNotEmpty() }
            )
        }
    }

    /** Fecha cambiada: el punto se queda donde está, pero se reordena en la hoja. */
    private fun refavoritePoint(assetId: String, isFavorite: Boolean) {
        _state.update { previous ->
            if (previous.points.none { it.id == assetId && it.isFavorite != isFavorite }) return@update previous
            fun List<MapPoint>.refavorited() = map { if (it.id == assetId) it.copy(isFavorite = isFavorite) else it }
            previous.copy(
                points = previous.points.refavorited(),
                viewportPoints = previous.viewportPoints.refavorited(),
                focusedPoints = previous.focusedPoints?.refavorited()
            )
        }
    }

    private fun redatePoint(assetId: String, date: kotlin.time.Instant) {
        _state.update { previous ->
            if (previous.points.none { it.id == assetId }) return@update previous
            fun List<MapPoint>.redated() = map { if (it.id == assetId) it.copy(date = date) else it }
            previous.copy(
                points = previous.points.redated(),
                viewportPoints = previous.viewportPoints.redated().newestFirst(),
                focusedPoints = previous.focusedPoints?.redated()?.newestFirst()
            )
        }
    }

    private fun pickInitialView(points: List<MapPoint>): Triple<Double, Double, Int> {
        if (points.isEmpty()) return Triple(20.0, 0.0, 2)
        // Anchor on the most recent photo's location — better proxy
        // for "where the user is right now" than the global centroid,
        // which for someone with intercontinental travel history can
        // land in the middle of an ocean with everything visually
        // tiny. Zoom 12 (city + suburbs) gives a useful viewport on
        // first open; the "fit" control (fitToData) still pans+zooms to the
        // full extent when the user wants the global view.
        val anchor = points.maxByOrNull { it.date } ?: points.first()
        return Triple(anchor.latitude, anchor.longitude, 12)
    }
}

/** Espera tras parar la cámara antes de refiltrar la hoja. */
private const val VIEWPORT_DEBOUNCE_MS = 300L

/** Misma clave que edita Ajustes del servidor (AdminServerSettingsViewModel). */
private const val MAP_TILE_API_KEY_SETTING = "ServerSettings.MapTileApiKey"

/** TimelineItem mínimo para una foto del mapa: sirve a la celda común de la
 *  rejilla ([com.photonne.app.ui.grid.AssetGridCell]) y a "Añadir a álbum". */
internal fun MapPoint.toSyntheticItem(): TimelineItem = TimelineItem(
    id = id,
    fileName = "",
    fullPath = "",
    fileSize = 0L,
    fileCreatedAt = date,
    fileModifiedAt = date,
    extension = "",
    scannedAt = date,
    type = if (isVideo) "Video" else "Image",
    hasThumbnails = hasThumbnail,
    isFavorite = isFavorite,
    // La celda y el visor reconocen la Live Photo por su etiqueta, como en
    // el timeline.
    tags = if (isLivePhoto) listOf("LivePhoto") else emptyList()
)
