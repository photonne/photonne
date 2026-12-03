package com.photonne.app.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Compose Multiplatform reads strings.xml as is: unlike Android resources it
 * doesn't strip the backslash from `\'`, so "Couldn\'t" reached the screen
 * with the backslash. Apostrophes go in plain.
 */
class StringEscapesTest {

    @Test
    fun no_escaped_apostrophes_in_strings() {
        val root = File("src/commonMain/composeResources")
        assertTrue(root.isDirectory, "run from the composeApp module: ${File(".").absolutePath}")

        val escaped = root.walk().filter { it.name == "strings.xml" }.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if ("\\'" in line) "${file.path}:${index + 1}" else null
            }
        }.toList()

        assertTrue(escaped.isEmpty(), "escaped apostrophe (\\') shows its backslash:\n" + escaped.joinToString("\n"))
    }
}
