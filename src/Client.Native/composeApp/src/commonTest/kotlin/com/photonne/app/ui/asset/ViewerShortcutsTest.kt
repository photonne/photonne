package com.photonne.app.ui.asset

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ViewerShortcutsTest {

    @Test
    fun the_culling_keys_map_to_their_actions() {
        assertEquals(ViewerShortcut.Previous, viewerShortcutFor(Key.DirectionLeft))
        assertEquals(ViewerShortcut.Next, viewerShortcutFor(Key.DirectionRight))
        assertEquals(ViewerShortcut.PlayOrNext, viewerShortcutFor(Key.Spacebar))
        assertEquals(ViewerShortcut.Favorite, viewerShortcutFor(Key.F))
        assertEquals(ViewerShortcut.Archive, viewerShortcutFor(Key.A))
        assertEquals(ViewerShortcut.Trash, viewerShortcutFor(Key.Delete))
        assertEquals(ViewerShortcut.Trash, viewerShortcutFor(Key.Backspace))
    }

    @Test
    fun other_keys_are_left_alone() {
        assertNull(viewerShortcutFor(Key.Enter))
        assertNull(viewerShortcutFor(Key.Escape))
        assertNull(viewerShortcutFor(Key.B))
    }
}
