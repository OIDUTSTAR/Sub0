package com.example

import androidx.compose.ui.graphics.luminance
import com.example.domain.model.ThemeMode
import com.example.ui.theme.PopDarkColors
import com.example.ui.theme.PopLightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun `custom light and carbon dark theme palettes preserve high contrast`() {
        assertFalse(PopLightColors.isDark)
        assertTrue(PopDarkColors.isDark)
        assertNotEquals(PopLightColors.canvas, PopDarkColors.canvas)
        assertNotEquals(PopLightColors.surface, PopDarkColors.surface)

        assertTrue(PopLightColors.canvas.luminance() > 0.7f)
        assertTrue(PopLightColors.ink.luminance() < 0.1f)
        assertTrue(PopDarkColors.canvas.luminance() < 0.05f)
        assertTrue(PopDarkColors.surface.luminance() < 0.1f)
        assertTrue(PopDarkColors.ink.luminance() > 0.75f)
        assertTrue(PopDarkColors.border.luminance() > 0.6f)
    }

    @Test
    fun `theme mode enum parses stored raw values safely`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromRaw("DARK"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromRaw("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromRaw("SYSTEM"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromRaw("unknown_mode"))
    }
}
