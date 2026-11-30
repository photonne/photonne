package com.photonne.app.ui.map

import com.photonne.app.data.models.MapPoint
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapPointVideoTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun a_video_point_reaches_the_grid_cell_as_a_video() {
        val point = json.decodeFromString<MapPoint>(
            """{"id":"v","latitude":41.4,"longitude":2.2,"hasThumbnail":true,"date":"2026-01-01T00:00:00Z","isVideo":true,"aspectRatio":1.78}"""
        )

        assertTrue(point.toSyntheticItem().isVideo)
    }

    @Test
    fun an_older_server_without_the_flag_leaves_it_a_photo() {
        val point = json.decodeFromString<MapPoint>(
            """{"id":"p","latitude":41.4,"longitude":2.2,"hasThumbnail":true,"date":"2026-01-01T00:00:00Z"}"""
        )

        assertFalse(point.toSyntheticItem().isVideo)
    }
}
