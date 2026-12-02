package com.photonne.app.ui.theme

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowWidthTest {
    @Test
    fun the_rail_replaces_the_bottom_bar_from_medium_up() {
        assertFalse(WindowWidth.Compact.usesNavRail)
        assertTrue(WindowWidth.Medium.usesNavRail)
        assertTrue(WindowWidth.Expanded.usesNavRail)
    }
}
