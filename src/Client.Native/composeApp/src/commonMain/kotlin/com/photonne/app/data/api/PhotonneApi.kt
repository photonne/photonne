package com.photonne.app.data.api

import com.photonne.app.data.models.AlbumPermission
import com.photonne.app.data.models.AlbumShareLink
import com.photonne.app.data.models.SentShareLink
import com.photonne.app.data.models.ShareUpdateResult
import com.photonne.app.data.models.AlbumSummary
import com.photonne.app.data.models.RemoveAlbumAssetsResult
import com.photonne.app.data.models.RemovedAlbumAsset
import com.photonne.app.data.models.RestoreAlbumAssetsResult
import com.photonne.app.data.models.SmartRule
import com.photonne.app.data.models.SmartAlbumPreview
import com.photonne.app.data.models.SmartAlbumRuleDetails
import com.photonne.app.data.models.AssetContentBytes
import com.photonne.app.data.models.AssetDetail
import com.photonne.app.data.models.DownloadFormat
import com.photonne.app.data.models.DownloadOptions
import com.photonne.app.data.models.Attribution
import com.photonne.app.data.models.AssetPage
import com.photonne.app.data.models.FolderSummary
import com.photonne.app.data.models.LoginRequest
import com.photonne.app.data.models.LogoutRequest
import com.photonne.app.data.models.LoginResponse
import com.photonne.app.data.models.MapPoint
import com.photonne.app.data.models.Memory
import com.photonne.app.data.models.MemoryDetail
import com.photonne.app.data.models.ObjectLabel
import com.photonne.app.data.models.AssignFaceResponse
import com.photonne.app.data.models.BulkSuggestionResult
import com.photonne.app.data.models.Face
import com.photonne.app.data.models.PeoplePage
import com.photonne.app.data.models.Person
import com.photonne.app.data.models.LatestReleaseResponse
import com.photonne.app.data.models.PublicVersionResponse
import com.photonne.app.data.models.PersonAssetsPage
import com.photonne.app.data.models.PersonFacesPage
import com.photonne.app.data.models.PersonSuggestionsPage
import com.photonne.app.data.models.ReclusterResponse
import com.photonne.app.data.models.UnlinkAssetResponse
import com.photonne.app.data.models.SceneLabel
import com.photonne.app.data.models.SearchResponse
import com.photonne.app.data.models.SemanticSearchResponse
import com.photonne.app.data.models.ShareableUser
import com.photonne.app.data.models.TimelineBucket
import com.photonne.app.data.models.TimelineItem
import com.photonne.app.data.models.TimelinePage
import com.photonne.app.data.models.TimelineYearSummary
import com.photonne.app.data.models.AssetYearBreakdownResponse
import com.photonne.app.data.models.MoveOutcome
import com.photonne.app.data.models.OrganizeExcludeRequest
import com.photonne.app.data.models.OrganizeInboxItemsRequest
import com.photonne.app.data.models.OrganizeInboxItemsResponse
import com.photonne.app.data.models.OrganizeSuggestion
import com.photonne.app.data.models.OrganizeSummary
import com.photonne.app.data.models.OrganizeRuleReviewResponse
import com.photonne.app.data.models.YearGroup
import com.photonne.app.data.models.DownloadHead
import com.photonne.app.data.models.UnsupportedFilesPage
import com.photonne.app.data.models.UserDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.preparePost
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.client.request.forms.ChannelProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.close
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
internal data class FavoriteResponse(val isFavorite: Boolean)

@Serializable
internal data class SetFavoriteRequest(val isFavorite: Boolean)

@Serializable
internal data class SetFavoritesRequest(val assetIds: List<String>, val isFavorite: Boolean)

@Serializable
internal data class SetFavoritesResponse(val assetIds: List<String>, val isFavorite: Boolean)

@Serializable
internal data class MotionFramesResponse(val frameCount: Int)

@Serializable
internal data class SaveMotionFrameResponse(val assetId: String)

@Serializable
internal data class AlbumWriteRequest(
    val name: String,
    val description: String?,
    // Smart albums only; null is omitted (explicitNulls = false) so a plain
    // rename leaves the stored rule untouched.
    val smartRule: SmartRule? = null,
)

@Serializable
internal data class SmartAlbumWriteRequest(
    val name: String,
    val description: String?,
    val smartRule: SmartRule,
)

@Serializable
internal data class SmartAlbumPreviewRequest(
    val rule: SmartRule,
    val sampleSize: Int,
)

@Serializable
internal data class OrganizeRulePreviewRequest(
    val rule: SmartRule,
    val sampleSize: Int,
)

@Serializable
internal data class OrganizeRuleReviewBody(
    val rule: SmartRule,
)

@Serializable
internal data class OrganizeRuleMoveRequest(
    val rule: SmartRule,
    val targetFolderId: String,
    val organizeByCaptureYear: Boolean = false,
)

@Serializable
internal data class AddAssetToAlbumRequest(val assetId: String)

@Serializable
internal data class BatchAssetIdsRequest(val assetIds: List<String>)

@Serializable
internal data class UpdateDescriptionBody(val caption: String?)

@Serializable
internal data class AddTagsBody(val tags: List<String>)

@Serializable
internal data class AssetTagsResponse(val tags: List<String> = emptyList())

@Serializable
internal data class UpdateCaptureDateBody(val dateTaken: String, val writeToFile: Boolean)

@Serializable
internal data class CreateFolderBody(
    val name: String,
    val parentFolderId: String? = null,
    val isSharedSpace: Boolean = false
)

@Serializable
internal data class UpdateFolderBody(
    val name: String,
    val parentFolderId: String? = null
)

@Serializable
internal data class DiscoveryVisibilityBody(
    val included: Boolean
)

@Serializable
internal data class SetFolderPermissionBody(
    val userId: String,
    val canRead: Boolean,
    val canWrite: Boolean,
    val canDelete: Boolean,
    val canManagePermissions: Boolean
)

@Serializable
internal data class MoveFolderAssetsBody(
    val sourceFolderId: String?,
    val targetFolderId: String,
    val assetIds: List<String>,
    val organizeByCaptureYear: Boolean = false
)

@Serializable
internal data class AssetYearBreakdownBody(
    val assetIds: List<String>
)

@Serializable
internal data class RenamePersonBody(val name: String?)

@Serializable
internal data class DownloadZipBody(
    val assetIds: List<String>,
    val fileName: String? = null,
    // null is omitted (explicitNulls = false): a server from before the
    // format choice sees the request it always saw.
    val format: String? = null
)

@Serializable
internal data class DownloadOptionsBody(val assetIds: List<String>)

@Serializable
internal data class AssignFaceBody(
    val personId: String? = null,
    val newPersonName: String? = null
)

@Serializable
data class UploadAssetResponse(
    val message: String = "",
    val assetId: String? = null
)

// Enrichment task DTOs — mirror /api/assets/{id}/enrichment shape.
@Serializable
data class EnrichmentTaskDto(
    val taskType: String,
    val status: String,
    val errorMessage: String? = null,
    val attemptCount: Int = 0,
    val createdAt: String? = null,
    val startedAt: String? = null,
    val completedAt: String? = null,
    val nextRetryAt: String? = null
)

@Serializable
data class AssetEnrichmentResponse(
    val assetId: String,
    val fileName: String = "",
    val tasks: List<EnrichmentTaskDto> = emptyList()
)

@Serializable
data class PendingEnrichmentAssetDto(
    val assetId: String,
    val fileName: String = "",
    val fileCreatedAt: String? = null,
    val pending: Int = 0,
    val processing: Int = 0,
    val failed: Int = 0,
    val failedTaskTypes: List<String> = emptyList()
)

@Serializable
data class PendingEnrichmentPage(
    val items: List<PendingEnrichmentAssetDto> = emptyList(),
    val nextCursor: String? = null,
    val totalAssets: Int = 0,
    /** Backup assets the server will still work on by itself. Null from a
     *  server that predates the split. */
    val inFlightAssets: Int? = null,
    /** Backup assets with a task out of attempts. */
    val failedAssets: Int? = null
)

/** "Retry all my failed" (server 2.18+): tasks queued again and their photos. */
@Serializable
data class RetryMyFailedResponse(val retried: Int = 0, val assets: Int = 0)

@Serializable
data class RetryTaskResponse(
    val assetId: String,
    val taskType: String,
    val status: String
)

@Serializable
data class RetryAllTasksResponse(
    val assetId: String,
    val retried: Int
)

// Admin failures registry DTOs — mirror /api/admin/enrichment/failures shape.
@Serializable
data class AdminEnrichmentFailureDto(
    val taskId: String,
    val assetId: String,
    val fileName: String = "",
    @Serializable(with = com.photonne.app.data.models.FlexibleInstantSerializer::class)
    val fileCreatedAt: Instant? = null,
    val ownerId: String? = null,
    val ownerName: String? = null,
    val taskType: String,
    val status: String,
    val errorMessage: String? = null,
    val attemptCount: Int = 0,
    val isPermanent: Boolean = false,
    val lastAttemptAt: String? = null,
    /** "Transient" / "Permanent" / "NeedsAction" / "Unknown" — whether trying
     *  again is worth anything. [isPermanent] only says the attempts ran out,
     *  and they run out just as surely when the ML container is down as when
     *  the file is corrupt. Empty on servers older than 1.143. */
    val failureKind: String = "",
    /** The ML service's own error token (`image_unreadable`,
     *  `model_not_loaded`, `inference_failed`…) when it sent one. */
    val failureCode: String? = null
) {
    val kind: EnrichmentFailureKind get() = EnrichmentFailureKind.from(failureKind)
}

/** Mirror of the server's `EnrichmentFailureKind`. [Unknown] also covers rows
 *  that failed before the server started classifying them, and any server too
 *  old to send the field. */
enum class EnrichmentFailureKind {
    Unknown, Transient, Permanent, NeedsAction;

    companion object {
        fun from(raw: String?): EnrichmentFailureKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: Unknown
    }
}

@Serializable
data class AdminEnrichmentFailuresPage(
    val items: List<AdminEnrichmentFailureDto> = emptyList(),
    val nextCursor: String? = null,
    val total: Int = 0,
    val countsByType: Map<String, Int> = emptyMap(),
    /** How the open problems split by cause. Drives the "merece la pena
     *  reintentar" chips without paging through every row. */
    val countsByKind: Map<String, Int> = emptyMap(),
    /** Listed rows that [total] leaves out: still retrying on their own, and
     *  dismissed. [total] and the chips count only the ones out of attempts —
     *  the same number Run Tasks shows as "N con errores". */
    val retrying: Int = 0,
    val suppressed: Int = 0
)

@Serializable
data class AdminEnrichmentTaskActionResponse(
    val taskId: String,
    val status: String
)

@Serializable
data class AdminRetryAllFailuresResponse(
    val retried: Int = 0
)

// Mirror of GET /api/admin/indexing-coverage — the last persisted snapshot of
// the indexing-coverage maintenance task.
@Serializable
data class AdminIndexingCoverageResponse(
    val hasResult: Boolean = false,
    val verifiedAtUtc: String? = null,
    val totalFiles: Int = 0,
    val indexed: Int = 0,
    val unsupported: Int = 0,
    val unindexed: Int = 0,
    val unindexedPaths: List<String> = emptyList(),
    val unindexedTruncated: Boolean = false,
    val offlineLibraries: Int = 0
)

@Serializable
internal data class ExistsByChecksumBody(val assetId: String = "")

@Serializable
internal data class CheckChecksumsRequest(val checksums: List<String>)

@Serializable
internal data class MotionClipsMissingRequest(val assetIds: List<String>)

@Serializable
internal data class MotionClipsMissingBody(val missing: List<String> = emptyList())

@Serializable
internal data class CheckChecksumsBody(val existing: Map<String, String> = emptyMap())

@Serializable
internal data class SetCoverRequest(val assetId: String)

@Serializable
internal data class CreateShareRequest(
    val albumId: String,
    val expiresAt: String? = null,
    val password: String? = null,
    val allowDownload: Boolean = true,
    val maxViews: Int? = null,
    val allowUpload: Boolean = false
)

@Serializable
internal data class UpdateShareRequest(
    val expiresAt: String? = null,
    val password: String? = null,
    val allowDownload: Boolean = true,
    val maxViews: Int? = null,
    val allowUpload: Boolean = false
)

@Serializable
internal data class SetAlbumPermissionBody(
    val userId: String,
    val canRead: Boolean,
    val canWrite: Boolean,
    val canDelete: Boolean,
    val canManagePermissions: Boolean
)

interface PhotonneApi {
    /** Versión del servidor y la app más antigua que atiende (GET /api/version, sin auth). */
    suspend fun getServerVersion(): PublicVersionResponse

    /** Última release publicada (GET /api/version/latest-release). */
    suspend fun getLatestRelease(): LatestReleaseResponse

    suspend fun login(username: String, password: String, deviceId: String, totpCode: String? = null): LoginResponse
    /** Sign-in through an OpenID provider: off on a server without one (or too old to know). */
    suspend fun oidcConfig(): com.photonne.app.data.models.OidcConfig
    /** The one-use ticket the provider's sign-in came back with, for a session. */
    suspend fun exchangeOidcTicket(ticket: String, deviceId: String): LoginResponse
    /** Revokes [refreshToken] on the server (`POST /api/auth/logout`). */
    suspend fun logout(refreshToken: String)
    suspend fun getTimeline(cursor: Instant? = null, pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE): TimelinePage

    /** Timeline skeleton: per-month visible-asset counts, newest first. */
    suspend fun getTimelineBuckets(): List<TimelineBucket>

    /** Full content of one timeline bucket ("yyyy-MM"), newest first. */
    suspend fun getTimelineBucketItems(key: String): List<TimelineItem>

    /** Compressed yearly view: per-year counts + evenly-sampled items. */
    suspend fun getTimelineYears(sample: Int): List<TimelineYearSummary>

    suspend fun listUnsupportedFiles(cursor: Instant? = null, pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE): UnsupportedFilesPage
    suspend fun getUnsupportedFileContent(id: String): AssetContentBytes
    /** Permanent: deletes the file from the server's disk, there is no trash. */
    suspend fun deleteUnsupportedFile(id: String)

    /** "Para organizar" inbox: assets still under MobileBackup, newest first. */
    suspend fun getOrganizeInbox(cursor: Instant? = null, pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE): TimelinePage
    /** Count of unorganized (MobileBackup) assets, for the entry-point badge. */
    /** Contador de la bandeja + el tramo de fechas que cubre. */
    suspend fun getOrganizeSummary(): OrganizeSummary
    /** Lotes propuestos a partir de lo que sigue sin organizar. */
    suspend fun getOrganizeSuggestions(): List<OrganizeSuggestion>
    /** Las fotos de un lote que siguen en la bandeja (las movidas o apartadas, fuera). */
    suspend fun getOrganizeInboxItems(assetIds: List<String>): List<TimelineItem>
    /** Aparta (o devuelve) assets de la bandeja sin moverlos ni archivarlos. */
    suspend fun setOrganizeExcluded(assetIds: List<String>, excluded: Boolean)
    /** Lo que se ha apartado de la bandeja, para poder revisarlo y devolverlo. */
    suspend fun getOrganizeExcluded(cursor: Instant? = null, pageSize: Int = 150): TimelinePage
    /** Dry-run of a condition rule within the MobileBackup inbox: match count + sample. */
    suspend fun previewOrganizeRule(rule: SmartRule, sampleSize: Int = 24): SmartAlbumPreview
    /** Files every inbox asset matching [rule] into [targetFolderId]; returns the
     *  moved count plus the real per-year split. */
    suspend fun moveOrganizeRule(rule: SmartRule, targetFolderId: String, organizeByCaptureYear: Boolean = false): MoveOutcome
    /** Every inbox asset matching [rule], grouped by capture year (with ids), for
     *  the condition-move "Revisar" grid. */
    suspend fun reviewOrganizeRule(rule: SmartRule): List<YearGroup>
    /** The given assets grouped by capture year (with ids), for the manual-move
     *  chips and "Revisar" grid. */
    suspend fun assetYearBreakdown(assetIds: List<String>): List<YearGroup>
    suspend fun getRecentAssets(limit: Int = 10): List<TimelineItem>
    /** Live "on this day" query — what the timeline strip shows. */
    suspend fun getMemories(): List<TimelineItem>
    /** Third-party datasets this server bundles, and their licences. Public. */
    suspend fun getAttributions(): List<Attribution>
    suspend fun getDemoInfo(): com.photonne.app.data.models.DemoInfo
    /** The generated Recuerdos feed, best first. [kind] filters to one MemoryKind. */
    /** [personId]: only the people memories that person is in (their page). */
    suspend fun getMemoryFeed(kind: String? = null, limit: Int = 50, personId: String? = null): List<Memory>
    /** One memory with its assets, in display order (index 0 is the cover). */
    suspend fun getMemory(id: String): MemoryDetail

