package com.photonne.app.ui.theme

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.window.core.layout.WindowSizeClass

/**
 * How wide the window is, in Material's three classes: compact (a phone in
 * portrait, under 600 dp), medium (a tablet in portrait, an open foldable, a
 * phone in landscape, under 840 dp) and expanded (a tablet in landscape, a
 * desktop window). The one place the app asks: a screen that lays itself out
 * differently on a wide window reads [rememberWindowWidth] instead of picking
 * its own breakpoint.
 */
enum class WindowWidth {
    Compact,
    Medium,
    Expanded;

    /** From medium up the navigation leaves the bottom for a rail on the side. */
    val usesNavRail: Boolean get() = this != Compact
}

/** The window's width class, updated as the window is resized or rotated. */
@Composable
fun rememberWindowWidth(): WindowWidth {
    val sizeClass = currentWindowAdaptiveInfo().windowSizeClass
    return when {
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> WindowWidth.Expanded
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> WindowWidth.Medium
        else -> WindowWidth.Compact
    }
}
