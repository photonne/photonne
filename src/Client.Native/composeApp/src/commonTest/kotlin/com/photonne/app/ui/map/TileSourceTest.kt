package com.photonne.app.ui.map

import kotlin.test.Test
import kotlin.test.assertEquals

class TileSourceTest {
    @Test
    fun `below density 2 the tile of the same zoom is fetched`() {
        assertEquals(TileSource(fetchZoom = 12, worldPx = 256, retina = false), tileSource(12, 1f))
        assertEquals(TileSource(fetchZoom = 12, worldPx = 256, retina = false), tileSource(12, 1.5f))
    }

    @Test
    fun `from density 2 the 2x tile of the zoom before is fetched`() {
        assertEquals(TileSource(fetchZoom = 11, worldPx = 512, retina = true), tileSource(12, 2f))
        assertEquals(TileSource(fetchZoom = 11, worldPx = 512, retina = true), tileSource(12, 3.5f))
        // There is no zoom before 0.
        assertEquals(TileSource(fetchZoom = 0, worldPx = 256, retina = false), tileSource(0, 3f))
    }

    @Test
    fun `the 2x tile covers the same ground as the 2x2 tiles it replaces`() {
        val zoom = 14
        val source = tileSource(zoom, 3f)
        val tileX = 8_300
        val tileY = 6_100
        // Its corners, in world px of [zoom] as the layer places it…
        val left = tileX.toDouble() * source.worldPx
        val top = tileY.toDouble() * source.worldPx
        // …are the same place as that tile's corners at the zoom it's fetched from.
        assertEquals(worldXToLon(tileX.toDouble() * TILE_SIZE_PX, source.fetchZoom), worldXToLon(left, zoom), 1e-9)
        assertEquals(worldYToLat(tileY.toDouble() * TILE_SIZE_PX, source.fetchZoom), worldYToLat(top, zoom), 1e-9)
    }

    @Test
    fun `the url asks for the 2x tile and keeps the key`() {
        val template = cartoTileTemplate(darkTiles = true, tileApiKey = "k")
        assertEquals(
            "https://b.basemaps.cartocdn.com/dark_all/11/3/4@2x.png?key=k",
            tileUrl(template, tileSource(12, 3f), 3, 4, 'b')
        )
        assertEquals(
            "https://b.basemaps.cartocdn.com/dark_all/12/3/4.png?key=k",
            tileUrl(template, tileSource(12, 1f), 3, 4, 'b')
        )
    }
}