    /** The user's summary videos, newest request first (GET /api/video-summaries). */
    suspend fun getVideoSummaries(): List<com.photonne.app.data.models.VideoSummary>
    /** Years with videos to summarise, newest first. */
    suspend fun getVideoSummaryYears(): List<com.photonne.app.data.models.VideoSummaryYear>
    /** Asks for (or renders again) the summary of a year or an album. */
    suspend fun requestVideoSummary(
        body: com.photonne.app.data.models.RequestVideoSummaryBody
    ): com.photonne.app.data.models.VideoSummary
    /** Renders a summary whose clips were chosen ("planned") as they are. */
    suspend fun renderVideoSummary(id: String): com.photonne.app.data.models.VideoSummary
    suspend fun getAssetDetail(assetId: String): AssetDetail
    /** Flips the heart (`POST /favorite`). Kept for servers without [setFavorite]. */
    suspend fun toggleFavorite(assetId: String): Boolean
    /**
     * Sets the heart to [isFavorite] (`PUT /favorite`) and returns the
     * server's state. Servers older than the endpoint answer 404/405.
     */
    suspend fun setFavorite(assetId: String, isFavorite: Boolean): Boolean
    /**
     * Sets the heart of several assets at once (`PUT /api/assets/favorite`).
     * Returns the ids that now have it: the server leaves out the ones that
     * are gone or unreadable. Servers older than the endpoint answer 404/405.
     */
    suspend fun setFavorites(assetIds: List<String>, isFavorite: Boolean): List<String>
    suspend fun updateAssetDescription(assetId: String, description: String?)
    /** Adds user tags to an asset. Returns the asset's full (merged) tag list. */
    suspend fun addAssetTags(assetId: String, tags: List<String>): List<String>
    /** Removes one user tag from an asset. Returns the asset's full (merged) tag list. */
    suspend fun removeAssetTag(assetId: String, tag: String): List<String>
    /** The caller's own user tags (`GET /api/tags`), alphabetical; [query]
     *  filters server-side (accent-insensitive). Feeds the add-tag autocomplete. */
    suspend fun getUserTags(query: String? = null): List<String>
    /** Other assets captured on the same calendar day (the asset itself excluded). */
    suspend fun getSameDayAssets(assetId: String, limit: Int = 12): PersonAssetsPage
    suspend fun updateAssetCaptureDate(
        assetId: String,
        dateTaken: Instant,
        writeToFile: Boolean
    ): com.photonne.app.data.models.CaptureDateUpdateResponse
    suspend fun getCaptureDateSuggestion(
        assetId: String
    ): com.photonne.app.data.models.CaptureDateSuggestion
    /** Frames in a motion photo's clip (`GET /motion/frames`); the server
     *  decodes them on the first call. Each one is then a JPEG at
     *  `/api/assets/{id}/motion/frames/{index}`. */
    suspend fun getMotionFrameCount(assetId: String): Int
    /** Saves frame [index] (0-based) as a new photo next to the original.
     *  Returns the new asset's id. */
    suspend fun saveMotionFrame(assetId: String, index: Int): String
    suspend fun getAlbums(): List<AlbumSummary>
    suspend fun getAlbum(albumId: String): AlbumSummary
    suspend fun getAlbumAssets(albumId: String): List<TimelineItem>
    suspend fun createAlbum(name: String, description: String?): AlbumSummary
    suspend fun createSmartAlbum(name: String, description: String?, rule: SmartRule): AlbumSummary
    suspend fun previewSmartAlbum(rule: SmartRule, sampleSize: Int = 24): SmartAlbumPreview
    suspend fun updateAlbum(
        albumId: String,
        name: String,
        description: String?,
        smartRule: SmartRule? = null,
    ): AlbumSummary
    suspend fun getSmartAlbumRule(albumId: String): SmartAlbumRuleDetails
    /** Freezes a smart album into a manual one with its current photos (owner only). */
    suspend fun convertAlbumToManual(albumId: String): AlbumSummary
    suspend fun deleteAlbum(albumId: String)
    suspend fun addAssetToAlbum(albumId: String, assetId: String)
    suspend fun addAssetsToAlbumBatch(albumId: String, assetIds: List<String>)
    suspend fun archiveAssets(assetIds: List<String>)
    suspend fun unarchiveAssets(assetIds: List<String>)
    suspend fun unarchiveAll()
    suspend fun trashAssets(assetIds: List<String>)
    suspend fun restoreAssets(assetIds: List<String>)
    suspend fun restoreAllTrash()
    suspend fun purgeAssets(assetIds: List<String>)
    suspend fun emptyTrash()
    suspend fun getArchivedAssets(
        cursor: Instant? = null,
        pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE
    ): AssetPage
    suspend fun getTrashedAssets(
        cursor: Instant? = null,
        pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE
    ): AssetPage
    suspend fun getSharedTrash(
        cursor: Instant? = null,
        pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE
    ): com.photonne.app.data.models.SharedTrashPage
    suspend fun restoreSharedTrash(assetIds: List<String>)
    suspend fun purgeSharedTrash(assetIds: List<String>)
    suspend fun getFavoriteAssets(
        cursor: Instant? = null,
        pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE
    ): AssetPage
    suspend fun getVideoAssets(
        cursor: Instant? = null,
        pageSize: Int = DEFAULT_TIMELINE_PAGE_SIZE
    ): AssetPage
    /**
     * Streams the ZIP of [assetIds] into [consume] while it arrives, so it
     * never sits whole in memory: [consume] gets the response head and the
     * open body and its result is returned. The connection closes when it
     * returns or throws.
     */
    suspend fun <T> streamAssetsZip(
        assetIds: List<String>,
        fileName: String? = null,
        format: DownloadFormat? = null,
        consume: suspend (DownloadHead, ByteReadChannel) -> T
    ): T
    /**
     * Streams one asset's file into [consume], like [streamAssetsZip]: a
     * video original never sits whole in memory.
     */
    suspend fun <T> streamAssetContent(
        assetId: String,
        format: DownloadFormat? = null,
        consume: suspend (DownloadHead, ByteReadChannel) -> T
    ): T
    suspend fun getDownloadOptions(assetIds: List<String>): DownloadOptions
    suspend fun uploadAsset(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        destination: String? = null,
        deviceName: String? = null,
        fileModifiedAtMillis: Long? = null,
        fileCreatedAtMillis: Long? = null
    ): UploadAssetResponse

    /**
     * Streaming variant of [uploadAsset]: the multipart body is read from
     * [source] on the fly instead of a ByteArray, keeping memory flat for
     * large videos (a 500 MB allocation OOMs Android outright). [source]
     * is consumed once; callers retrying must supply a fresh one.
     *
     * [fileModifiedAtMillis]/[fileCreatedAtMillis] carry the device-side
     * original timestamps (epoch millis UTC) so the server can preserve
     * the file's real dates instead of stamping the upload time.
     *
     * [onProgress] receives the bytes sent so far and the total content
     * length as the body streams to the server, for a per-file progress bar.
     */
    suspend fun uploadAssetStream(
        fileName: String,
        mimeType: String,
        source: kotlinx.io.Source,
        sizeBytes: Long,
        destination: String? = null,
        deviceName: String? = null,
        fileModifiedAtMillis: Long? = null,
        fileCreatedAtMillis: Long? = null,
        onProgress: ((bytesSent: Long, totalBytes: Long) -> Unit)? = null
    ): UploadAssetResponse

    /**
     * Stores the motion clip of the Live Photo still [assetId] next to it
     * (idempotent: an already paired still just answers OK). A server older
     * than the endpoint answers 404, surfaced as a [PhotonneApiException].
     */
    suspend fun attachMotionClip(
        assetId: String,
        fileName: String,
        mimeType: String,
        source: kotlinx.io.Source,
        sizeBytes: Long,
        onProgress: ((bytesSent: Long, totalBytes: Long) -> Unit)? = null
    )

    /** Which of the caller's stills [assetIds] have no motion clip yet (1000 per call at most). */
    suspend fun motionClipsMissing(assetIds: List<String>): List<String>

    /** Lists the caller's assets with at least one Pending or Failed enrichment task. */
    suspend fun listPendingEnrichment(
        cursor: Instant? = null,
        pageSize: Int = 50
    ): PendingEnrichmentPage

    /** Full enrichment-task breakdown for a single asset. */
    suspend fun getAssetEnrichment(assetId: String): AssetEnrichmentResponse

    /** Resets a single enrichment task to Pending and re-enqueues it. */
    suspend fun retryEnrichmentTask(assetId: String, taskType: String): RetryTaskResponse

    /** Resets all Failed enrichment tasks of an asset and re-enqueues them. */
    suspend fun retryAllEnrichmentTasks(assetId: String): RetryAllTasksResponse

    /**
     * Queues again, in one request, every task of mine out of attempts, the
     * ones the status screen counts as failed. Null on a server older than
     * 2.18, which has no such endpoint.
     */
    suspend fun retryMyFailedEnrichment(): RetryMyFailedResponse?

    /** Admin-wide registry of Failed/Suppressed enrichment tasks across all users. */
    suspend fun adminEnrichmentFailures(
        type: String? = null,
        kind: String? = null,
        cursor: String? = null,
        pageSize: Int = 50
    ): AdminEnrichmentFailuresPage

    /** Resets one Failed/Suppressed task back to Pending and re-enqueues it (admin). */
    suspend fun adminRetryEnrichmentFailure(taskId: String): AdminEnrichmentTaskActionResponse

    /** Resets every Failed task that ran out of attempts (optionally of one type or cause) back to Pending (admin). */
    suspend fun adminRetryAllEnrichmentFailures(
        type: String? = null,
        kind: String? = null
    ): AdminRetryAllFailuresResponse

    /** Marks one Failed task as Suppressed so no sweep ever retries the asset again (admin). */
    suspend fun adminSuppressEnrichmentFailure(taskId: String): AdminEnrichmentTaskActionResponse

    /** Last persisted result of the indexing-coverage verification (admin). */
    suspend fun adminIndexingCoverage(): AdminIndexingCoverageResponse
    /**
     * Looks up an existing asset by SHA-256 checksum on the server.
     * Returns the asset id when the user already has a matching file
     * (HTTP 200), null when nothing matches (HTTP 404). Anything else
     * propagates as a [PhotonneApiException].
     */
    suspend fun assetExistsByChecksum(sha256: String): String?

    /**
     * Bulk SHA-256 existence check. Returns a map of checksum → assetId
     * for the hashes the current user already has; absent checksums do
     * not exist on the server. The server caps each request at 1000
     * checksums — callers batch accordingly.
     */
    suspend fun checkChecksums(checksums: List<String>): Map<String, String>
    suspend fun getMapPoints(): List<MapPoint>
    suspend fun removeAssetFromAlbum(albumId: String, assetId: String)
    /** Quita varias de una vez; se pueden restaurar durante 30 días. */
    suspend fun removeAssetsFromAlbum(albumId: String, assetIds: List<String>): RemoveAlbumAssetsResult
    /** Lo quitado del álbum en los últimos 30 días, lo más reciente primero. */
    suspend fun getRemovedAlbumAssets(albumId: String): List<RemovedAlbumAsset>
    /** Devuelve fotos quitadas a su sitio en el álbum. */
    suspend fun restoreAlbumAssets(albumId: String, assetIds: List<String>): RestoreAlbumAssetsResult
    suspend fun setAlbumCover(albumId: String, assetId: String): AlbumSummary
    suspend fun leaveAlbum(albumId: String)

    /**
     * Deletes several albums in one request, each as [deleteAlbum] would.
     * Null on a server older than 2.18, which has no batch: the caller then
     * goes album by album.
     */
    suspend fun deleteAlbumsBatch(albumIds: List<String>): BatchResult?

    /** As [deleteAlbumsBatch], leaving albums shared with me. */
    suspend fun leaveAlbumsBatch(albumIds: List<String>): BatchResult?

    /**
     * Puts [assetIds] in a new album named [name] and creates its public link,
     * in one request and one transaction (server 2.18+): a failure leaves no
     * album behind. Null on an older server.
     */
    suspend fun shareAssetsAsLink(name: String, assetIds: List<String>, allowDownload: Boolean): ShareAssetsResult?

    /**
     * Takes several photos out of a person in one request, the face counts
     * recomputed once (server 2.18+). Null on an older server.
     */
    suspend fun unlinkAssetsFromPerson(personId: String, assetIds: List<String>): UnlinkAssetsResult?
    /** Fija o desfija un álbum solo para el usuario actual (idempotente). */
    suspend fun setAlbumPinned(albumId: String, pinned: Boolean)
    suspend fun listAlbumShares(albumId: String): List<AlbumShareLink>
    /**
     * The user's links. With [includeInactive], also the expired and used-up
     * ones, flagged (server 2.17+; an older one sends the active ones only).
     */
    suspend fun getSentShares(includeInactive: Boolean = false): List<SentShareLink>

    /**
     * The photos guests uploaded through my request link [token]. Null on a
     * server that doesn't record them yet (no such route).
     */
    suspend fun getShareUploads(token: String): com.photonne.app.data.models.ShareUploadsResult?

    /** Deletes the user's expired and used-up links; how many went (server 2.17+). */
    suspend fun deleteInactiveSentShares(): Int
    suspend fun createAlbumShare(
        albumId: String,
        expiresAt: Instant?,
        password: String?,
        allowDownload: Boolean,
        maxViews: Int?,
        allowUpload: Boolean
    ): AlbumShareLink
    suspend fun updateShare(
        token: String,
        expiresAt: Instant?,
        password: String?,
        allowDownload: Boolean,
        maxViews: Int?,
        allowUpload: Boolean
    ): ShareUpdateResult
    suspend fun revokeShare(token: String)

    /**
     * Vista pública de un enlace compartido (sin sesión). [serverUrl] es el
     * servidor que lo emitió cuando no es el de la sesión (llega en el enlace
     * `photonne://share/{token}?server=`); null usa el configurado. El token de
     * sesión nunca viaja a un servidor ajeno (ver trustedHosts del cliente).
     */
    suspend fun getPublicShare(
        token: String,
        password: String? = null,
        serverUrl: String? = null
    ): com.photonne.app.data.models.PublicShareContent
    suspend fun getShareableUsers(): List<ShareableUser>
    suspend fun listAlbumPermissions(albumId: String): List<AlbumPermission>
    suspend fun setAlbumPermission(
        albumId: String,
        userId: String,
        canRead: Boolean,
        canWrite: Boolean,
        canDelete: Boolean,
        canManagePermissions: Boolean
    ): AlbumPermission
    suspend fun removeAlbumPermission(albumId: String, userId: String)
    suspend fun getFolders(): List<FolderSummary>
    suspend fun getFolder(folderId: String): FolderSummary
    suspend fun getFolderAssets(folderId: String): List<TimelineItem>
    suspend fun createFolder(name: String, parentFolderId: String?, isSharedSpace: Boolean): FolderSummary
    suspend fun updateFolder(folderId: String, name: String, parentFolderId: String?): FolderSummary
    suspend fun deleteFolder(folderId: String)
    suspend fun setFolderDiscoveryIncluded(folderId: String, included: Boolean)
    suspend fun setFolderPinned(folderId: String, pinned: Boolean)

    /** Chooses one of the folder's own photos as its cover. */
    suspend fun setFolderCover(folderId: String, assetId: String): com.photonne.app.data.models.FolderCoverResult

