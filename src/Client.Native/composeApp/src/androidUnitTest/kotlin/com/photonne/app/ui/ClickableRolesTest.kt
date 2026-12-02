package com.photonne.app.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Every tappable element says what it is to a screen reader: a `clickable`
 * or `combinedClickable` without a `role` is read as plain text, and the
 * user doesn't know it does anything. Either the call passes `role = …` or
 * the element sets it in a `.semantics { role = … }` right after. Toggles go
 * through `toggleable` / `selectable`, which take their role too.
 */
class ClickableRolesTest {

    private val call = Regex("""\.(combinedClickable|clickable)\s*([({])""")
    private val semanticsRole = Regex("""^\s*\.semantics\s*\{[^}]*\brole\s*=""")

    @Test
    fun every_clickable_declares_its_role() {
        val root = File("src/commonMain/kotlin")
        assertTrue(root.isDirectory, "run from the composeApp module: ${File(".").absolutePath}")

        val missing = root.walk().filter { it.extension == "kt" }.flatMap { file ->
            val text = file.readText()
            call.findAll(text).mapNotNull { match ->
                val open = match.range.last
                var end = open
                val hasRole = if (text[open] == '(') {
                    var depth = 0
                    while (true) {
                        when (text[end]) {
                            '(' -> depth++
                            ')' -> if (--depth == 0) break
                        }
                        end++
                    }
                    "role" in text.substring(open, end + 1)
                } else false
                val after = text.substring(end + 1, minOf(text.length, end + 400))
                if (hasRole || semanticsRole.containsMatchIn(after)) null
                else "${file.path}:${text.substring(0, match.range.first).count { it == '\n' } + 1}"
            }
        }.toList()

        assertTrue(missing.isEmpty(), "clickable without a role:\n" + missing.joinToString("\n"))
    }
}
