package com.example

import com.example.util.StringWidthUtils
import com.example.util.stringWidth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringWidthUtilsTest {

    @Test
    fun `stringWidth matches standard ASCII, fullwidth CJK, and ANSI-wrapped strings`() {
        assertEquals(1, stringWidth("a"))
        assertEquals(2, stringWidth("古"))
        assertEquals(2, stringWidth("\u001B[1m古\u001B[22m"))
        assertEquals(0, stringWidth(""))
        assertEquals(6, stringWidth("SUB0古"))
        assertEquals(2, stringWidth("🚀"))
        assertEquals(1, stringWidth("e\u0301"))
    }

    @Test
    fun `truncateToWidth respects display column budget for ASCII, CJK, emoji, and ANSI strings`() {
        assertEquals("SUB0", StringWidthUtils.truncateToWidth("SUB0", maxWidth = 10))
        assertEquals("Netfl…", StringWidthUtils.truncateToWidth("Netflix Premium", maxWidth = 6))
        assertEquals("古…", StringWidthUtils.truncateToWidth("\u001B[1m古古古\u001B[22m", maxWidth = 4))
        assertEquals("a", StringWidthUtils.truncateToWidth("abcdef", maxWidth = 1))
        assertEquals("", StringWidthUtils.truncateToWidth("Netflix", maxWidth = 0))
        val truncatedEmoji = StringWidthUtils.truncateToWidth("🚀🔥✨", maxWidth = 3)
        assertTrue(stringWidth(truncatedEmoji) <= 3)
    }
}