    /** Goes back to the automatic cover (the folder's newest photo). */
    suspend fun clearFolderCover(folderId: String): com.photonne.app.data.models.FolderCoverResult
    suspend fun listFolderPermissions(folderId: String): List<AlbumPermission>
    suspend fun setFolderPermission(
        folderId: String,
        userId: String,
        canRead: Boolean,
        canWrite: Boolean,
        canDelete: Boolean,
        canManagePermissions: Boolean
    ): AlbumPermission
    suspend fun removeFolderPermission(folderId: String, userId: String)
    suspend fun moveFolderAssets(
        sourceFolderId: String?,
        targetFolderId: String,
        assetIds: List<String>,
        organizeByCaptureYear: Boolean = false
    ): MoveOutcome
    suspend fun searchAssets(
        q: String? = null,
        from: String? = null,
        to: String? = null,
        folder: String? = null,
        personIds: List<String> = emptyList(),
        objectLabels: List<String> = emptyList(),
        sceneLabels: List<String> = emptyList(),
        textQuery: String? = null,
        /** "image" o "video"; null, los dos. */
        mediaType: String? = null,
        pageSize: Int? = null,
        offset: Int? = null,
        /** A whole tag name (user or structural), as the viewer shows it. */
        tag: String? = null,
        cameraMake: String? = null,
        cameraModel: String? = null,
        placeId: String? = null
    ): SearchResponse
    suspend fun semanticSearch(q: String, limit: Int? = null): SemanticSearchResponse
    suspend fun listObjectLabels(q: String? = null, limit: Int? = null): List<ObjectLabel>
    suspend fun listSceneLabels(q: String? = null, limit: Int? = null): List<SceneLabel>
    /** Places of the user's photos, most photographed first. Empty on a server without them. */
    suspend fun listPlaces(limit: Int? = null): List<com.photonne.app.data.models.PlaceFacet>
    /**
     * One connection to `GET /api/events`: the names of the events the server
     * sends ("library", "notifications") until the stream ends. Throws when
     * it can't connect; reconnecting is the caller's business.
     */
    fun serverEvents(): Flow<String>
    suspend fun listPeople(
        search: String? = null,
        includeHidden: Boolean = false,
        limit: Int? = null,
        offset: Int? = null,
        /** "name" | "facecount"; null = nº de caras desc (el del servidor). */
        sort: String? = null,
        sortDir: String? = null,
        unnamedFirst: Boolean = false
    ): PeoplePage
    suspend fun renamePerson(personId: String, name: String?)
    suspend fun getPerson(personId: String): Person
    suspend fun hidePerson(personId: String)
    suspend fun unhidePerson(personId: String)
    suspend fun getPersonAssets(
        personId: String,
        limit: Int? = null,
        offset: Int? = null
    ): PersonAssetsPage
    suspend fun listPersonSuggestions(
        personId: String,
        limit: Int? = null,
        offset: Int? = null
    ): PersonSuggestionsPage
    /** Every pending suggestion, of anyone ("¿Quién es?"). Empty on servers without it. */
    suspend fun listFaceSuggestions(limit: Int? = null, offset: Int? = null): PersonSuggestionsPage
    suspend fun acceptAllPersonSuggestions(personId: String): BulkSuggestionResult
    suspend fun dismissAllPersonSuggestions(personId: String): BulkSuggestionResult
    suspend fun acceptFaceSuggestion(faceId: String): AssignFaceResponse
    suspend fun dismissFaceSuggestion(faceId: String)
    suspend fun assignFace(
        faceId: String,
        personId: String? = null,
        newPersonName: String? = null
    ): AssignFaceResponse
    suspend fun rejectFace(faceId: String)
    suspend fun unassignFace(faceId: String)
    suspend fun mergePeople(targetPersonId: String, sourcePersonId: String)
    suspend fun reclusterPeople(): ReclusterResponse
    suspend fun getAssetFaces(assetId: String): List<Face>
    /** Texto reconocido (OCR), en orden de lectura. Solo del propietario (404 si no). */
    suspend fun getAssetText(assetId: String): List<com.photonne.app.data.models.RecognizedTextLine>
    /** Objetos detectados, por confianza. Solo del propietario (404 si no). */
    suspend fun getAssetObjects(assetId: String): List<com.photonne.app.data.models.DetectedObject>
    /** Escenas clasificadas, por rango. Solo del propietario (404 si no). */
    suspend fun getAssetScenes(assetId: String): List<com.photonne.app.data.models.ClassifiedScene>
    suspend fun listPersonFaces(
        personId: String,
        limit: Int? = null,
        offset: Int? = null
    ): PersonFacesPage
    suspend fun setPersonCoverFace(personId: String, faceId: String)
    suspend fun unlinkAssetFromPerson(personId: String, assetId: String): UnlinkAssetResponse

    suspend fun getCurrentUser(): UserDto
    suspend fun updateProfile(request: com.photonne.app.data.models.UpdateProfileRequest): UserDto
    suspend fun changePassword(
        request: com.photonne.app.data.models.ChangePasswordRequest
    ): com.photonne.app.data.models.ChangePasswordResponse
    suspend fun getStorageInfo(): com.photonne.app.data.models.StorageInfoDto
    suspend fun deleteMyAccount(request: com.photonne.app.data.models.DeleteAccountRequest)
    suspend fun previewMyRename(newUsername: String): com.photonne.app.data.models.RenamePreviewDto

    // Administration ---------------------------------------------------------
    suspend fun adminListUsers(): List<UserDto>
    suspend fun adminGetUser(id: String): UserDto
    suspend fun adminCreateUser(
        request: com.photonne.app.data.models.CreateUserRequest
    ): UserDto
    suspend fun adminUpdateUser(
        id: String,
        request: com.photonne.app.data.models.UpdateUserRequest
    ): UserDto
    suspend fun adminDeleteUser(id: String)
    suspend fun adminResetUserPassword(
        id: String,
        request: com.photonne.app.data.models.AdminResetPasswordRequest
    ): com.photonne.app.data.models.AdminResetPasswordResponse
    suspend fun adminPromoteToPrimary(id: String)
    suspend fun adminGetStats(): com.photonne.app.data.models.AdminStatsResponse
    suspend fun adminGetVersion(refresh: Boolean = false): com.photonne.app.data.models.VersionInfoResponse
    suspend fun adminGetTrashStats(): com.photonne.app.data.models.TrashStatsResponse
    suspend fun adminCleanupExpiredTrash(): com.photonne.app.data.models.TrashCleanupResult

    // Generic settings -------------------------------------------------------
    suspend fun adminGetSetting(key: String): com.photonne.app.data.models.SettingDto
    suspend fun adminSaveSetting(
        key: String,
        value: String
    ): com.photonne.app.data.models.SaveSettingResponse

