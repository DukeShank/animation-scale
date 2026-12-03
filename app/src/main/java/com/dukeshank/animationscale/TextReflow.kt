package com.dukeshank.animationscale

/**
 * Prepares plain text that has a line break after a fixed width (like the Apache License file)
 * for a view that wraps lines itself. Lines inside a paragraph are joined with single spaces;
 * blank lines still separate paragraphs. Every word stays, in order; only line breaks and
 * indentation inside paragraphs change.
 */
object TextReflow {

    /** A blank line, possibly with spaces on it: the boundary between two paragraphs. */
    private val paragraphBreak = Regex("\\n[ \\t]*\\n\\s*")

    /** Any run of spaces, tabs or line breaks inside a paragraph. */
    private val whitespace = Regex("\\s+")

    fun reflow(text: String): String =
        text.replace("\r\n", "\n")
            .split(paragraphBreak)
            .map { it.trim().replace(whitespace, " ") }
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
}
