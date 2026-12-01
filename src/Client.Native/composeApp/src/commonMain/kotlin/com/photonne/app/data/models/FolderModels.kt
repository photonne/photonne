package com.photonne.app.data.models

import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
data class FolderSummary(
    val id: String,
    val path: String,
    val name: String,
    val parentFolderId: String? = null,
    @Serializable(with = FlexibleInstantSerializer::class) val createdAt: Instant,
    val assetCount: Int = 0,
    /** The cover: the photo chosen by hand, else the newest one. */
    val firstAssetId: String? = null,
    /** [firstAssetId] was chosen by hand (server 2.20+; false from an older one). */
    val hasCustomCover: Boolean = false,
    val previewAssetIds: List<String> = emptyList(),
    val isShared: Boolean = false,
    val isOwner: Boolean = true,
    // True when the current user may move/upload assets into this folder. Set by
    // the folder-list/tree endpoints; used to offer only writable folders as
    // move destinations.
    val canWrite: Boolean = true,
    // True when the current user may delete this folder (and trash what's in
    // it). Emitted by every folder response; mirrors CanDeleteFolderAsync.
    val canDelete: Boolean = true,
    val sharedWithCount: Int = 0,
    val externalLibraryId: String? = null,
    // Per-user opt-out: I only administer this shared folder; keep it out of my
    // timeline, memories, people and search (still browsable here).
    val excludedFromDiscovery: Boolean = false,
    // My own pin (personal, like album pins); Colecciones mixes both in "Fijados".
    val isPinned: Boolean = false,
    @Serializable(with = FlexibleInstantSerializer::class) val pinnedAt: Instant? = null,
    // Mi orden en "Fijados" (uno para álbumes y carpetas, el más bajo arriba).
    // Servidores antiguos no lo envían → null, y se ordena por pinnedAt.
    val pinPosition: Int? = null,
    val subFolders: List<FolderSummary> = emptyList()
)

/** A folder's cover after choosing or clearing it. */
@Serializable
data class FolderCoverResult(
    val folderId: String,
    val firstAssetId: String? = null,
    val hasCustomCover: Boolean = false
)
