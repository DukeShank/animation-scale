package com.dukeshank.animationscale

import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit tests for TextReflow; run on the PC with .\gradlew.bat :app:testDebugUnitTest */
class TextReflowTest {

    /** A shortened copy of how the Apache License file is laid out. */
    private val fixedWidth =
        "\n                                 Apache License\n" +
            "                           Version 2.0, January 2004\n\n" +
            "   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION\n\n" +
            "   1. Definitions.\n\n" +
            "      \"License\" shall mean the terms and conditions for use, reproduction,\n" +
            "      and distribution as defined by Sections 1 through 9 of this document.\n  \n\n"

    @Test
    fun `lines inside a paragraph are joined and paragraphs stay separate`() {
        assertEquals(
            "Apache License Version 2.0, January 2004\n\n" +
                "TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION\n\n" +
                "1. Definitions.\n\n" +
                "\"License\" shall mean the terms and conditions for use, reproduction, " +
                "and distribution as defined by Sections 1 through 9 of this document.",
            TextReflow.reflow(fixedWidth)
        )
    }

    @Test
    fun `every word stays in its order`() {
        val words = Regex("\\s+")
        assertEquals(
            fixedWidth.trim().split(words),
            TextReflow.reflow(fixedWidth).split(words)
        )
    }

    @Test
    fun `windows line endings give the same result`() {
        assertEquals(
            TextReflow.reflow(fixedWidth),
            TextReflow.reflow(fixedWidth.replace("\n", "\r\n"))
        )
    }
}
