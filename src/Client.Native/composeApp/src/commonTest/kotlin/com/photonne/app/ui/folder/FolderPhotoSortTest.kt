package com.photonne.app.ui.folder

import com.photonne.app.data.models.TimelineItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class FolderPhotoSortTest {

    private fun item(id: String, taken: String, scanned: String) = TimelineItem(
        id = id,
        fileName = "$id.jpg",
        fullPath = "/f/$id.jpg",
        fileSize = 1,
        fileCreatedAt = Instant.parse(taken),
        fileModifiedAt = Instant.parse(taken),
        extension = ".jpg",
        scannedAt = Instant.parse(scanned),
        type = "IMAGE"
    )

    // As the server sends them: by scan date, newest first.
    private val items = listOf(
        item("old-photo-added-last", "2019-05-01T10:00:00Z", "2026-03-01T00:00:00Z"),
        item("new-photo", "2026-02-10T10:00:00Z", "2026-02-11T00:00:00Z"),
        item("mid-photo", "2023-08-20T10:00:00Z", "2026-01-01T00:00:00Z"),
    )

    @Test
    fun newest_orders_by_when_the_photo_was_taken() {
        assertEquals(
            listOf("new-photo", "mid-photo", "old-photo-added-last"),
            sortFolderPhotos(items, FolderPhotoSort.Newest).map { it.id }
        )
    }

    @Test
    fun oldest_reverses_it() {
        assertEquals(
            listOf("old-photo-added-last", "mid-photo", "new-photo"),
            sortFolderPhotos(items, FolderPhotoSort.Oldest).map { it.id }
        )
    }

    @Test
    fun recently_added_keeps_the_servers_order() {
        assertEquals(items.map { it.id }, sortFolderPhotos(items.reversed(), FolderPhotoSort.RecentlyAdded).map { it.id })
    }

    @Test
    fun only_capture_date_orders_show_months() {
        assertTrue(FolderPhotoSort.Newest.isByCaptureDate)
        assertTrue(FolderPhotoSort.Oldest.isByCaptureDate)
        assertFalse(FolderPhotoSort.RecentlyAdded.isByCaptureDate)
    }
}
