package com.photonne.app.data.api

import com.photonne.app.data.models.AlbumShareLink
import kotlinx.serialization.Serializable

/** One id of a batch that didn't go through, and the server's reason. */
@Serializable
data class BatchFailure(val id: String, val code: String = "")

/** What a batch endpoint did, id by id (server 2.18+). */
@Serializable
data class BatchResult(
    val succeeded: List<String> = emptyList(),
    val failed: List<BatchFailure> = emptyList()
)

/** Photos shared as a link in one request: the album made for them and its link. */
@Serializable
data class ShareAssetsResult(
    val albumId: String,
    val added: Int = 0,
    val skipped: Int = 0,
    val link: AlbumShareLink
)

/** Photos taken out of a person in one request. */
@Serializable
data class UnlinkAssetsResult(val assets: Int = 0, val facesDetached: Int = 0)

@Serializable
internal data class ShareAssetsRequest(
    val name: String,
    val assetIds: List<String>,
    val expiresAt: String? = null,
    val password: String? = null,
    val allowDownload: Boolean = true,
    val maxViews: Int? = null,
    val allowUpload: Boolean = false
)

@Serializable
internal data class AlbumIdsRequest(val albumIds: List<String>)

@Serializable
internal data class DeletedLinksResponse(val deleted: Int = 0)