    // External libraries -----------------------------------------------------
    suspend fun adminListLibraries(): List<com.photonne.app.data.models.ExternalLibraryDto>
    suspend fun adminCreateLibrary(
        request: com.photonne.app.data.models.CreateLibraryRequest
    ): com.photonne.app.data.models.ExternalLibraryDto
    suspend fun adminUpdateLibrary(
        id: String,
        request: com.photonne.app.data.models.UpdateLibraryRequest
    ): com.photonne.app.data.models.ExternalLibraryDto
    suspend fun adminDeleteLibrary(id: String)
    suspend fun adminScanLibrary(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.LibraryScanProgress>
    suspend fun adminListLibraryPermissions(
        id: String
    ): List<com.photonne.app.data.models.LibraryPermissionDto>
    suspend fun adminSetLibraryPermission(
        id: String,
        userId: String,
        canRead: Boolean
    ): com.photonne.app.data.models.LibraryPermissionDto
    suspend fun adminRemoveLibraryPermission(id: String, userId: String)

    // ML backfill / maintenance ---------------------------------------------
    suspend fun adminBackfill(
        kind: String,
        request: com.photonne.app.data.models.BackfillRequest
    ): com.photonne.app.data.models.BackfillResponse
    suspend fun adminPendingCount(kind: String): com.photonne.app.data.models.PendingCountResponse

    /** Queued / processing / retrying / failed for every enrichment type in one cheap call (admin). */
    suspend fun adminEnrichmentQueueSummary(): com.photonne.app.data.models.EnrichmentQueueSummaryResponse
    suspend fun adminMlPendingTotal(): com.photonne.app.data.models.MlPendingTotalResponse
    suspend fun adminCancelMlQueue(kind: String): com.photonne.app.data.models.CancelQueueResponse
    suspend fun adminRunFaceClustering(): com.photonne.app.data.models.GlobalReclusterResponse
    suspend fun adminMaintenanceTask(
        kind: String
    ): com.photonne.app.data.models.MaintenanceTaskResult

    // Streaming tasks -------------------------------------------------------
    suspend fun adminIndexStream():
        kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.IndexStreamEvent>
    suspend fun adminThumbnailsStream(
        regenerate: Boolean
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.ThumbnailStreamEvent>
    suspend fun adminMetadataStream(
        overwrite: Boolean
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MetadataStreamEvent>
    suspend fun adminDateRestoreStream(
        fromFile: Boolean,
        inferFromPath: Boolean = false,
        useFileDate: Boolean = false,
        writeToFile: Boolean = false,
        dryRun: Boolean = false
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MetadataStreamEvent>
    suspend fun adminDuplicatesStream(
        cleanup: Boolean,
        physical: Boolean
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.DuplicatesStreamEvent>
    suspend fun adminMaintenanceStream(
        kind: String,
        dryRun: Boolean = false
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MaintenanceStreamEvent>
    suspend fun adminFaceClusteringStream():
        kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MaintenanceStreamEvent>

    // Background task registry — lets the UI reconnect to a running task
    // after the user leaves and re-opens an admin screen (or the app).
    suspend fun listBackgroundTasks(): List<com.photonne.app.data.models.BackgroundTaskDto>
    suspend fun cancelBackgroundTask(id: String)
    suspend fun resumeIndexTaskStream(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.IndexStreamEvent>
    suspend fun resumeThumbnailsTaskStream(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.ThumbnailStreamEvent>
    suspend fun resumeMetadataTaskStream(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MetadataStreamEvent>
    suspend fun resumeDateRestoreTaskStream(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MetadataStreamEvent>
    suspend fun resumeMaintenanceTaskStream(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.MaintenanceStreamEvent>
    suspend fun resumeLibraryScanTaskStream(
        id: String
    ): kotlinx.coroutines.flow.Flow<com.photonne.app.data.models.LibraryScanProgress>

    // Database backup / restore --------------------------------------------
    /** Streams the database backup into [consume] (it can be hundreds of MB). */
    suspend fun <T> adminDownloadBackup(
        level: String,
        consume: suspend (DownloadHead, ByteReadChannel) -> T
    ): T
    suspend fun adminRestoreBackup(
        fileName: String,
        bytes: ByteArray
    ): com.photonne.app.data.models.BackupRestoreResponse

    // User utilities (mirrors /utilities/* pages in the PWA) ----------------
    suspend fun utilitiesDuplicates(): List<com.photonne.app.data.models.UserDuplicateGroup>
    suspend fun utilitiesLargeFiles(count: Int): List<com.photonne.app.data.models.TimelineItem>
    suspend fun utilitiesFolderTree(): List<com.photonne.app.data.models.FolderTreeNode>
    suspend fun utilitiesSummary(): com.photonne.app.data.models.UtilitiesSummary

    // Notifications --------------------------------------------------------
    suspend fun getNotifications(
        page: Int = 1,
        pageSize: Int = 20,
        unreadOnly: Boolean = false
    ): com.photonne.app.data.models.NotificationsPage
    suspend fun getUnreadNotificationCount(): Int
    suspend fun markNotificationRead(id: String)
    suspend fun markAllNotificationsRead()

    companion object {
        const val DEFAULT_TIMELINE_PAGE_SIZE = 80

        // Per-request timeout for /api/assets/timeline. See the timeout block
        // inside getTimeline() for why this exists as a safety net.
        const val TIMELINE_REQUEST_TIMEOUT_MS: Long = 180_000

        // Connect-phase timeout for the timeline calls. Short on purpose: the
        // long request/socket budgets above must not also delay failing a
        // connect to an unreachable host (the public URL from inside the LAN).
        const val TIMELINE_CONNECT_TIMEOUT_MS: Long = 4_000

        // Idle (socket) timeout for the backup data path. See
        // backupIdleTimeout() for the rationale — fail fast on a half-open
        // socket after a WiFi↔cellular switch instead of hanging forever.
        const val BACKUP_SOCKET_TIMEOUT_MS: Long = 60_000
    }
}

class PhotonneApiClient(
    private val client: HttpClient,
    private val baseUrlProvider: () -> String
) : PhotonneApi {

    constructor(client: HttpClient, baseUrl: String) : this(client, { baseUrl })

    private val baseUrl: String get() = baseUrlProvider()

    /** /api/assets/uploads: open a session, send chunks, complete. */
    private val resumableUploader = ResumableUploader(object : ResumableTransport {
        override suspend fun open(request: CreateResumableUploadRequest): ResumableUploadSession? {
            val response: HttpResponse = client.post("$baseUrl/api/assets/uploads") {
                backupIdleTimeout()
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            // No such endpoint: a server older than 2.18.
            if (response.status == HttpStatusCode.NotFound ||
                response.status == HttpStatusCode.MethodNotAllowed
            ) return null
            response.ensureSuccess { "Upload failed ($it)" }
            return response.body()
        }

        override suspend fun status(uploadId: String): ResumableUploadSession? {
            val response: HttpResponse = client.get("$baseUrl/api/assets/uploads/$uploadId") {
                backupIdleTimeout()
            }
            if (response.status == HttpStatusCode.NotFound) return null
            response.ensureSuccess { "Upload status failed ($it)" }
            return response.body()
        }

        override suspend fun send(
            uploadId: String,
            offset: Long,
            bytes: ByteArray,
            onSent: (Long) -> Unit
        ): ResumableAnswer {
            val response: HttpResponse = client.put("$baseUrl/api/assets/uploads/$uploadId") {
                backupIdleTimeout()
                parameter("offset", offset)
                contentType(ContentType.Application.OctetStream)
                onUpload { sent, _ -> onSent(sent) }
                setBody(bytes)
            }
            return when (response.status) {
                HttpStatusCode.OK, HttpStatusCode.Conflict ->
                    ResumableAnswer.At(response.body<ResumableUploadSession>().received)
                HttpStatusCode.NotFound -> ResumableAnswer.Gone
                else -> throw response.apiException("Upload failed (${response.status.value})")
            }
        }

        override suspend fun complete(uploadId: String): ResumableAnswer {
            val response: HttpResponse = client.post("$baseUrl/api/assets/uploads/$uploadId/complete") {
                backupIdleTimeout()
            }
            return when (response.status) {
                HttpStatusCode.OK -> ResumableAnswer.Done(response.body())
                HttpStatusCode.Conflict -> ResumableAnswer.At(response.body<ResumableUploadSession>().received)
                HttpStatusCode.NotFound -> ResumableAnswer.Gone
                else -> throw response.apiException("Upload failed (${response.status.value})")
            }
        }
    })

    override suspend fun getServerVersion(): PublicVersionResponse {
        val response: HttpResponse = client.get("$baseUrl/api/version") {
            skipAuthRefresh()
        }
        response.ensureSuccess { "Server version fetch failed ($it)" }
        return response.body<PublicVersionResponse>()
    }

    override suspend fun getLatestRelease(): LatestReleaseResponse {
        val response: HttpResponse = client.get("$baseUrl/api/version/latest-release")
        response.ensureSuccess { "Latest release fetch failed ($it)" }
        return response.body()
    }

    override suspend fun login(username: String, password: String, deviceId: String, totpCode: String?): LoginResponse {
        val response: HttpResponse = client.post("$baseUrl/api/auth/login") {
            skipAuthRefresh()
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(username = username, password = password, deviceId = deviceId, totpCode = totpCode))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Login failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun oidcConfig(): com.photonne.app.data.models.OidcConfig {
        val response: HttpResponse = client.get("$baseUrl/api/auth/oidc") { skipAuthRefresh() }
        return if (response.status == HttpStatusCode.OK) response.body()
        else com.photonne.app.data.models.OidcConfig()
    }

    override suspend fun exchangeOidcTicket(ticket: String, deviceId: String): LoginResponse {
        val response: HttpResponse = client.post("$baseUrl/api/auth/oidc/exchange") {
            skipAuthRefresh()
            contentType(ContentType.Application.Json)
            setBody(com.photonne.app.data.models.OidcExchangeRequest(ticket = ticket, deviceId = deviceId))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Sign-in failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun logout(refreshToken: String) {
        val response: HttpResponse = client.post("$baseUrl/api/auth/logout") {
            skipAuthRefresh()
            contentType(ContentType.Application.Json)
            setBody(LogoutRequest(refreshToken = refreshToken))
        }
        if (!response.status.isSuccess()) {
            throw response.apiException("Logout failed (${response.status.value})")
        }
    }

    override suspend fun getTimeline(cursor: Instant?, pageSize: Int): TimelinePage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/timeline") {
            // Safety net for large libraries: the Darwin engine's default
            // ~60 s socket timeout would surface as the red "Socket timeout
            // has expired" banner the moment the server takes longer than a
            // minute on cold cache / first page. The real fix is the server
            // refactor (no filesystem scan, projected query, indexed sort);
            // 3 minutes here just makes sure we never trip the banner first.
            timeout {
                requestTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                socketTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                connectTimeoutMillis = PhotonneApi.TIMELINE_CONNECT_TIMEOUT_MS
            }
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Timeline fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getTimelineBuckets(): List<TimelineBucket> {
        // Days too: a server older than 2.18 ignores the parameter.
        val response: HttpResponse = client.get("$baseUrl/api/assets/timeline/buckets") {
            parameter("includeDays", true)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Timeline buckets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getTimelineBucketItems(key: String): List<TimelineItem> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/timeline/buckets/$key") {
            // A dense month (trip, wedding) can be thousands of items on a
            // cold server cache — same safety net as getTimeline().
            timeout {
                requestTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                socketTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                connectTimeoutMillis = PhotonneApi.TIMELINE_CONNECT_TIMEOUT_MS
            }
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Timeline bucket fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getTimelineYears(sample: Int): List<TimelineYearSummary> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/timeline/years") {
            // The sampling pass walks the whole visible library server-side —
            // same safety net as getTimeline() for large cold-cache runs.
            timeout {
                requestTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                socketTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                connectTimeoutMillis = PhotonneApi.TIMELINE_CONNECT_TIMEOUT_MS
            }
            parameter("sample", sample)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Timeline years fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listUnsupportedFiles(cursor: Instant?, pageSize: Int): UnsupportedFilesPage {
        val response: HttpResponse = client.get("$baseUrl/api/unsupported-files") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Unsupported files fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun deleteUnsupportedFile(id: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/unsupported-files/$id")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Unsupported file delete failed (${response.status.value})")
        }
    }

    override suspend fun getOrganizeInbox(cursor: Instant?, pageSize: Int): TimelinePage {
        val response: HttpResponse = client.get("$baseUrl/api/organize/inbox") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize inbox fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getOrganizeSuggestions(): List<OrganizeSuggestion> {
        val response: HttpResponse = client.get("$baseUrl/api/organize/suggestions")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize suggestions fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getOrganizeInboxItems(assetIds: List<String>): List<TimelineItem> {
        val response: HttpResponse = client.post("$baseUrl/api/organize/inbox/items") {
            contentType(ContentType.Application.Json)
            setBody(OrganizeInboxItemsRequest(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize inbox items fetch failed (${response.status.value})")
        }
        return response.body<OrganizeInboxItemsResponse>().items
    }

    override suspend fun setOrganizeExcluded(assetIds: List<String>, excluded: Boolean) {
        val response: HttpResponse = client.post("$baseUrl/api/organize/exclude") {
            contentType(ContentType.Application.Json)
            setBody(OrganizeExcludeRequest(assetIds = assetIds, excluded = excluded))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize exclude failed (${response.status.value})")
        }
    }

    override suspend fun getOrganizeExcluded(cursor: Instant?, pageSize: Int): TimelinePage {
        val response: HttpResponse = client.get("$baseUrl/api/organize/excluded") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize excluded fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getOrganizeSummary(): OrganizeSummary {
        val response: HttpResponse = client.get("$baseUrl/api/organize/inbox/count")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize count fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun previewOrganizeRule(rule: SmartRule, sampleSize: Int): SmartAlbumPreview {
        val response: HttpResponse = client.post("$baseUrl/api/organize/rule/preview") {
            contentType(ContentType.Application.Json)
            setBody(OrganizeRulePreviewRequest(rule = rule, sampleSize = sampleSize))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize rule preview failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun moveOrganizeRule(rule: SmartRule, targetFolderId: String, organizeByCaptureYear: Boolean): MoveOutcome {
        val response: HttpResponse = client.post("$baseUrl/api/organize/rule/move") {
            contentType(ContentType.Application.Json)
            setBody(OrganizeRuleMoveRequest(rule = rule, targetFolderId = targetFolderId, organizeByCaptureYear = organizeByCaptureYear))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize rule move failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun reviewOrganizeRule(rule: SmartRule): List<YearGroup> {
        val response: HttpResponse = client.post("$baseUrl/api/organize/rule/review") {
            contentType(ContentType.Application.Json)
            setBody(OrganizeRuleReviewBody(rule = rule))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Organize rule review failed (${response.status.value})")
        }
        return response.body<OrganizeRuleReviewResponse>().groups
    }

    override suspend fun assetYearBreakdown(assetIds: List<String>): List<YearGroup> {
        val response: HttpResponse = client.post("$baseUrl/api/assets/year-breakdown") {
            contentType(ContentType.Application.Json)
            setBody(AssetYearBreakdownBody(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset year breakdown failed (${response.status.value})")
        }
        return response.body<AssetYearBreakdownResponse>().groups
    }

    override suspend fun getUnsupportedFileContent(id: String): AssetContentBytes {
        val response: HttpResponse =
            client.get("$baseUrl/api/unsupported-files/$id/content")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Unsupported file content fetch failed (${response.status.value})")
        }
        val contentType = response.headers[HttpHeaders.ContentType]
            ?: "application/octet-stream"
        val suggested = response.headers[HttpHeaders.ContentDisposition]
            ?.let(::parseContentDispositionFilename)
            ?: "photonne_$id"
        return AssetContentBytes(
            bytes = response.body(),
            mimeType = contentType,
            suggestedFileName = suggested
        )
    }

    override suspend fun getRecentAssets(limit: Int): List<TimelineItem> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/recent") {
            parameter("limit", limit)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Recent assets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getMemories(): List<TimelineItem> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/memories")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Memories fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAttributions(): List<Attribution> {
        val response: HttpResponse = client.get("$baseUrl/api/attributions")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Attributions fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getDemoInfo(): com.photonne.app.data.models.DemoInfo {
        val response: HttpResponse = client.get("$baseUrl/api/admin/demo-info")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Demo info fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getMemoryFeed(kind: String?, limit: Int, personId: String?): List<Memory> {
        val response: HttpResponse = client.get("$baseUrl/api/memories") {
            if (!kind.isNullOrBlank()) parameter("kind", kind)
            if (!personId.isNullOrBlank()) parameter("personId", personId)
            parameter("limit", limit)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Memory feed fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getMemory(id: String): MemoryDetail {
        val response: HttpResponse = client.get("$baseUrl/api/memories/$id")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Memory fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getVideoSummaries(): List<com.photonne.app.data.models.VideoSummary> {
        val response: HttpResponse = client.get("$baseUrl/api/video-summaries")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Video summaries fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getVideoSummaryYears(): List<com.photonne.app.data.models.VideoSummaryYear> {
        val response: HttpResponse = client.get("$baseUrl/api/video-summaries/years")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Video summary years fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun requestVideoSummary(
        body: com.photonne.app.data.models.RequestVideoSummaryBody
    ): com.photonne.app.data.models.VideoSummary {
        val response: HttpResponse = client.post("$baseUrl/api/video-summaries") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        // 202 when queued; 200 when it was already on its way.
        if (!response.status.isSuccess()) {
            throw response.apiException("Video summary request failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun renderVideoSummary(id: String): com.photonne.app.data.models.VideoSummary {
        val response: HttpResponse = client.post("$baseUrl/api/video-summaries/$id/render")
        if (!response.status.isSuccess()) {
            throw response.apiException("Video summary render failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAssetDetail(assetId: String): AssetDetail {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset detail fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun <T> streamAssetsZip(
        assetIds: List<String>,
        fileName: String?,
        format: DownloadFormat?,
        consume: suspend (DownloadHead, ByteReadChannel) -> T
    ): T {
        require(assetIds.isNotEmpty()) { "A ZIP needs at least one asset" }
        // prepare/execute instead of post(): post() buffers the whole body
        // before returning, which is what this endpoint must not do.
        return client.preparePost("$baseUrl/api/assets/download-zip") {
            contentType(ContentType.Application.Json)
            setBody(
                DownloadZipBody(
                    assetIds = assetIds,
                    fileName = fileName,
                    format = format?.apiValue
                )
            )
        }.execute { response ->
            if (response.status != HttpStatusCode.OK) {
                throw response.apiException("Download failed (${response.status.value})")
            }
            consume(
                response.downloadHead(
                    fallbackName = "${fileName ?: "photonne"}.zip",
                    fallbackMimeType = "application/zip"
                ),
                response.bodyAsChannel()
            )
        }
    }

    private fun HttpResponse.downloadHead(fallbackName: String, fallbackMimeType: String) =
        DownloadHead(
            mimeType = headers[HttpHeaders.ContentType] ?: fallbackMimeType,
            suggestedFileName = headers[HttpHeaders.ContentDisposition]
                ?.let(::parseContentDispositionFilename)
                ?: fallbackName,
            contentLength = headers[HttpHeaders.ContentLength]?.toLongOrNull()?.takeIf { it >= 0 }
        )

    override suspend fun getDownloadOptions(assetIds: List<String>): DownloadOptions {
        if (assetIds.isEmpty()) return DownloadOptions()
        val response: HttpResponse = client.post("$baseUrl/api/assets/download-options") {
            contentType(ContentType.Application.Json)
            setBody(DownloadOptionsBody(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Download options failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun <T> streamAssetContent(
        assetId: String,
        format: DownloadFormat?,
        consume: suspend (DownloadHead, ByteReadChannel) -> T
    ): T = client.prepareGet("$baseUrl/api/assets/$assetId/content") {
        parameter("download", true)
        format?.let { parameter("format", it.apiValue) }
    }.execute { response ->
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset content fetch failed (${response.status.value})")
        }
        consume(
            response.downloadHead(
                fallbackName = "photonne_$assetId",
                fallbackMimeType = "application/octet-stream"
            ),
            response.bodyAsChannel()
        )
    }

    private fun parseContentDispositionFilename(header: String): String? {
        // RFC 6266; very permissive — handles `filename="x"`, `filename=x`,
        // and `filename*=UTF-8''percent-encoded` from ASP.NET Core.
        val star = "filename*="
        val plain = "filename="
        val starIdx = header.indexOf(star, ignoreCase = true)
        if (starIdx >= 0) {
            val raw = header.substring(starIdx + star.length).substringBefore(';').trim()
            val payload = raw.substringAfter("''", raw)
            return runCatching { percentDecodeUtf8(payload) }
                .getOrDefault(payload)
                .ifEmpty { null }
        }
        val plainIdx = header.indexOf(plain, ignoreCase = true)
        if (plainIdx >= 0) {
            return header.substring(plainIdx + plain.length).substringBefore(';').trim()
                .trim('"').ifEmpty { null }
        }
        return null
    }

    private fun percentDecodeUtf8(input: String): String {
        val bytes = ArrayList<Byte>(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '%' && i + 2 < input.length) {
                val code = input.substring(i + 1, i + 3).toIntOrNull(16)
                if (code != null) {
                    bytes.add(code.toByte())
                    i += 3
                    continue
                }
            }
            bytes.add(ch.code.toByte())
            i++
        }
        return bytes.toByteArray().decodeToString()
    }

    override suspend fun toggleFavorite(assetId: String): Boolean {
        val response: HttpResponse = client.post("$baseUrl/api/assets/$assetId/favorite")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Favorite toggle failed (${response.status.value})")
        }
        val body: FavoriteResponse = response.body()
        return body.isFavorite
    }

    override suspend fun setFavorite(assetId: String, isFavorite: Boolean): Boolean {
        val response: HttpResponse = client.put("$baseUrl/api/assets/$assetId/favorite") {
            contentType(ContentType.Application.Json)
            setBody(SetFavoriteRequest(isFavorite))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Favorite update failed (${response.status.value})")
        }
        return response.body<FavoriteResponse>().isFavorite
    }

    override suspend fun setFavorites(assetIds: List<String>, isFavorite: Boolean): List<String> {
        if (assetIds.isEmpty()) return emptyList()
        val response: HttpResponse = client.put("$baseUrl/api/assets/favorite") {
            contentType(ContentType.Application.Json)
            setBody(SetFavoritesRequest(assetIds, isFavorite))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Favorites update failed (${response.status.value})")
        }
        return response.body<SetFavoritesResponse>().assetIds
    }

    override suspend fun getAlbums(): List<AlbumSummary> {
        val response: HttpResponse = client.get("$baseUrl/api/albums")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Albums fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAlbum(albumId: String): AlbumSummary {
        val response: HttpResponse = client.get("$baseUrl/api/albums/$albumId")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Album fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAlbumAssets(albumId: String): List<TimelineItem> {
        val response: HttpResponse = client.get("$baseUrl/api/albums/$albumId/assets")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Album assets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun createAlbum(name: String, description: String?): AlbumSummary {
        val response: HttpResponse = client.post("$baseUrl/api/albums") {
            contentType(ContentType.Application.Json)
            setBody(AlbumWriteRequest(name = name, description = description))
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.Created) {
            throw response.apiException("Album create failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun createSmartAlbum(name: String, description: String?, rule: SmartRule): AlbumSummary {
        val response: HttpResponse = client.post("$baseUrl/api/albums") {
            contentType(ContentType.Application.Json)
            setBody(SmartAlbumWriteRequest(name = name, description = description, smartRule = rule))
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.Created) {
            throw response.apiException("Smart album create failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun previewSmartAlbum(rule: SmartRule, sampleSize: Int): SmartAlbumPreview {
        val response: HttpResponse = client.post("$baseUrl/api/albums/preview") {
            contentType(ContentType.Application.Json)
            setBody(SmartAlbumPreviewRequest(rule = rule, sampleSize = sampleSize))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Smart album preview failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun updateAlbum(
        albumId: String,
        name: String,
        description: String?,
        smartRule: SmartRule?,
    ): AlbumSummary {
        val response: HttpResponse = client.put("$baseUrl/api/albums/$albumId") {
            contentType(ContentType.Application.Json)
            setBody(AlbumWriteRequest(name = name, description = description, smartRule = smartRule))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Album update failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getSmartAlbumRule(albumId: String): SmartAlbumRuleDetails {
        val response: HttpResponse = client.get("$baseUrl/api/albums/$albumId/rule")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Smart album rule load failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun convertAlbumToManual(albumId: String): AlbumSummary {
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/convert-to-manual")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Album conversion failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun deleteAlbum(albumId: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/albums/$albumId")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Album delete failed (${response.status.value})")
        }
    }

    override suspend fun addAssetToAlbum(albumId: String, assetId: String) {
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/assets") {
            contentType(ContentType.Application.Json)
            setBody(AddAssetToAlbumRequest(assetId = assetId))
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.Created &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Add asset to album failed (${response.status.value})")
        }
    }

    override suspend fun updateAssetDescription(assetId: String, description: String?) {
        val response: HttpResponse = client.patch("$baseUrl/api/assets/$assetId/description") {
            contentType(ContentType.Application.Json)
            setBody(UpdateDescriptionBody(caption = description?.takeIf { it.isNotBlank() }))
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Update description failed (${response.status.value})")
        }
    }

    override suspend fun addAssetTags(assetId: String, tags: List<String>): List<String> {
        val response: HttpResponse = client.post("$baseUrl/api/assets/$assetId/tags") {
            contentType(ContentType.Application.Json)
            setBody(AddTagsBody(tags = tags))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Add tags failed (${response.status.value})")
        }
        return response.body<AssetTagsResponse>().tags
    }

    override suspend fun removeAssetTag(assetId: String, tag: String): List<String> {
        val response: HttpResponse =
            client.delete("$baseUrl/api/assets/$assetId/tags/${tag.encodeURLPathPart()}")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Remove tag failed (${response.status.value})")
        }
        return response.body<AssetTagsResponse>().tags
    }

    override suspend fun getUserTags(query: String?): List<String> {
        val response: HttpResponse = client.get("$baseUrl/api/tags") {
            if (!query.isNullOrBlank()) parameter("query", query)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Get tags failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getSameDayAssets(assetId: String, limit: Int): PersonAssetsPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/same-day") {
            parameter("limit", limit)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Same-day assets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun updateAssetCaptureDate(
        assetId: String,
        dateTaken: Instant,
        writeToFile: Boolean
    ): com.photonne.app.data.models.CaptureDateUpdateResponse {
        val response: HttpResponse = client.patch("$baseUrl/api/assets/$assetId/date") {
            contentType(ContentType.Application.Json)
            // Instant.toString() yields ISO-8601 with 'Z'; the server parses it as
            // a DateTimeOffset and persists UTC.
            setBody(UpdateCaptureDateBody(dateTaken = dateTaken.toString(), writeToFile = writeToFile))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Update capture date failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getCaptureDateSuggestion(
        assetId: String
    ): com.photonne.app.data.models.CaptureDateSuggestion {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/date/suggestion")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Capture date suggestion failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getMotionFrameCount(assetId: String): Int {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/motion/frames")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Motion frames fetch failed (${response.status.value})")
        }
        return response.body<MotionFramesResponse>().frameCount
    }

    override suspend fun saveMotionFrame(assetId: String, index: Int): String {
        val response: HttpResponse = client.post("$baseUrl/api/assets/$assetId/motion/frames/$index/save")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Save motion frame failed (${response.status.value})")
        }
        return response.body<SaveMotionFrameResponse>().assetId
    }

    override suspend fun addAssetsToAlbumBatch(albumId: String, assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/assets/batch") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.Created &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Add assets batch failed (${response.status.value})")
        }
    }

    override suspend fun archiveAssets(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/archive") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Archive failed (${response.status.value})")
        }
    }

    override suspend fun trashAssets(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/delete") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Trash failed (${response.status.value})")
        }
    }

    override suspend fun unarchiveAssets(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/unarchive") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        ensureSuccess(response, "Unarchive failed")
    }

    override suspend fun unarchiveAll() {
        val response: HttpResponse = client.post("$baseUrl/api/assets/archive/unarchive-all")
        ensureSuccess(response, "Unarchive all failed")
    }

    override suspend fun restoreAssets(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/restore") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        ensureSuccess(response, "Restore failed")
    }

    override suspend fun restoreAllTrash() {
        val response: HttpResponse = client.post("$baseUrl/api/assets/trash/restore-all")
        ensureSuccess(response, "Restore all failed")
    }

    override suspend fun purgeAssets(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/purge") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        ensureSuccess(response, "Purge failed")
    }

    override suspend fun emptyTrash() {
        val response: HttpResponse = client.post("$baseUrl/api/assets/trash/empty")
        ensureSuccess(response, "Empty trash failed")
    }

    override suspend fun getArchivedAssets(cursor: Instant?, pageSize: Int): AssetPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/archived") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Archived list failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getTrashedAssets(cursor: Instant?, pageSize: Int): AssetPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/trash") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Trash list failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getSharedTrash(cursor: Instant?, pageSize: Int): com.photonne.app.data.models.SharedTrashPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/shared-trash") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Shared trash list failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun restoreSharedTrash(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/shared-trash/restore") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        ensureSuccess(response, "Shared trash restore failed")
    }

    override suspend fun purgeSharedTrash(assetIds: List<String>) {
        if (assetIds.isEmpty()) return
        val response: HttpResponse = client.post("$baseUrl/api/assets/shared-trash/purge") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        ensureSuccess(response, "Shared trash purge failed")
    }

    override suspend fun getFavoriteAssets(cursor: Instant?, pageSize: Int): AssetPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/favorites") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Favorites list failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getVideoAssets(cursor: Instant?, pageSize: Int): AssetPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/videos") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Videos list failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun uploadAsset(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        destination: String?,
        deviceName: String?,
        fileModifiedAtMillis: Long?,
        fileCreatedAtMillis: Long?
    ): UploadAssetResponse {
        val parsedType = runCatching { ContentType.parse(mimeType) }
            .getOrDefault(ContentType.Application.OctetStream)
        val response: HttpResponse = client.post("$baseUrl/api/assets/upload") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append(
                            key = "file",
                            value = bytes,
                            headers = Headers.build {
                                append(HttpHeaders.ContentType, parsedType.toString())
                                append(
                                    HttpHeaders.ContentDisposition,
                                    "filename=\"${fileName.replace("\"", "")}\""
                                )
                            }
                        )
                        if (!destination.isNullOrBlank()) {
                            append("destination", destination)
                        }
                        if (!deviceName.isNullOrBlank()) {
                            append("deviceName", deviceName)
                        }
                        if (fileModifiedAtMillis != null) {
                            append("fileModifiedAt", fileModifiedAtMillis.toString())
                        }
                        if (fileCreatedAtMillis != null) {
                            append("fileCreatedAt", fileCreatedAtMillis.toString())
                        }
                    }
                )
            )
        }
        // ensureSuccess keeps the error body (the server reports the real
        // cause via Results.Problem), so upload failures are diagnosable
        // from the client instead of showing a bare status code.
        response.ensureSuccess { "Upload failed ($it)" }
        return response.body()
    }

    override suspend fun uploadAssetStream(
        fileName: String,
        mimeType: String,
        source: kotlinx.io.Source,
        sizeBytes: Long,
        destination: String?,
        deviceName: String?,
        fileModifiedAtMillis: Long?,
        fileCreatedAtMillis: Long?,
        onProgress: ((bytesSent: Long, totalBytes: Long) -> Unit)?
    ): UploadAssetResponse {
        val fields = buildMap {
            if (!destination.isNullOrBlank()) put("destination", destination)
            if (!deviceName.isNullOrBlank()) put("deviceName", deviceName)
            if (fileModifiedAtMillis != null) put("fileModifiedAt", fileModifiedAtMillis.toString())
            if (fileCreatedAtMillis != null) put("fileCreatedAt", fileCreatedAtMillis.toString())
        }
        // Big files go in chunks (server 2.18+): a dropped connection or a
        // proxy's body limit no longer loses a long video, and a retry of the
        // same file resumes where it stopped. An older server has no such
        // endpoint and gets the single request, with the source untouched.
        if (sizeBytes >= ResumableUploader.RESUMABLE_FROM) {
            val request = CreateResumableUploadRequest(
                fileName = fileName,
                size = sizeBytes,
                destination = destination?.takeIf { it.isNotBlank() },
                deviceName = deviceName?.takeIf { it.isNotBlank() },
                fileModifiedAt = fileModifiedAtMillis?.toString(),
                fileCreatedAt = fileCreatedAtMillis?.toString()
            )
            val key = listOf(baseUrl, fileName, sizeBytes, destination, deviceName,
                fileModifiedAtMillis, fileCreatedAtMillis).joinToString("|")
            resumableUploader.upload(key, request, source, onProgress)?.let { return it }
        }
        return postStreamedFile(
            "$baseUrl/api/assets/upload", fileName, mimeType, source, sizeBytes, fields, onProgress
        ) { response ->
            response.ensureSuccess { "Upload failed ($it)" }
            response.body()
        }
    }

    override suspend fun attachMotionClip(
        assetId: String,
        fileName: String,
        mimeType: String,
        source: kotlinx.io.Source,
        sizeBytes: Long,
        onProgress: ((bytesSent: Long, totalBytes: Long) -> Unit)?
    ) {
        postStreamedFile(
            "$baseUrl/api/assets/$assetId/motion-clip", fileName, mimeType, source, sizeBytes,
            fields = emptyMap(), onProgress = onProgress
        ) { response ->
            response.ensureSuccess { "Motion clip upload failed ($it)" }
        }
    }

    override suspend fun motionClipsMissing(assetIds: List<String>): List<String> {
        if (assetIds.isEmpty()) return emptyList()
        val response: HttpResponse = client.post("$baseUrl/api/assets/motion-clips/missing") {
            backupIdleTimeout()
            contentType(ContentType.Application.Json)
            setBody(MotionClipsMissingRequest(assetIds))
        }
        response.ensureSuccess { "Motion clip lookup failed ($it)" }
        val body: MotionClipsMissingBody = response.body()
        return body.missing
    }

    /**
     * POSTs [source] as the multipart `file` part (plus [fields]) without ever
     * holding it in memory, and hands the response to [handle] while the
     * request is still scoped.
     */
    private suspend fun <T> postStreamedFile(
        url: String,
        fileName: String,
        mimeType: String,
        source: kotlinx.io.Source,
        sizeBytes: Long,
        fields: Map<String, String>,
        onProgress: ((bytesSent: Long, totalBytes: Long) -> Unit)?,
        handle: suspend (HttpResponse) -> T
    ): T = coroutineScope {
        val parsedType = runCatching { ContentType.parse(mimeType) }
            .getOrDefault(ContentType.Application.OctetStream)

        // Ktor 3.0.x's InputProvider path slurps the WHOLE Input into the
        // channel's write buffer in one writePacket() call — a 500 MB video
        // OOMs the app even though we hand it a streaming source. The
        // ChannelProvider path streams chunk-by-chunk with backpressure, so
        // we pump the source into a bounded ByteChannel ourselves.
        val channel = ByteChannel()
        // Default (not the caller's) dispatcher: source reads block on disk
        // I/O and the caller may be on Main. Android's gallery already wraps
        // uploads in Dispatchers.IO; Default keeps iOS/desktop off Main too.
        val pump = launch(Dispatchers.Default) {
            try {
                val buffer = ByteArray(UPLOAD_COPY_CHUNK)
                while (true) {
                    val read = source.readAtMostTo(buffer, 0, buffer.size)
                    if (read == -1) break
                    channel.writeFully(buffer, 0, read)
                }
                channel.flushAndClose()
            } catch (cause: Throwable) {
                channel.close(cause)
            }
        }

        try {
            val response: HttpResponse = client.post(url) {
                // The pumped channel can't be replayed after a 401.
                oneShotBody()
                // Fail fast if the transfer stalls (network switched away)
                // rather than parking the streamed body forever.
                backupIdleTimeout()
                // Per-file upload progress: Ktor reports bytes written to the
                // socket as the streamed body drains. contentLength is the whole
                // multipart length (slightly above the raw file), good enough
                // for a progress bar.
                if (onProgress != null) {
                    onUpload { bytesSentTotal, contentLength ->
                        if (contentLength != null && contentLength > 0L) {
                            onProgress(bytesSentTotal, contentLength)
                        }
                    }
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append(
                                key = "file",
                                value = ChannelProvider(sizeBytes) { channel },
                                headers = Headers.build {
                                    append(HttpHeaders.ContentType, parsedType.toString())
                                    append(
                                        HttpHeaders.ContentDisposition,
                                        "filename=\"${fileName.replace("\"", "")}\""
                                    )
                                }
                            )
                            fields.forEach { (key, value) -> append(key, value) }
                        }
                    )
                )
            }
            handle(response)
        } finally {
            // If the server replied without draining the body (e.g. an early
            // 4xx), the pump is parked on backpressure — release it.
            pump.cancel()
        }
    }

    override suspend fun assetExistsByChecksum(sha256: String): String? {
        val response: HttpResponse = client.get("$baseUrl/api/assets/exists/$sha256") {
            backupIdleTimeout()
        }
        return when (response.status) {
            HttpStatusCode.OK -> {
                val body: ExistsByChecksumBody = response.body()
                body.assetId.takeIf { it.isNotBlank() }
            }
            HttpStatusCode.NotFound -> null
            else -> throw response.apiException("Hash lookup failed (${response.status.value})")
        }
    }

    override suspend fun checkChecksums(checksums: List<String>): Map<String, String> {
        if (checksums.isEmpty()) return emptyMap()
        val response: HttpResponse = client.post("$baseUrl/api/assets/check-checksums") {
            backupIdleTimeout()
            contentType(ContentType.Application.Json)
            setBody(CheckChecksumsRequest(checksums))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Bulk hash lookup failed (${response.status.value})")
        }
        val body: CheckChecksumsBody = response.body()
        return body.existing
    }

    override suspend fun getMapPoints(): List<MapPoint> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/map/points")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Map points fetch failed (${response.status.value})")
        }
        return response.body()
    }

    private suspend fun ensureSuccess(response: HttpResponse, message: String) {
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("$message (${response.status.value})")
        }
    }

    override suspend fun removeAssetFromAlbum(albumId: String, assetId: String) {
        val response: HttpResponse = client.delete(
            "$baseUrl/api/albums/$albumId/assets/$assetId"
        )
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Remove asset from album failed (${response.status.value})")
        }
    }

    override suspend fun removeAssetsFromAlbum(
        albumId: String,
        assetIds: List<String>
    ): RemoveAlbumAssetsResult {
        if (assetIds.isEmpty()) return RemoveAlbumAssetsResult()
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/assets/remove") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Remove assets from album failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getRemovedAlbumAssets(albumId: String): List<RemovedAlbumAsset> {
        val response: HttpResponse = client.get("$baseUrl/api/albums/$albumId/assets/removed")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Removed album assets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun restoreAlbumAssets(
        albumId: String,
        assetIds: List<String>
    ): RestoreAlbumAssetsResult {
        if (assetIds.isEmpty()) return RestoreAlbumAssetsResult()
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/assets/restore") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds = assetIds))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Restore album assets failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun setAlbumCover(albumId: String, assetId: String): AlbumSummary {
        val response: HttpResponse = client.put("$baseUrl/api/albums/$albumId/cover") {
            contentType(ContentType.Application.Json)
            setBody(SetCoverRequest(assetId = assetId))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Set album cover failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun leaveAlbum(albumId: String) {
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/leave")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Leave album failed (${response.status.value})")
        }
    }

    override suspend fun deleteAlbumsBatch(albumIds: List<String>): BatchResult? =
        albumBatch("delete", albumIds)

    override suspend fun leaveAlbumsBatch(albumIds: List<String>): BatchResult? =
        albumBatch("leave", albumIds)

    private suspend fun albumBatch(action: String, albumIds: List<String>): BatchResult? {
        if (albumIds.isEmpty()) return BatchResult()
        val response: HttpResponse = client.post("$baseUrl/api/albums/batch/$action") {
            contentType(ContentType.Application.Json)
            setBody(AlbumIdsRequest(albumIds))
        }
        if (response.isMissingEndpoint()) return null
        response.ensureSuccess { "Album batch $action failed ($it)" }
        return response.body()
    }

    override suspend fun shareAssetsAsLink(
        name: String,
        assetIds: List<String>,
        allowDownload: Boolean
    ): ShareAssetsResult? {
        val response: HttpResponse = client.post("$baseUrl/api/share/assets") {
            contentType(ContentType.Application.Json)
            setBody(ShareAssetsRequest(name = name, assetIds = assetIds, allowDownload = allowDownload))
        }
        if (response.isMissingEndpoint()) return null
        response.ensureSuccess { "Creating share link failed ($it)" }
        return response.body()
    }

    override suspend fun unlinkAssetsFromPerson(personId: String, assetIds: List<String>): UnlinkAssetsResult? {
        val response: HttpResponse = client.post("$baseUrl/api/people/$personId/assets/unlink") {
            contentType(ContentType.Application.Json)
            setBody(BatchAssetIdsRequest(assetIds))
        }
        // An older server has no such route (404, as an unknown person also
        // answers): the caller then goes photo by photo, which says which.
        if (response.isMissingEndpoint()) return null
        response.ensureSuccess { "Unlink failed ($it)" }
        return response.body()
    }

    /** No such route: a server older than the endpoint (405 where the path exists for other methods). */
    private fun HttpResponse.isMissingEndpoint(): Boolean =
        status == HttpStatusCode.NotFound || status == HttpStatusCode.MethodNotAllowed

    override suspend fun setAlbumPinned(albumId: String, pinned: Boolean) {
        val url = "$baseUrl/api/albums/$albumId/pin"
        val response: HttpResponse = if (pinned) client.put(url) else client.delete(url)
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Pin album failed (${response.status.value})")
        }
    }

    override suspend fun listAlbumShares(albumId: String): List<AlbumShareLink> {
        val response: HttpResponse = client.get("$baseUrl/api/share") {
            parameter("albumId", albumId)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing share links failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getShareUploads(token: String): com.photonne.app.data.models.ShareUploadsResult? {
        val response: HttpResponse = client.get("$baseUrl/api/share/sent/$token/uploads")
        if (response.status == HttpStatusCode.NotFound || response.status == HttpStatusCode.MethodNotAllowed) {
            return null
        }
        response.ensureSuccess { "Listing guest uploads failed ($it)" }
        return response.body()
    }

    override suspend fun getSentShares(includeInactive: Boolean): List<SentShareLink> {
        val response: HttpResponse = client.get("$baseUrl/api/share/sent") {
            if (includeInactive) parameter("includeInactive", true)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing sent share links failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun createAlbumShare(
        albumId: String,
        expiresAt: Instant?,
        password: String?,
        allowDownload: Boolean,
        maxViews: Int?,
        allowUpload: Boolean
    ): AlbumShareLink {
        val response: HttpResponse = client.post("$baseUrl/api/share") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateShareRequest(
                    albumId = albumId,
                    expiresAt = expiresAt?.toString(),
                    password = password?.takeIf { it.isNotBlank() },
                    allowDownload = allowDownload,
                    maxViews = maxViews,
                    allowUpload = allowUpload
                )
            )
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.Created
        ) {
            throw response.apiException("Creating share link failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun updateShare(
        token: String,
        expiresAt: Instant?,
        password: String?,
        allowDownload: Boolean,
        maxViews: Int?,
        allowUpload: Boolean
    ): ShareUpdateResult {
        val response: HttpResponse = client.patch("$baseUrl/api/share/$token") {
            contentType(ContentType.Application.Json)
            setBody(
                UpdateShareRequest(
                    expiresAt = expiresAt?.toString(),
                    password = password,
                    allowDownload = allowDownload,
                    maxViews = maxViews,
                    allowUpload = allowUpload
                )
            )
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Update share link failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun deleteInactiveSentShares(): Int {
        val response: HttpResponse = client.delete("$baseUrl/api/share/sent/inactive")
        response.ensureSuccess { "Deleting inactive links failed ($it)" }
        return response.body<DeletedLinksResponse>().deleted
    }

    override suspend fun revokeShare(token: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/share/$token")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Revoke share link failed (${response.status.value})")
        }
    }

    override suspend fun getPublicShare(
        token: String,
        password: String?,
        serverUrl: String?
    ): com.photonne.app.data.models.PublicShareContent {
        val server = serverUrl ?: baseUrl
        val response: HttpResponse = client.get("$server/api/share/${token.encodeURLPathPart()}") {
            skipAuthRefresh()
            password?.takeIf { it.isNotEmpty() }?.let { parameter("pw", it) }
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Shared link fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getShareableUsers(): List<ShareableUser> {
        val response: HttpResponse = client.get("$baseUrl/api/users/shareable")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing users failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listAlbumPermissions(albumId: String): List<AlbumPermission> {
        val response: HttpResponse = client.get("$baseUrl/api/albums/$albumId/permissions")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing album members failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun setAlbumPermission(
        albumId: String,
        userId: String,
        canRead: Boolean,
        canWrite: Boolean,
        canDelete: Boolean,
        canManagePermissions: Boolean
    ): AlbumPermission {
        val response: HttpResponse = client.post("$baseUrl/api/albums/$albumId/permissions") {
            contentType(ContentType.Application.Json)
            setBody(
                SetAlbumPermissionBody(
                    userId = userId,
                    canRead = canRead,
                    canWrite = canWrite,
                    canDelete = canDelete,
                    canManagePermissions = canManagePermissions
                )
            )
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.Created
        ) {
            throw response.apiException("Granting album permission failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun removeAlbumPermission(albumId: String, userId: String) {
        val response: HttpResponse = client.delete(
            "$baseUrl/api/albums/$albumId/permissions/$userId"
        )
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Removing album member failed (${response.status.value})")
        }
    }

    override suspend fun getFolders(): List<FolderSummary> {
        val response: HttpResponse = client.get("$baseUrl/api/folders")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Folders fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getFolder(folderId: String): FolderSummary {
        val response: HttpResponse = client.get("$baseUrl/api/folders/$folderId")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Folder fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getFolderAssets(folderId: String): List<TimelineItem> {
        val response: HttpResponse = client.get("$baseUrl/api/folders/$folderId/assets")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Folder assets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun createFolder(
        name: String,
        parentFolderId: String?,
        isSharedSpace: Boolean
    ): FolderSummary {
        val response: HttpResponse = client.post("$baseUrl/api/folders") {
            contentType(ContentType.Application.Json)
            setBody(CreateFolderBody(name = name, parentFolderId = parentFolderId, isSharedSpace = isSharedSpace))
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.Created) {
            throw response.apiException("Folder create failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun updateFolder(
        folderId: String,
        name: String,
        parentFolderId: String?
    ): FolderSummary {
        val response: HttpResponse = client.put("$baseUrl/api/folders/$folderId") {
            contentType(ContentType.Application.Json)
            setBody(UpdateFolderBody(name = name, parentFolderId = parentFolderId))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Folder update failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun deleteFolder(folderId: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/folders/$folderId")
        response.ensureSuccess { "Folder delete failed ($it)" }
    }

    override suspend fun setFolderDiscoveryIncluded(folderId: String, included: Boolean) {
        val response: HttpResponse = client.put("$baseUrl/api/folders/$folderId/discovery-visibility") {
            contentType(ContentType.Application.Json)
            setBody(DiscoveryVisibilityBody(included = included))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Folder timeline visibility update failed (${response.status.value})")
        }
    }

    override suspend fun setFolderCover(
        folderId: String,
        assetId: String
    ): com.photonne.app.data.models.FolderCoverResult {
        val response: HttpResponse = client.put("$baseUrl/api/folders/$folderId/cover") {
            contentType(ContentType.Application.Json)
            setBody(SetCoverRequest(assetId = assetId))
        }
        response.ensureSuccess { "Set folder cover failed ($it)" }
        return response.body()
    }

    override suspend fun clearFolderCover(folderId: String): com.photonne.app.data.models.FolderCoverResult {
        val response: HttpResponse = client.delete("$baseUrl/api/folders/$folderId/cover")
        response.ensureSuccess { "Clear folder cover failed ($it)" }
        return response.body()
    }

    override suspend fun setFolderPinned(folderId: String, pinned: Boolean) {
        val url = "$baseUrl/api/folders/$folderId/pin"
        val response: HttpResponse = if (pinned) client.put(url) else client.delete(url)
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Pin folder failed (${response.status.value})")
        }
    }

    override suspend fun listFolderPermissions(folderId: String): List<AlbumPermission> {
        val response: HttpResponse = client.get("$baseUrl/api/folders/$folderId/permissions")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing folder members failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun setFolderPermission(
        folderId: String,
        userId: String,
        canRead: Boolean,
        canWrite: Boolean,
        canDelete: Boolean,
        canManagePermissions: Boolean
    ): AlbumPermission {
        val response: HttpResponse = client.post("$baseUrl/api/folders/$folderId/permissions") {
            contentType(ContentType.Application.Json)
            setBody(
                SetFolderPermissionBody(
                    userId = userId,
                    canRead = canRead,
                    canWrite = canWrite,
                    canDelete = canDelete,
                    canManagePermissions = canManagePermissions
                )
            )
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.Created) {
            throw response.apiException("Granting folder permission failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun removeFolderPermission(folderId: String, userId: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/folders/$folderId/permissions/$userId")
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.NoContent) {
            throw response.apiException("Removing folder member failed (${response.status.value})")
        }
    }

    override suspend fun moveFolderAssets(
        sourceFolderId: String?,
        targetFolderId: String,
        assetIds: List<String>,
        organizeByCaptureYear: Boolean
    ): MoveOutcome {
        val response: HttpResponse = client.post("$baseUrl/api/folders/assets/move") {
            contentType(ContentType.Application.Json)
            setBody(
                MoveFolderAssetsBody(
                    sourceFolderId = sourceFolderId,
                    targetFolderId = targetFolderId,
                    assetIds = assetIds,
                    organizeByCaptureYear = organizeByCaptureYear
                )
            )
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.NoContent) {
            throw response.apiException("Moving folder assets failed (${response.status.value})")
        }
        // Older servers replied 204 with no body: a bare success, i.e. everything
        // requested was moved (callers treat moved < requested as partial).
        return if (response.status == HttpStatusCode.NoContent) MoveOutcome(moved = assetIds.size) else response.body()
    }

    override suspend fun searchAssets(
        q: String?,
        from: String?,
        to: String?,
        folder: String?,
        personIds: List<String>,
        objectLabels: List<String>,
        sceneLabels: List<String>,
        textQuery: String?,
        mediaType: String?,
        pageSize: Int?,
        offset: Int?,
        tag: String?,
        cameraMake: String?,
        cameraModel: String?,
        placeId: String?
    ): SearchResponse {
        val response: HttpResponse = client.get("$baseUrl/api/assets/search") {
            if (!q.isNullOrBlank()) parameter("q", q)
            if (!from.isNullOrBlank()) parameter("from", from)
            if (!to.isNullOrBlank()) parameter("to", to)
            if (!folder.isNullOrBlank()) parameter("folder", folder)
            if (pageSize != null) parameter("pageSize", pageSize)
            if (offset != null && offset > 0) parameter("offset", offset)
            for (id in personIds) parameter("personId", id)
            for (label in objectLabels) parameter("objectLabel", label)
            for (label in sceneLabels) parameter("sceneLabel", label)
            if (!textQuery.isNullOrBlank()) parameter("textQuery", textQuery)
            if (!mediaType.isNullOrBlank()) parameter("type", mediaType)
            if (!tag.isNullOrBlank()) parameter("tag", tag)
            if (!cameraModel.isNullOrBlank()) {
                parameter("cameraModel", cameraModel)
                if (!cameraMake.isNullOrBlank()) parameter("cameraMake", cameraMake)
            }
            if (!placeId.isNullOrBlank()) parameter("placeId", placeId)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Search failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun semanticSearch(q: String, limit: Int?): SemanticSearchResponse {
        val response: HttpResponse = client.get("$baseUrl/api/assets/search/semantic") {
            parameter("q", q)
            if (limit != null) parameter("limit", limit)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Semantic search failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listObjectLabels(q: String?, limit: Int?): List<ObjectLabel> {
        val response: HttpResponse = client.get("$baseUrl/api/objects/labels") {
            if (!q.isNullOrBlank()) parameter("q", q)
            if (limit != null) parameter("limit", limit)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Object labels fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listSceneLabels(q: String?, limit: Int?): List<SceneLabel> {
        val response: HttpResponse = client.get("$baseUrl/api/scenes/labels") {
            if (!q.isNullOrBlank()) parameter("q", q)
            if (limit != null) parameter("limit", limit)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Scene labels fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listPlaces(limit: Int?): List<com.photonne.app.data.models.PlaceFacet> {
        val response: HttpResponse = client.get("$baseUrl/api/places") {
            if (limit != null) parameter("limit", limit)
        }
        // Servers older than the places list: no row, not an error.
        if (response.status == HttpStatusCode.NotFound) return emptyList()
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Places fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listPeople(
        search: String?,
        includeHidden: Boolean,
        limit: Int?,
        offset: Int?,
        sort: String?,
        sortDir: String?,
        unnamedFirst: Boolean
    ): PeoplePage {
        val response: HttpResponse = client.get("$baseUrl/api/people") {
            if (!search.isNullOrBlank()) parameter("search", search)
            if (includeHidden) parameter("includeHidden", true)
            if (sort != null) parameter("sort", sort)
            if (sortDir != null) parameter("sortDir", sortDir)
            if (unnamedFirst) parameter("unnamedFirst", true)
            if (limit != null) parameter("limit", limit)
            if (offset != null) parameter("offset", offset)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("People fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getPerson(personId: String): Person {
        val response: HttpResponse = client.get("$baseUrl/api/people/$personId")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Person fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun renamePerson(personId: String, name: String?) {
        val response: HttpResponse = client.patch("$baseUrl/api/people/$personId") {
            contentType(ContentType.Application.Json)
            setBody(RenamePersonBody(name = name?.trim()?.takeIf { it.isNotEmpty() }))
        }
        ensurePersonSuccess(response, "Rename person failed")
    }

    override suspend fun hidePerson(personId: String) {
        val response: HttpResponse = client.post("$baseUrl/api/people/$personId/hide")
        ensurePersonSuccess(response, "Hide person failed")
    }

    override suspend fun unhidePerson(personId: String) {
        val response: HttpResponse = client.post("$baseUrl/api/people/$personId/unhide")
        ensurePersonSuccess(response, "Unhide person failed")
    }

    override suspend fun getPersonAssets(
        personId: String,
        limit: Int?,
        offset: Int?
    ): PersonAssetsPage {
        val response: HttpResponse = client.get("$baseUrl/api/search/people/$personId/assets") {
            if (limit != null) parameter("limit", limit)
            if (offset != null) parameter("offset", offset)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Person assets fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listPersonSuggestions(
        personId: String,
        limit: Int?,
        offset: Int?
    ): PersonSuggestionsPage {
        val response: HttpResponse = client.get("$baseUrl/api/people/$personId/suggestions") {
            if (limit != null) parameter("limit", limit)
            if (offset != null) parameter("offset", offset)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Suggestions fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listFaceSuggestions(limit: Int?, offset: Int?): PersonSuggestionsPage {
        val response: HttpResponse = client.get("$baseUrl/api/people/suggestions") {
            if (limit != null) parameter("limit", limit)
            if (offset != null) parameter("offset", offset)
        }
        // An older server has no queue: "suggestions" isn't a person id there.
        if (response.status == HttpStatusCode.NotFound || response.status == HttpStatusCode.MethodNotAllowed) {
            return PersonSuggestionsPage()
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Suggestions fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun acceptAllPersonSuggestions(personId: String): BulkSuggestionResult {
        val response: HttpResponse =
            client.post("$baseUrl/api/people/$personId/suggestions/accept-all")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Accept-all failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun dismissAllPersonSuggestions(personId: String): BulkSuggestionResult {
        val response: HttpResponse =
            client.post("$baseUrl/api/people/$personId/suggestions/dismiss-all")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Dismiss-all failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun acceptFaceSuggestion(faceId: String): AssignFaceResponse {
        val response: HttpResponse =
            client.post("$baseUrl/api/faces/$faceId/accept-suggestion")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Accept face suggestion failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun dismissFaceSuggestion(faceId: String) {
        val response: HttpResponse =
            client.post("$baseUrl/api/faces/$faceId/dismiss-suggestion")
        ensurePersonSuccess(response, "Dismiss face suggestion failed")
    }

    override suspend fun assignFace(
        faceId: String,
        personId: String?,
        newPersonName: String?
    ): AssignFaceResponse {
        val response: HttpResponse = client.post("$baseUrl/api/faces/$faceId/assign") {
            contentType(ContentType.Application.Json)
            setBody(AssignFaceBody(personId = personId, newPersonName = newPersonName))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Assign face failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun rejectFace(faceId: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/faces/$faceId")
        ensurePersonSuccess(response, "Reject face failed")
    }

    override suspend fun unassignFace(faceId: String) {
        val response: HttpResponse = client.post("$baseUrl/api/faces/$faceId/unassign")
        ensurePersonSuccess(response, "Unassign face failed")
    }

    override suspend fun mergePeople(targetPersonId: String, sourcePersonId: String) {
        val response: HttpResponse =
            client.post("$baseUrl/api/people/$targetPersonId/merge/$sourcePersonId")
        ensurePersonSuccess(response, "Merge people failed")
    }

    override suspend fun reclusterPeople(): ReclusterResponse {
        val response: HttpResponse = client.post("$baseUrl/api/people/recluster")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Recluster failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAssetText(assetId: String): List<com.photonne.app.data.models.RecognizedTextLine> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/text")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset text fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAssetObjects(assetId: String): List<com.photonne.app.data.models.DetectedObject> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/objects")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset objects fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAssetScenes(assetId: String): List<com.photonne.app.data.models.ClassifiedScene> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/scenes")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset scenes fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAssetFaces(assetId: String): List<Face> {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/faces")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset faces fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun listPersonFaces(
        personId: String,
        limit: Int?,
        offset: Int?
    ): PersonFacesPage {
        val response: HttpResponse = client.get("$baseUrl/api/people/$personId/faces") {
            if (limit != null) parameter("limit", limit)
            if (offset != null) parameter("offset", offset)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Person faces fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun setPersonCoverFace(personId: String, faceId: String) {
        val response: HttpResponse =
            client.post("$baseUrl/api/people/$personId/cover/$faceId")
        ensurePersonSuccess(response, "Set cover failed")
    }

    override suspend fun unlinkAssetFromPerson(
        personId: String,
        assetId: String
    ): UnlinkAssetResponse {
        val response: HttpResponse =
            client.post("$baseUrl/api/people/$personId/assets/$assetId/unlink")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Unlink failed (${response.status.value})")
        }
        return response.body()
    }

    private suspend fun ensurePersonSuccess(response: HttpResponse, message: String) {
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("$message (${response.status.value})")
        }
    }

    override suspend fun getCurrentUser(): UserDto {
        val response: HttpResponse = client.get("$baseUrl/api/users/me")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Fetching user failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun updateProfile(
        request: com.photonne.app.data.models.UpdateProfileRequest
    ): UserDto {
        val response: HttpResponse = client.put("$baseUrl/api/users/me") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK) {
            // 400 carries `{ "error": "..." }` (UsersEndpoint.cs:381,388); surface that text
            throw response.apiException("Profile update failed")
        }
        return response.body()
    }

    override suspend fun changePassword(
        request: com.photonne.app.data.models.ChangePasswordRequest
    ): com.photonne.app.data.models.ChangePasswordResponse {
        val response: HttpResponse = client.post("$baseUrl/api/users/me/change-password") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Password change failed")
        }
        return response.body()
    }

    override suspend fun deleteMyAccount(
        request: com.photonne.app.data.models.DeleteAccountRequest
    ) {
        val response: HttpResponse = client.post("$baseUrl/api/users/me/delete-account") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.NoContent) {
            throw response.apiException("Account deletion failed")
        }
    }

    override suspend fun previewMyRename(
        newUsername: String
    ): com.photonne.app.data.models.RenamePreviewDto {
        val response: HttpResponse = client.get("$baseUrl/api/users/me/rename-preview") {
            parameter("newUsername", newUsername)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Rename preview failed")
        }
        return response.body()
    }

    override suspend fun getStorageInfo(): com.photonne.app.data.models.StorageInfoDto {
        val response: HttpResponse = client.get("$baseUrl/api/users/me/storage")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Storage info fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun adminListUsers(): List<UserDto> {
        val response: HttpResponse = client.get("$baseUrl/api/users")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing users failed")
        }
        return response.body()
    }

    override suspend fun adminGetUser(id: String): UserDto {
        val response: HttpResponse = client.get("$baseUrl/api/users/$id")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Fetching user failed")
        }
        return response.body()
    }

    override suspend fun adminCreateUser(
        request: com.photonne.app.data.models.CreateUserRequest
    ): UserDto {
        val response: HttpResponse = client.post("$baseUrl/api/users") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.Created) {
            throw response.apiException("Creating user failed")
        }
        return response.body()
    }

    override suspend fun adminUpdateUser(
        id: String,
        request: com.photonne.app.data.models.UpdateUserRequest
    ): UserDto {
        val response: HttpResponse = client.put("$baseUrl/api/users/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Updating user failed")
        }
        return response.body()
    }

    override suspend fun adminDeleteUser(id: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/users/$id")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Deleting user failed")
        }
    }

    override suspend fun adminResetUserPassword(
        id: String,
        request: com.photonne.app.data.models.AdminResetPasswordRequest
    ): com.photonne.app.data.models.AdminResetPasswordResponse {
        val response: HttpResponse = client.post("$baseUrl/api/users/$id/reset-password") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Resetting password failed")
        }
        return response.body()
    }

    override suspend fun adminPromoteToPrimary(id: String) {
        val response: HttpResponse = client.post("$baseUrl/api/users/$id/promote-to-primary")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Promoting user to primary admin failed")
        }
    }

    override suspend fun adminGetStats(): com.photonne.app.data.models.AdminStatsResponse {
        val response: HttpResponse = client.get("$baseUrl/api/admin/stats")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Fetching stats failed")
        }
        return response.body()
    }

    override suspend fun adminGetVersion(
        refresh: Boolean
    ): com.photonne.app.data.models.VersionInfoResponse {
        val response: HttpResponse = client.get("$baseUrl/api/admin/version") {
            if (refresh) parameter("refresh", true)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Fetching version failed")
        }
        return response.body()
    }

    override suspend fun adminGetTrashStats(): com.photonne.app.data.models.TrashStatsResponse {
        val response: HttpResponse = client.get("$baseUrl/api/admin/trash/stats")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Fetching trash stats failed")
        }
        return response.body()
    }

    override suspend fun adminCleanupExpiredTrash():
        com.photonne.app.data.models.TrashCleanupResult {
        val response: HttpResponse = client.post("$baseUrl/api/admin/trash/cleanup-expired")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Trash cleanup failed")
        }
        return response.body()
    }

    override suspend fun adminGetSetting(key: String): com.photonne.app.data.models.SettingDto {
        val response: HttpResponse = client.get("$baseUrl/api/settings") {
            parameter("key", key)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Fetching setting $key failed")
        }
        return response.body()
    }

    override suspend fun adminSaveSetting(
        key: String,
        value: String
    ): com.photonne.app.data.models.SaveSettingResponse {
        val response: HttpResponse = client.post("$baseUrl/api/settings") {
            contentType(ContentType.Application.Json)
            setBody(com.photonne.app.data.models.SaveSettingRequest(key = key, value = value))
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Saving setting $key failed")
        }
        return response.body()
    }

    override suspend fun adminListLibraries():
        List<com.photonne.app.data.models.ExternalLibraryDto> {
        val response: HttpResponse = client.get("$baseUrl/api/libraries")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing libraries failed")
        }
        return response.body()
    }

    override suspend fun adminCreateLibrary(
        request: com.photonne.app.data.models.CreateLibraryRequest
    ): com.photonne.app.data.models.ExternalLibraryDto {
        val response: HttpResponse = client.post("$baseUrl/api/libraries") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK && response.status != HttpStatusCode.Created) {
            throw response.apiException("Creating library failed")
        }
        return response.body()
    }

    override suspend fun adminUpdateLibrary(
        id: String,
        request: com.photonne.app.data.models.UpdateLibraryRequest
    ): com.photonne.app.data.models.ExternalLibraryDto {
        val response: HttpResponse = client.put("$baseUrl/api/libraries/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        // Server returns 204 NoContent; client must re-fetch to get latest dto. Use GET.
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Updating library failed")
        }
        val refreshed: HttpResponse = client.get("$baseUrl/api/libraries/$id")
        if (refreshed.status != HttpStatusCode.OK) {
            throw refreshed.apiException("Library fetch after update failed")
        }
        return refreshed.body()
    }

    override suspend fun adminDeleteLibrary(id: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/libraries/$id")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Deleting library failed")
        }
    }

    override suspend fun adminScanLibrary(
        id: String
    ): Flow<com.photonne.app.data.models.LibraryScanProgress> =
        streamJsonObjects("$baseUrl/api/libraries/$id/scan/stream")

    override suspend fun adminListLibraryPermissions(
        id: String
    ): List<com.photonne.app.data.models.LibraryPermissionDto> {
        val response: HttpResponse = client.get("$baseUrl/api/libraries/$id/permissions")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Listing permissions failed")
        }
        return response.body()
    }

    override suspend fun adminSetLibraryPermission(
        id: String,
        userId: String,
        canRead: Boolean
    ): com.photonne.app.data.models.LibraryPermissionDto {
        val response: HttpResponse = client.post("$baseUrl/api/libraries/$id/permissions") {
            contentType(ContentType.Application.Json)
            setBody(
                com.photonne.app.data.models.SetLibraryPermissionRequest(
                    userId = userId,
                    canRead = canRead
                )
            )
        }
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.Created
        ) {
            throw response.apiException("Granting permission failed")
        }
        return response.body()
    }

    override suspend fun adminRemoveLibraryPermission(id: String, userId: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/libraries/$id/permissions/$userId")
        if (response.status != HttpStatusCode.OK &&
            response.status != HttpStatusCode.NoContent
        ) {
            throw response.apiException("Removing permission failed")
        }
    }

    override suspend fun adminBackfill(
        kind: String,
        request: com.photonne.app.data.models.BackfillRequest
    ): com.photonne.app.data.models.BackfillResponse {
        val response: HttpResponse = client.post(
            "$baseUrl/api/admin/maintenance/$kind/backfill"
        ) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Backfill $kind failed")
        }
        return response.body()
    }

    override suspend fun adminPendingCount(
        kind: String
    ): com.photonne.app.data.models.PendingCountResponse {
        val response: HttpResponse = client.get(
            "$baseUrl/api/admin/maintenance/$kind/pending-count"
        )
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Pending count $kind failed")
        }
        return response.body()
    }

    override suspend fun adminEnrichmentQueueSummary():
        com.photonne.app.data.models.EnrichmentQueueSummaryResponse {
        val response: HttpResponse = client.get(
            "$baseUrl/api/admin/enrichment/queue-summary"
        )
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Enrichment queue summary failed")
        }
        return response.body()
    }

    override suspend fun adminMlPendingTotal():
        com.photonne.app.data.models.MlPendingTotalResponse {
        val response: HttpResponse = client.get(
            "$baseUrl/api/admin/maintenance/ml-pending-total"
        )
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("ML pending total failed")
        }
        return response.body()
    }

    override suspend fun adminCancelMlQueue(
        kind: String
    ): com.photonne.app.data.models.CancelQueueResponse {
        val response: HttpResponse = client.delete(
            "$baseUrl/api/admin/maintenance/$kind/queue"
        )
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Cancel ML queue $kind failed")
        }
        return response.body()
    }

    override suspend fun adminRunFaceClustering():
        com.photonne.app.data.models.GlobalReclusterResponse {
        val response: HttpResponse =
            client.post("$baseUrl/api/admin/maintenance/face-clustering/run")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Face clustering failed")
        }
        return response.body()
    }

    override suspend fun adminMaintenanceTask(
        kind: String
    ): com.photonne.app.data.models.MaintenanceTaskResult {
        val response: HttpResponse = client.post("$baseUrl/api/admin/maintenance/$kind")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Maintenance task $kind failed")
        }
        return response.body()
    }

    override suspend fun adminIndexStream():
        Flow<com.photonne.app.data.models.IndexStreamEvent> =
        streamJsonObjects("$baseUrl/api/assets/index/stream")

    override suspend fun adminThumbnailsStream(
        regenerate: Boolean
    ): Flow<com.photonne.app.data.models.ThumbnailStreamEvent> = channelFlow {
        client.prepareGet("$baseUrl/api/assets/thumbnails/stream") {
            disableStreamTimeouts()
            parameter("regenerate", regenerate)
        }.execute { response ->
            ensureStreamSuccess(response, "Thumbnails stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching {
                    streamJson.decodeFromString(
                        com.photonne.app.data.models.ThumbnailStreamEvent.serializer(),
                        json
                    )
                }.getOrNull()?.let { send(it) }
            }
        }
    }

    override suspend fun adminMetadataStream(
        overwrite: Boolean
    ): Flow<com.photonne.app.data.models.MetadataStreamEvent> = channelFlow {
        client.prepareGet("$baseUrl/api/assets/metadata/stream") {
            disableStreamTimeouts()
            parameter("overwrite", overwrite)
        }.execute { response ->
            ensureStreamSuccess(response, "Metadata stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching {
                    streamJson.decodeFromString(
                        com.photonne.app.data.models.MetadataStreamEvent.serializer(),
                        json
                    )
                }.getOrNull()?.let { send(it) }
            }
        }
    }

    override suspend fun adminDateRestoreStream(
        fromFile: Boolean,
        inferFromPath: Boolean,
        useFileDate: Boolean,
        writeToFile: Boolean,
        dryRun: Boolean
    ): Flow<com.photonne.app.data.models.MetadataStreamEvent> = channelFlow {
        client.prepareGet("$baseUrl/api/assets/dates/restore/stream") {
            disableStreamTimeouts()
            parameter("fromFile", fromFile)
            parameter("inferFromPath", inferFromPath)
            parameter("useFileDate", useFileDate)
            parameter("writeToFile", writeToFile)
            parameter("dryRun", dryRun)
        }.execute { response ->
            ensureStreamSuccess(response, "Date restore stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching {
                    streamJson.decodeFromString(
                        com.photonne.app.data.models.MetadataStreamEvent.serializer(),
                        json
                    )
                }.getOrNull()?.let { send(it) }
            }
        }
    }

    override suspend fun listBackgroundTasks():
        List<com.photonne.app.data.models.BackgroundTaskDto> {
        val response: HttpResponse = client.get("$baseUrl/api/tasks")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Background tasks fetch failed")
        }
        return response.body()
    }

    override suspend fun cancelBackgroundTask(id: String) {
        val response: HttpResponse = client.delete("$baseUrl/api/tasks/$id")
        // 204 NoContent on success; 404 if task already gone (race with finish
        // + 1h cleanup) and 400 `task_already_finished` if it ended between the
        // last poll and the tap — all three leave it not running, so treat the
        // last two as a no-op rather than surfacing an error.
        if (response.status == HttpStatusCode.NoContent ||
            response.status == HttpStatusCode.NotFound
        ) return
        val error = response.apiException("Cancel task failed")
        if (response.status == HttpStatusCode.BadRequest &&
            error.serverCode == "task_already_finished"
        ) return
        throw error
    }

    override suspend fun resumeIndexTaskStream(
        id: String
    ): Flow<com.photonne.app.data.models.IndexStreamEvent> =
        streamJsonObjects("$baseUrl/api/tasks/$id/stream")

    override suspend fun resumeThumbnailsTaskStream(
        id: String
    ): Flow<com.photonne.app.data.models.ThumbnailStreamEvent> =
        streamJsonObjects("$baseUrl/api/tasks/$id/stream")

    override suspend fun resumeMetadataTaskStream(
        id: String
    ): Flow<com.photonne.app.data.models.MetadataStreamEvent> =
        streamJsonObjects("$baseUrl/api/tasks/$id/stream")

    override suspend fun resumeDateRestoreTaskStream(
        id: String
    ): Flow<com.photonne.app.data.models.MetadataStreamEvent> =
        streamJsonObjects("$baseUrl/api/tasks/$id/stream")

    override suspend fun resumeLibraryScanTaskStream(
        id: String
    ): Flow<com.photonne.app.data.models.LibraryScanProgress> =
        streamJsonObjects("$baseUrl/api/tasks/$id/stream")

    override suspend fun adminDuplicatesStream(
        cleanup: Boolean,
        physical: Boolean
    ): Flow<com.photonne.app.data.models.DuplicatesStreamEvent> = channelFlow {
        client.prepareGet("$baseUrl/api/assets/duplicates/stream") {
            disableStreamTimeouts()
            parameter("cleanup", cleanup)
            parameter("physical", physical)
        }.execute { response ->
            ensureStreamSuccess(response, "Duplicates stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching {
                    streamJson.decodeFromString(
                        com.photonne.app.data.models.DuplicatesStreamEvent.serializer(),
                        json
                    )
                }.getOrNull()?.let { send(it) }
            }
        }
    }

    override suspend fun adminMaintenanceStream(
        kind: String,
        dryRun: Boolean
    ): Flow<com.photonne.app.data.models.MaintenanceStreamEvent> = channelFlow {
        client.prepareGet("$baseUrl/api/admin/maintenance/$kind/stream") {
            disableStreamTimeouts()
            parameter("dryRun", dryRun)
        }.execute { response ->
            ensureStreamSuccess(response, "Maintenance stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching {
                    streamJson.decodeFromString(
                        com.photonne.app.data.models.MaintenanceStreamEvent.serializer(),
                        json
                    )
                }.getOrNull()?.let { send(it) }
            }
        }
    }

    override suspend fun adminFaceClusteringStream():
        Flow<com.photonne.app.data.models.MaintenanceStreamEvent> = channelFlow {
        client.prepareGet("$baseUrl/api/admin/maintenance/face-clustering/stream") {
            disableStreamTimeouts()
        }.execute { response ->
            ensureStreamSuccess(response, "Face clustering stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching {
                    streamJson.decodeFromString(
                        com.photonne.app.data.models.MaintenanceStreamEvent.serializer(),
                        json
                    )
                }.getOrNull()?.let { send(it) }
            }
        }
    }

    override suspend fun resumeMaintenanceTaskStream(
        id: String
    ): Flow<com.photonne.app.data.models.MaintenanceStreamEvent> =
        streamJsonObjects("$baseUrl/api/tasks/$id/stream")

    override suspend fun <T> adminDownloadBackup(
        level: String,
        consume: suspend (DownloadHead, ByteReadChannel) -> T
    ): T = client.prepareGet("$baseUrl/api/admin/database/backup") {
        // The server builds the whole document before sending a byte; on a
        // big library (Full includes the ML data) that took longer than the
        // default 30 s socket timeout, the download failed and the
        // disconnect cancelled the export.
        disableStreamTimeouts()
        parameter("level", level)
    }.execute { response ->
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Backup download failed")
        }
        // Streamed, not read into a ByteArray: a Full backup of a big
        // library is hundreds of MB, enough to run a phone out of memory.
        consume(
            response.downloadHead(
                fallbackName = "photonne_backup.json",
                fallbackMimeType = "application/json"
            ),
            response.bodyAsChannel()
        )
    }

    override suspend fun adminRestoreBackup(
        fileName: String,
        bytes: ByteArray
    ): com.photonne.app.data.models.BackupRestoreResponse {
        val response: HttpResponse = client.post("$baseUrl/api/admin/database/restore") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append(
                            key = "file",
                            value = bytes,
                            headers = Headers.build {
                                append(HttpHeaders.ContentType, "application/json")
                                append(
                                    HttpHeaders.ContentDisposition,
                                    "filename=\"${fileName.replace("\"", "")}\""
                                )
                            }
                        )
                    }
                )
            )
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Backup restore failed")
        }
        return response.body()
    }

    override fun serverEvents(): Flow<String> = channelFlow {
        client.prepareGet("$baseUrl/api/events") { disableStreamTimeouts() }.execute { response ->
            ensureStreamSuccess(response, "Events stream failed")
            val channel = response.bodyAsChannel()
            val parser = com.photonne.app.data.realtime.SseParser()
            val chunk = ByteArray(1024)
            while (true) {
                val read = channel.readAvailable(chunk, 0, chunk.size)
                if (read == -1) break
                if (read > 0) parser.push(chunk, read).forEach { send(it) }
            }
        }
    }

    /** Shared streaming helper for the progress endpoints: reads NDJSON
     *  and `IAsyncEnumerable<T>` JSON arrays alike (see [JsonObjectSplitter]).
     *
     *  The streams are channelFlows, not flows: Ktor may run the
     *  `execute { }` block in another coroutine context (it does on
     *  Kotlin/Native), and a plain `flow { }` refuses to emit from there
     *  ("Flow invariant is violated"), which failed every stream on iOS. */
    private inline fun <reified T> streamJsonObjects(url: String): Flow<T> = channelFlow {
        client.prepareGet(url) { disableStreamTimeouts() }.execute { response ->
            ensureStreamSuccess(response, "Stream failed")
            response.bodyAsChannel().forEachJsonObject { json ->
                runCatching { streamJson.decodeFromString<T>(json) }
                    .getOrNull()
                    ?.let { send(it) }
            }
        }
    }

    /**
     * Disable per-request socket / total-request timeouts for endpoints
     * that hold a long-lived NDJSON connection open. The Darwin engine
     * defaults to ~60 s `timeoutIntervalForRequest`, which would tear
     * down the stream any time the server goes that long between pushes
     * (normal during the file-scanning phase of a large indexing run).
     */
    private fun HttpRequestBuilder.disableStreamTimeouts() {
        timeout {
            requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
            socketTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
        }
    }

    /**
     * Idle (socket) timeout for the backup data path. A WiFi↔cellular switch
     * mid-transfer leaves the socket half-open; without this the streaming
     * upload's `writeFully` parks forever and the backup wedges until the app
     * is killed. Bounding the gap-between-packets turns that hang into a
     * retryable NetworkError that [DeviceBackupRepository.upload] re-attempts
     * on the live network.
     *
     * Only the socket (idle) timeout is set — NOT requestTimeout — because a
     * large video on a slow uplink legitimately takes minutes; we only want to
     * fail when bytes actually stop flowing, not because the whole transfer is
     * slow. The value is generous enough to ride out the server finalizing an
     * upload (hash + dedup + write) before it streams the JSON response back.
     */
    private fun HttpRequestBuilder.backupIdleTimeout() {
        timeout {
            socketTimeoutMillis = PhotonneApi.BACKUP_SOCKET_TIMEOUT_MS
        }
    }

    private suspend fun ensureStreamSuccess(response: HttpResponse, message: String) {
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("$message (${response.status.value})")
        }
    }

    override suspend fun utilitiesDuplicates():
        List<com.photonne.app.data.models.UserDuplicateGroup> {
        val response: HttpResponse = client.get("$baseUrl/api/utilities/duplicates") {
            // Groups the checksums of the whole visible library server-side —
            // same safety net as getTimeline() for large cold-cache runs.
            timeout {
                requestTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                socketTimeoutMillis = PhotonneApi.TIMELINE_REQUEST_TIMEOUT_MS
                connectTimeoutMillis = PhotonneApi.TIMELINE_CONNECT_TIMEOUT_MS
            }
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Duplicates fetch failed")
        }
        return response.body()
    }

    override suspend fun utilitiesLargeFiles(
        count: Int
    ): List<com.photonne.app.data.models.TimelineItem> {
        val response: HttpResponse = client.get("$baseUrl/api/utilities/large-files") {
            parameter("count", count)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Large files fetch failed")
        }
        return response.body()
    }

    override suspend fun utilitiesFolderTree():
        List<com.photonne.app.data.models.FolderTreeNode> {
        val response: HttpResponse = client.get("$baseUrl/api/utilities/folders/tree")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Folder tree fetch failed")
        }
        return response.body()
    }

    override suspend fun utilitiesSummary(): com.photonne.app.data.models.UtilitiesSummary {
        val response: HttpResponse = client.get("$baseUrl/api/utilities/summary")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Utilities summary fetch failed")
        }
        return response.body()
    }

    override suspend fun getNotifications(
        page: Int,
        pageSize: Int,
        unreadOnly: Boolean
    ): com.photonne.app.data.models.NotificationsPage {
        val response: HttpResponse = client.get("$baseUrl/api/notifications") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("unreadOnly", unreadOnly)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Notifications fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getUnreadNotificationCount(): Int {
        val response: HttpResponse = client.get("$baseUrl/api/notifications/unread-count")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Unread count fetch failed (${response.status.value})")
        }
        return response.body<com.photonne.app.data.models.UnreadNotificationCount>().count
    }

    override suspend fun markNotificationRead(id: String) {
        val response: HttpResponse = client.patch("$baseUrl/api/notifications/$id/read")
        if (response.status != HttpStatusCode.NoContent &&
            response.status != HttpStatusCode.OK
        ) {
            throw response.apiException("Mark notification read failed (${response.status.value})")
        }
    }

    override suspend fun markAllNotificationsRead() {
        val response: HttpResponse = client.patch("$baseUrl/api/notifications/read-all")
        if (response.status != HttpStatusCode.NoContent &&
            response.status != HttpStatusCode.OK
        ) {
            throw response.apiException("Mark all read failed (${response.status.value})")
        }
    }

    override suspend fun listPendingEnrichment(
        cursor: Instant?,
        pageSize: Int
    ): PendingEnrichmentPage {
        val response: HttpResponse = client.get("$baseUrl/api/assets/enrichment/pending") {
            parameter("pageSize", pageSize)
            if (cursor != null) parameter("cursor", cursor.toString())
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Pending enrichment fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun getAssetEnrichment(assetId: String): AssetEnrichmentResponse {
        val response: HttpResponse = client.get("$baseUrl/api/assets/$assetId/enrichment")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Asset enrichment fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun retryEnrichmentTask(
        assetId: String,
        taskType: String
    ): RetryTaskResponse {
        val response: HttpResponse = client.post("$baseUrl/api/assets/$assetId/enrichment/retry") {
            parameter("taskType", taskType)
        }
        if (response.status != HttpStatusCode.OK) {
            // The server refuses a disabled model with `{"error": "…"}`; its
            // words are the ones the sheet shows.
            throw response.apiException("Retry enrichment task failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun retryAllEnrichmentTasks(assetId: String): RetryAllTasksResponse {
        val response: HttpResponse = client.post("$baseUrl/api/assets/$assetId/enrichment/retry-all")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Retry all enrichment tasks failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun retryMyFailedEnrichment(): RetryMyFailedResponse? {
        val response: HttpResponse = client.post("$baseUrl/api/assets/enrichment/retry-failed")
        if (response.status == HttpStatusCode.NotFound ||
            response.status == HttpStatusCode.MethodNotAllowed
        ) return null
        response.ensureSuccess { "Retry failed enrichment failed ($it)" }
        return response.body()
    }

    override suspend fun adminEnrichmentFailures(
        type: String?,
        kind: String?,
        cursor: String?,
        pageSize: Int
    ): AdminEnrichmentFailuresPage {
        val response: HttpResponse = client.get("$baseUrl/api/admin/enrichment/failures") {
            parameter("pageSize", pageSize)
            if (type != null) parameter("type", type)
            if (kind != null) parameter("kind", kind)
            if (cursor != null) parameter("cursor", cursor)
        }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Enrichment failures fetch failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun adminRetryEnrichmentFailure(taskId: String): AdminEnrichmentTaskActionResponse {
        val response: HttpResponse =
            client.post("$baseUrl/api/admin/enrichment/failures/$taskId/retry")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Retry enrichment failure failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun adminRetryAllEnrichmentFailures(
        type: String?,
        kind: String?
    ): AdminRetryAllFailuresResponse {
        val response: HttpResponse =
            client.post("$baseUrl/api/admin/enrichment/failures/retry-all") {
                if (type != null) parameter("type", type)
                if (kind != null) parameter("kind", kind)
            }
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Retry all enrichment failures failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun adminSuppressEnrichmentFailure(taskId: String): AdminEnrichmentTaskActionResponse {
        val response: HttpResponse =
            client.post("$baseUrl/api/admin/enrichment/failures/$taskId/suppress")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Suppress enrichment failure failed (${response.status.value})")
        }
        return response.body()
    }

    override suspend fun adminIndexingCoverage(): AdminIndexingCoverageResponse {
        val response: HttpResponse = client.get("$baseUrl/api/admin/indexing-coverage")
        if (response.status != HttpStatusCode.OK) {
            throw response.apiException("Indexing coverage fetch failed (${response.status.value})")
        }
        return response.body()
    }

    private companion object {
        /** Lenient JSON for streaming events so unknown fields (added on
         *  newer servers) don't cause the whole stream to die. */
        val streamJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        /** Chunk size for pumping an upload source into the multipart
         *  channel — small enough to keep memory flat, big enough to not
         *  bottleneck disk reads. */
        const val UPLOAD_COPY_CHUNK = 64 * 1024
    }
}

class PhotonneApiException(
    val status: Int,
    message: String,
    val method: String? = null,
    val url: String? = null,
    val responseBody: String? = null,
    /**
     * Texto que el servidor puso en el cuerpo (`{ "error": … }` o el `detail`
     * de un ProblemDetails), ya filtrado para que sea legible: nunca JSON
     * crudo, trazas ni mensajes técnicos de Ktor. `null` si no vino ninguno;
     * entonces la UI usa su texto genérico.
     */
    val serverMessage: String? = null,
) : RuntimeException(message)

/**
 * Construye un [PhotonneApiException] a partir de una respuesta no 2xx:
 * guarda método, URL y cuerpo truncado para los detalles técnicos y extrae
 * el mensaje del servidor. El `message` de la excepción es ese texto si lo
 * hay (como hacían las llamadas que ya lo leían) o [fallback] si no.
 */
internal suspend fun HttpResponse.apiException(fallback: String): PhotonneApiException {
    val body = runCatching { bodyAsText().take(2048) }.getOrNull()
    val serverMessage = extractServerMessage(body)
    return PhotonneApiException(
        status = status.value,
        message = serverMessage ?: fallback,
        method = request.method.value,
        url = request.url.toString(),
        responseBody = body,
        serverMessage = serverMessage,
    )
}

/**
 * Lanza un [PhotonneApiException] enriquecido (method, url, body truncado)
 * si la respuesta no es 2xx. Reemplazo recomendado para los antiguos
 * `if (response.status != HttpStatusCode.OK) throw PhotonneApiException(...)`.
 */
internal suspend inline fun HttpResponse.ensureSuccess(
    messageBuilder: (Int) -> String,
) {
    val code = status.value
    if (code in 200..299) return
    throw apiException(messageBuilder(code))
}

/**
 * Saca `error` (forma `{ "error": "…" }` de casi todos los endpoints) o
 * `detail` (ProblemDetails) del cuerpo JSON. Solo acepta texto que se pueda
 * enseñar tal cual: una línea corta, sin aspecto de JSON/HTML ni de traza.
 */
internal fun extractServerMessage(body: String?): String? {
    if (body.isNullOrBlank()) return null
    val obj = runCatching { photonneJson.parseToJsonElement(body) as? JsonObject }.getOrNull()
        ?: return null
    val raw = listOf("error", "detail")
        .firstNotNullOfOrNull { key -> (obj[key] as? JsonPrimitive)?.takeIf { it.isString }?.content }
        ?.trim()
        ?: return null
    return raw.takeIf { isReadableServerText(it) }
}

/**
 * Código máquina que el servidor pone junto al mensaje (`ApiError.Code`, p. ej.
 * `semantic_search_unavailable`), para que el cliente reaccione a un caso
 * concreto sin depender del texto. `null` si el cuerpo no trae ninguno.
 */
val PhotonneApiException.serverCode: String?
    get() = extractServerCode(responseBody)

internal fun extractServerCode(body: String?): String? {
    if (body.isNullOrBlank()) return null
    val obj = runCatching { photonneJson.parseToJsonElement(body) as? JsonObject }.getOrNull()
        ?: return null
    return (obj["code"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
}

private fun isReadableServerText(text: String): Boolean {
    if (text.isBlank() || text.length > 300) return false
    if ('\n' in text) return false
    val first = text.first()
    if (first == '{' || first == '[' || first == '<') return false
    val technical = listOf("Exception", "   at ", "Stack trace", "Npgsql", "System.")
    return technical.none { it in text }
}
