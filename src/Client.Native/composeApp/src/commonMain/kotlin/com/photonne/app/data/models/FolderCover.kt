package com.photonne.app.data.models

/** This folder with [cover] in place, when it is this folder's; itself otherwise. */
internal fun FolderSummary.withCover(cover: FolderCoverResult): FolderSummary =
    if (id != cover.folderId) this
    else copy(firstAssetId = cover.firstAssetId, hasCustomCover = cover.hasCustomCover)
